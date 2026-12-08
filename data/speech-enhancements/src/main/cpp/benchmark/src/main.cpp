// Host-only DeepFilterNet 3 benchmark; Google Benchmark owns timing and iteration control.
// Each iteration is one prepare() -> stream_process() -> stream_finish() session.

#include <benchmark/benchmark.h>

#include <algorithm>
#include <array>
#include <chrono>
#include <cstddef>
#include <cstdint>
#include <exception>
#include <filesystem>
#include <format>
#include <iostream>
#include <memory>
#include <ostream>
#include <stdexcept>
#include <string>
#include <string_view>
#include <system_error>
#include <utility>
#include <vector>

#include "dfn/benchmark/args.h"
#include "dfn/benchmark/peak_rss.h"
#include "dfn/benchmark/pipeline.h"
#include "dfn/benchmark/wav.h"

namespace {

namespace bm = benchmark;

constexpr std::array<std::string_view, 4> kModelFiles{
    "config.ini", "enc.onnx", "erb_dec.onnx", "df_dec.onnx"};

struct model_listing {
    std::vector<std::pair<std::string, std::uintmax_t>> files;
    std::uintmax_t total = 0;
};

// Shared by the cold and warm benchmark of one chunking mode; owned by `main`.
struct mode_state {
    dfn::benchmark::chunk_mode mode;
    const dfn::benchmark::wav_audio* audio = nullptr;
    const std::string* model_dir = nullptr;
    std::int64_t calls = 0;
    std::size_t output_samples = 0;
    int latency_samples = 0;
    bool have_reference = false;
    bool deterministic = true;
    std::vector<float> reference;
    double peak_rss_mb = 0.0;
};

[[nodiscard]] double megabytes(std::uintmax_t bytes) {
    return static_cast<double>(bytes) / (1024.0 * 1024.0);
}

[[nodiscard]] std::string format_bytes(std::uintmax_t bytes) {
    if (bytes < 1024) return std::format("{} B", bytes);
    if (bytes < 1024 * 1024) return std::format("{:.1f} kB", static_cast<double>(bytes) / 1024.0);
    return std::format("{:.2f} MB", megabytes(bytes));
}

[[nodiscard]] model_listing list_model_files(const std::string& dir) {
    model_listing listing;
    for (const std::string_view name : kModelFiles) {
        const auto path = std::filesystem::path{dir} / name;
        std::error_code error;
        const std::uintmax_t size = std::filesystem::file_size(path, error);
        if (error) {
            throw std::runtime_error(
                std::format("model file '{}' is missing ({})", path.string(), error.message()));
        }
        if (size == 0) {
            throw std::runtime_error(std::format("model file '{}' is empty", path.string()));
        }
        listing.files.emplace_back(std::string{name}, size);
        listing.total += size;
    }
    return listing;
}

void record(mode_state& ctx, const dfn::benchmark::pass_result& pass) {
    ctx.calls = static_cast<std::int64_t>(pass.calls);
    ctx.output_samples = pass.output_samples;
    ctx.latency_samples = pass.latency_samples;

    if (!ctx.have_reference) {
        ctx.reference = pass.samples;
        ctx.have_reference = true;
    } else if (ctx.deterministic && ctx.reference != pass.samples) {
        ctx.deterministic = false;
    }
}

void publish_counters(bm::State& state, const mode_state& ctx, double mean_wall_seconds) {
    const double audio_seconds = ctx.audio->duration_seconds();
    const std::size_t expected =
        ctx.audio->samples.size() + static_cast<std::size_t>(ctx.latency_samples);

    state.counters["speed"] = mean_wall_seconds > 0.0 ? audio_seconds / mean_wall_seconds : 0.0;
    state.counters["calls"] = static_cast<double>(ctx.calls);
    state.counters["latency_samples"] = static_cast<double>(ctx.latency_samples);
    state.counters["output_samples"] = static_cast<double>(ctx.output_samples);
    state.counters["peak_rss_mb"] = ctx.peak_rss_mb;
    state.counters["deterministic"] = ctx.deterministic ? 1.0 : 0.0;
    state.counters["drain_ok"] = ctx.output_samples == expected ? 1.0 : 0.0;
}

void run_iterations(bm::State& state, mode_state& ctx) {
    double wall_seconds = 0.0;

    for (auto _ : state) {
        const auto start = std::chrono::steady_clock::now();
        auto pass = dfn::benchmark::run_pass(*ctx.model_dir, *ctx.audio, ctx.mode.samples);
        wall_seconds +=
            std::chrono::duration<double>(std::chrono::steady_clock::now() - start).count();
        record(ctx, pass);
        bm::DoNotOptimize(pass);
    }

    ctx.peak_rss_mb = std::max(ctx.peak_rss_mb, dfn::benchmark::peak_rss_mb());

    const auto iterations = static_cast<double>(state.iterations());
    publish_counters(state, ctx, iterations > 0.0 ? wall_seconds / iterations : 0.0);
}

// One cold/warm pair per mode, cold first so it is the first thing to touch the model files.
[[nodiscard]] std::vector<std::unique_ptr<mode_state>> register_benchmarks(
    const dfn::benchmark::arguments& options, const dfn::benchmark::wav_audio& audio) {
    std::vector<std::unique_ptr<mode_state>> states;

    for (const auto& mode : dfn::benchmark::chunk_modes(audio)) {
        auto make_state = [&] {
            auto state = std::make_unique<mode_state>();
            state->mode = mode;
            state->audio = &audio;
            state->model_dir = &options.model_dir;
            return state;
        };

        states.push_back(make_state());
        states.push_back(make_state());

        mode_state* cold = states[states.size() - 2].get();
        mode_state* warm = states[states.size() - 1].get();

        bm::RegisterBenchmark("dfn/cold/" + mode.label,
                              [cold](bm::State& state) { run_iterations(state, *cold); })
            ->UseRealTime()
            ->Unit(bm::kMillisecond)
            ->Iterations(1);

        bm::RegisterBenchmark("dfn/warm/" + mode.label,
                              [warm](bm::State& state) { run_iterations(state, *warm); })
            ->UseRealTime()
            ->Unit(bm::kMillisecond)
            ->Iterations(options.passes);
    }

    return states;
}

void print_header(const dfn::benchmark::arguments& options, const model_listing& models,
                  const dfn::benchmark::wav_audio& audio, std::ostream& out) {
    const auto row = [&](std::string_view label, std::string_view value) {
        out << std::format("  {:<17}{}\n", label, value);
    };

    out << "dfn_benchmark — DeepFilterNet 3 host benchmark\n\n";

    out << "model\n";
    row("directory", options.model_dir);
    for (const auto& [name, size] : models.files) {
        out << std::format("  {:<17}{:>12}\n", name, format_bytes(size));
    }
    row("total", format_bytes(models.total));

    out << "\ninput\n";
    row("wav", options.wav);
    row("format", audio.format_name());
    row("sample rate", std::format("{} Hz", audio.sample_rate));
    row("samples", std::format("{}", audio.samples.size()));
    row("duration", std::format("{:.3f} s", audio.duration_seconds()));

    out << "\nrun\n";
    row("warm passes", std::format("{} per chunking mode", options.passes));
    row("cold pass", "1 per chunking mode, on a fresh manager");
    row("frames",
        std::format("{} (recorded only: the pipeline decodes one frame per call)", options.frames));
    if (options.profile) row("profile", "profiling not wired yet");
    row("peak RSS unit", dfn::benchmark::peak_rss_unit());
    out << "\n";
}

}  // namespace

