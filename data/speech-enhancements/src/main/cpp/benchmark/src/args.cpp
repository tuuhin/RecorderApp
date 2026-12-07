#include "dfn/benchmark/args.h"

#include <charconv>
#include <cstdlib>
#include <format>
#include <optional>
#include <ostream>
#include <stdexcept>
#include <string_view>
#include <utility>

namespace dfn::benchmark {
namespace {

[[nodiscard]] int parse_count(std::string_view text, std::string_view flag) {
    int value = 0;
    const auto begin = text.data();
    const auto end = text.data() + text.size();
    const auto result = std::from_chars(begin, end, value);
    if (result.ec != std::errc{} || result.ptr != end || value < 1) {
        throw std::invalid_argument(
            std::format("{} expects a positive integer, got '{}'", flag, text));
    }
    return value;
}

}  // namespace

arguments parse_arguments(std::vector<std::string>& argv) {
    arguments parsed;
    if (const char* env = std::getenv("DFN_MODEL_DIR"); env != nullptr) parsed.model_dir = env;

    std::vector<std::string> kept;
    kept.reserve(argv.size());
    kept.push_back(argv.empty() ? std::string{"dfn_benchmark"} : argv.front());

    for (std::size_t i = 1; i < argv.size(); ++i) {
        const std::string& arg = argv[i];

        // `--flag=value` is accepted for the dfn flags; everything else keeps its original
        // spelling because Google Benchmark parses it.
        std::string name = arg;
        std::optional<std::string> inline_value;
        if (const auto equals = arg.find('='); equals != std::string::npos) {
            name = arg.substr(0, equals);
            inline_value = arg.substr(equals + 1);
        }

        const auto value = [&](std::string_view flag) -> std::string {
            if (inline_value) return *inline_value;
            if (i + 1 >= argv.size()) {
                throw std::invalid_argument(std::format("{} needs a value", flag));
            }
            return argv[++i];
        };
        const auto reject_value = [&](std::string_view flag) {
            if (inline_value) {
                throw std::invalid_argument(std::format("{} does not take a value", flag));
            }
        };

        if (name == "--model-dir") {
            parsed.model_dir = value(name);
        } else if (name == "--wav") {
            parsed.wav = value(name);
        } else if (name == "--passes") {
            parsed.passes = parse_count(value(name), name);
        } else if (name == "--frames") {
            parsed.frames = parse_count(value(name), name);
        } else if (name == "--json") {
            parsed.json = value(name);
        } else if (name == "--profile") {
            reject_value(name);
            parsed.profile = true;
        } else if (name == "-h" || name == "--help") {
            parsed.help = true;
            kept.emplace_back("--help");
        } else {
            kept.push_back(arg);
        }
    }

    argv = std::move(kept);

    if (!parsed.help) {
        if (parsed.model_dir.empty()) {
            throw std::invalid_argument("--model-dir (or DFN_MODEL_DIR) is required");
        }
        if (parsed.wav.empty()) throw std::invalid_argument("--wav is required");
    }
    return parsed;
}

void apply_json_flag(const arguments& parsed, std::vector<std::string>& argv) {
    if (parsed.json.empty()) return;
    argv.push_back(std::format("--benchmark_out={}", parsed.json));
    argv.push_back("--benchmark_out_format=json");
}

void print_usage(std::ostream& out) {
    out << "usage: dfn_benchmark --model-dir <dir> --wav <file> [options]\n"
           "\n"
           "  --model-dir <dir>   directory with config.ini, enc.onnx, erb_dec.onnx and\n"
           "                      df_dec.onnx (or set DFN_MODEL_DIR)\n"
           "  --wav <file>        mono 16-bit PCM or 32-bit float WAV\n"
           "  --passes <n>        measured warm passes per chunking mode (default 3)\n"
           "  --frames <n>        frames per call; recorded as context only (default 1)\n"
           "  --profile           request ONNX Runtime profiling (not wired yet)\n"
           "  --json <file>       write Google Benchmark's JSON report to <file>\n"
           "  -h, --help          this message, followed by Google Benchmark's own flags\n"
           "\n"
           "Every other flag is a Google Benchmark flag, e.g. --benchmark_filter,\n"
           "--benchmark_min_time or --benchmark_repetitions.\n";
}

}  // namespace dfn::benchmark