int main(int argc, char** argv) {
    std::vector<std::string> argv_storage;
    argv_storage.reserve(static_cast<std::size_t>(std::max(argc, 1)));
    for (int i = 0; i < argc; ++i) argv_storage.emplace_back(argv[i]);
    if (argv_storage.empty()) argv_storage.emplace_back("dfn_benchmark");

    dfn::benchmark::arguments options;
    try {
        options = dfn::benchmark::parse_arguments(argv_storage);
    } catch (const std::invalid_argument& error) {
        std::cerr << "dfn_benchmark: " << error.what() << "\n\n";
        dfn::benchmark::print_usage(std::cerr);
        return 2;
    }

    if (options.help) {
        // Google Benchmark appends its own flag list to `--help` and exits.
        dfn::benchmark::print_usage(std::cout);
        std::cout.flush();
    }
    dfn::benchmark::apply_json_flag(options, argv_storage);

    std::vector<char*> gb_argv;
    gb_argv.reserve(argv_storage.size());
    for (std::string& arg : argv_storage) gb_argv.push_back(arg.data());
    int gb_argc = static_cast<int>(gb_argv.size());

    bm::Initialize(&gb_argc, gb_argv.data());
    if (bm::ReportUnrecognizedArguments(gb_argc, gb_argv.data())) {
        bm::Shutdown();
        return 1;
    }
    if (options.help) {
        bm::Shutdown();
        return 0;
    }

    int status = 0;
    try {
        const model_listing models = list_model_files(options.model_dir);

        dfn::benchmark::wav_audio audio;
        std::string error;
        if (!dfn::benchmark::load_wav(options.wav, audio, error)) {
            throw std::runtime_error(std::format("{}: {}", options.wav, error));
        }

        if (options.profile) {
            // TODO(benchmark): needs a profile path on onnx_backend_runner::Options; see README.
            std::cerr << "dfn_benchmark: warning: profiling not wired yet; --profile is ignored\n";
        }

        print_header(options, models, audio, std::cout);
        std::cout.flush();

        bm::AddCustomContext("model_dir", options.model_dir);
        bm::AddCustomContext("model_bytes", std::to_string(models.total));
        bm::AddCustomContext("wav", options.wav);
        bm::AddCustomContext("format", audio.format_name());
        bm::AddCustomContext("sample_rate", std::to_string(audio.sample_rate));
        bm::AddCustomContext("samples", std::to_string(audio.samples.size()));
        bm::AddCustomContext("duration_s", std::format("{:.3f}", audio.duration_seconds()));
        bm::AddCustomContext("frames", std::to_string(options.frames));
        bm::AddCustomContext("peak_rss_unit", std::string{dfn::benchmark::peak_rss_unit()});

        // The registered lambdas point into this vector, so it must outlive the run.
        const auto states = register_benchmarks(options, audio);
        bm::RunSpecifiedBenchmarks();
        bm::Shutdown();
    } catch (const std::exception& error) {
        std::cerr << "dfn_benchmark: " << error.what() << '\n';
        bm::Shutdown();
        status = 1;
    }

    return status;
}
