#include "speech_enhancer_manager.h"

#include <gtest/gtest.h>

#include <unistd.h>

#include <algorithm>
#include <cmath>
#include <cstddef>
#include <cstdint>
#include <deque>
#include <filesystem>
#include <fstream>
#include <numbers>
#include <string>
#include <system_error>
#include <utility>
#include <vector>

namespace {

using dfn::jni::enhance_options;
using dfn::jni::speech_enhancer_manager;

// ---------------------------------------------------------------------------- fixtures

// Creates a throwaway model directory with the four files `prepare()` expects. The graphs
// are empty: the fake backend ignores them and the config falls back to the official
// DeepFilterNet 3 defaults.
class temp_model_dir {
   public:
    temp_model_dir() {
        static int counter = 0;
        _path = std::filesystem::temp_directory_path() /
                ("dfn_manager_test_" + std::to_string(++counter) + "_" +
                 std::to_string(static_cast<long long>(::getpid())));
        std::filesystem::create_directories(_path);
        for (const char* name : {"config.ini", "enc.onnx", "erb_dec.onnx", "df_dec.onnx"}) {
            std::ofstream{_path / name};
        }
    }

    ~temp_model_dir() {
        std::error_code ec;
        std::filesystem::remove_all(_path, ec);
    }

    temp_model_dir(const temp_model_dir&) = delete;
    temp_model_dir& operator=(const temp_model_dir&) = delete;

    [[nodiscard]] std::string string() const { return _path.string(); }

   private:
    std::filesystem::path _path;
};

// Deterministic, bandlimited (< 3 kHz) speech-like signal: four tones under a slow AM
// envelope. Staying below 3 kHz keeps the resampler passband error tiny, so an alignment
// mistake shows up as a large residual instead of masking as spectral shaping.
std::vector<float> make_signal(std::size_t count, int sample_rate) {
    constexpr double kTwoPi = 2.0 * std::numbers::pi;
    std::vector<float> signal(count);
    const auto sr = static_cast<double>(sample_rate);
    for (std::size_t i = 0; i < count; ++i) {
        const double t = static_cast<double>(i) / sr;
        const double envelope = 0.55 + 0.45 * std::sin(kTwoPi * 1.7 * t);
        const double value =
            0.22 * std::sin(kTwoPi * 220.0 * t) + 0.18 * std::sin(kTwoPi * 440.0 * t) +
            0.12 * std::sin(kTwoPi * 1000.0 * t) + 0.08 * std::sin(kTwoPi * 2500.0 * t);
        signal[i] = static_cast<float>(envelope * value);
    }
    return signal;
}

// Feeds the whole stream through the manager exactly like the JNI layer does, returning
// the raw native output (no latency compensation).
std::vector<float> run_native(speech_enhancer_manager& manager, const std::vector<float>& input,
                              std::size_t chunk, const enhance_options& options) {
    std::vector<float> output;
    std::size_t offset = 0;
    while (offset < input.size()) {
        const std::size_t count = std::min(chunk, input.size() - offset);
        const auto emitted =
            manager.stream_process(std::span<const float>{input}.subspan(offset, count), options);
        output.insert(output.end(), emitted.begin(), emitted.end());
        offset += count;
    }
    const auto tail = manager.stream_finish(options);
    output.insert(output.end(), tail.begin(), tail.end());
    return output;
}

// Mirrors ClearSpeechEnhancerImpl: drops the mapped model latency from the presented
// stream and clips returns to the number of fed samples.
struct aligned_run {
    std::vector<float> returned;
    std::size_t emitted = 0;
    std::size_t dropped = 0;
};

aligned_run run_aligned(speech_enhancer_manager& manager, const std::vector<float>& input,
                        std::size_t chunk, const enhance_options& options) {
    const auto latency = static_cast<std::size_t>(manager.latency_samples());
    std::deque<float> pending;
    std::uint64_t fed = 0;
    std::uint64_t returned = 0;
    std::uint64_t dropped = 0;
    std::uint64_t emitted = 0;
    aligned_run run;
    run.returned.reserve(input.size());

    auto absorb = [&](std::span<const float> samples) {
        emitted += samples.size();
        pending.insert(pending.end(), samples.begin(), samples.end());
        const auto droppable = latency > dropped ? latency - dropped : 0;
        const auto drop = std::min<std::uint64_t>(droppable, pending.size());
        dropped += drop;
        for (std::uint64_t i = 0; i < drop; ++i) pending.pop_front();
        const auto returnable = fed > returned ? fed - returned : 0;
        const auto take = std::min<std::uint64_t>(returnable, pending.size());
        for (std::uint64_t i = 0; i < take; ++i) {
            run.returned.push_back(pending.front());
            pending.pop_front();
        }
        returned += take;
    };

    std::size_t offset = 0;
    while (offset < input.size()) {
        const std::size_t count = std::min(chunk, input.size() - offset);
        const auto emitted_now =
            manager.stream_process(std::span<const float>{input}.subspan(offset, count), options);
        fed += count;
        absorb(emitted_now);
        offset += count;
    }
    const auto tail = manager.stream_finish(options);
    absorb(tail);

    run.emitted = static_cast<std::size_t>(emitted);
    run.dropped = static_cast<std::size_t>(dropped);
    return run;
}

double rms_of(std::span<const float> samples) {
    double sum = 0.0;
    for (const float value : samples) sum += static_cast<double>(value) * value;
    return samples.empty() ? 0.0 : std::sqrt(sum / static_cast<double>(samples.size()));
}

// RMS of `a` against `b` offset by `lag`: b[i + lag] vs a[i].
double lag_residual(const std::vector<float>& a, const std::vector<float>& b, std::ptrdiff_t lag,
                    std::size_t margin) {
    if (margin >= a.size()) return 0.0;
    const auto start = static_cast<std::ptrdiff_t>(margin);
    const auto end = static_cast<std::ptrdiff_t>(a.size() - margin);
    double sum = 0.0;
    std::size_t count = 0;
    for (auto i = start; i < end; ++i) {
        const auto j = i + lag;
        if (j < 0 || j >= static_cast<std::ptrdiff_t>(b.size())) continue;
        const double diff = static_cast<double>(a[static_cast<std::size_t>(i)]) -
                            static_cast<double>(b[static_cast<std::size_t>(j)]);
        sum += diff * diff;
        ++count;
    }
    return count == 0 ? 0.0 : std::sqrt(sum / static_cast<double>(count));
}

enhance_options full_strength_options() {
    enhance_options options;
    options.strength = 1.0f;
    options.adaptive_strength = false;
    return options;
}

enhance_options blended_input_options() {
    enhance_options options;
    options.strength = 0.0f;  // every emitted sample is replaced by the aligned input
    options.adaptive_strength = false;
    return options;
}

}  // namespace

// ---------------------------------------------------------------------------- tests

TEST(Manager, FortyFourOneChunkingIsBitExact) {
    temp_model_dir model_dir;
    const std::vector<float> input = make_signal(3 * 44100 + 7, 44100);
    const auto options = full_strength_options();

    speech_enhancer_manager reference_manager(model_dir.string());
    ASSERT_TRUE(reference_manager.prepare(44100));
    const std::vector<float> expected = run_native(reference_manager, input, 44100, options);
    ASSERT_FALSE(expected.empty());
    ASSERT_TRUE(
        std::all_of(expected.begin(), expected.end(), [](float v) { return std::isfinite(v); }));

    for (const std::size_t chunk : {337u, 512u, 1024u, 2048u, 4410u}) {
        speech_enhancer_manager manager(model_dir.string());
        ASSERT_TRUE(manager.prepare(44100));
        const std::vector<float> actual = run_native(manager, input, chunk, options);
        ASSERT_EQ(actual.size(), expected.size()) << "chunk " << chunk;
        for (std::size_t i = 0; i < actual.size(); ++i) {
            ASSERT_FLOAT_EQ(actual[i], expected[i]) << "chunk " << chunk << " index " << i;
        }
    }
}

TEST(Manager, FortyFourOneStrengthZeroIsAlignedAndTransparent) {
    temp_model_dir model_dir;
    const std::vector<float> input = make_signal(3 * 44100, 44100);
    const auto options = blended_input_options();

    speech_enhancer_manager manager(model_dir.string());
    ASSERT_TRUE(manager.prepare(44100));
    ASSERT_EQ(manager.latency_samples(), 1323);

    const aligned_run run = run_aligned(manager, input, 1024, options);

    // Every fed sample comes back exactly once: the stream is complete after finish().
    ASSERT_EQ(run.returned.size(), input.size());
    ASSERT_EQ(run.dropped, 1323u);
    ASSERT_GE(run.emitted, input.size() + run.dropped);

    // Latency compensation leaves the output aligned with the input at lag 0; a one-sample
    // shift must be clearly worse (otherwise the alignment is not actually being measured).
    const std::size_t margin = 4096;
    const double residual_at_zero = lag_residual(run.returned, input, 0, margin);
    EXPECT_LT(residual_at_zero, 0.02 * rms_of(input)) << "residual " << residual_at_zero;
    EXPECT_GT(lag_residual(run.returned, input, -1, margin), 10.0 * residual_at_zero);
    EXPECT_GT(lag_residual(run.returned, input, 1, margin), 10.0 * residual_at_zero);
}

TEST(Manager, FortyEightStrengthZeroIsBitExactWhenAligned) {
    temp_model_dir model_dir;
    const std::vector<float> input = make_signal(2 * 48000 + 13, 48000);
    const auto options = blended_input_options();

    speech_enhancer_manager manager(model_dir.string());
    ASSERT_TRUE(manager.prepare(48000));
    ASSERT_EQ(manager.latency_samples(), 1440);

    const aligned_run run = run_aligned(manager, input, 1024, options);
    ASSERT_EQ(run.returned.size(), input.size());

    // No resampler is involved, so the blend replaces the model output with the input
    // sample-for-sample after the latency drop.
    for (std::size_t i = 0; i < input.size(); ++i) {
        ASSERT_FLOAT_EQ(run.returned[i], input[i]) << "index " << i;
    }
}

TEST(Manager, FramesPerCallScalesLatencyAndKeepsTheStreamAligned) {
    temp_model_dir model_dir;
    const std::vector<float> input = make_signal(2 * 48000 + 13, 48000);
    const auto options = blended_input_options();
    constexpr int kFramesPerCall = 5;

    speech_enhancer_manager manager(model_dir.string(), kFramesPerCall);
    ASSERT_TRUE(manager.prepare(48000));
    // The chunking delay is part of the reported latency ...
    ASSERT_EQ(manager.latency_samples(), 1440 + (kFramesPerCall - 1) * 480);

    const aligned_run run = run_aligned(manager, input, 1024, options);
    ASSERT_EQ(run.returned.size(), input.size());
    // ... and the blend window as well, otherwise the dropped prefix would misalign the
    // enhanced stream. Strength 0 replaces every emitted sample with the input at the
    // reported offset, so any mismatch shows up directly.
    ASSERT_EQ(run.dropped, 1440u + (kFramesPerCall - 1) * 480u);
    ASSERT_GE(run.emitted, input.size() + run.dropped);
    for (std::size_t i = 0; i < input.size(); ++i) {
        ASSERT_FLOAT_EQ(run.returned[i], input[i]) << "index " << i;
    }
}

TEST(Manager, SixteenKilohertzChunkingIsBitExact) {
    temp_model_dir model_dir;
    const std::vector<float> input = make_signal(3 * 16000 + 11, 16000);
    const auto options = full_strength_options();

    speech_enhancer_manager reference_manager(model_dir.string());
    ASSERT_TRUE(reference_manager.prepare(16000));
    const std::vector<float> expected = run_native(reference_manager, input, 16000, options);
    ASSERT_FALSE(expected.empty());

    for (const std::size_t chunk : {337u, 1024u, 4096u}) {
        speech_enhancer_manager manager(model_dir.string());
        ASSERT_TRUE(manager.prepare(16000));
        const std::vector<float> actual = run_native(manager, input, chunk, options);
        ASSERT_EQ(actual.size(), expected.size()) << "chunk " << chunk;
        for (std::size_t i = 0; i < actual.size(); ++i) {
            ASSERT_FLOAT_EQ(actual[i], expected[i]) << "chunk " << chunk << " index " << i;
        }
    }
}

TEST(Manager, FinishDrainsEveryFedSampleAtSupportedRates) {
    temp_model_dir model_dir;
    const auto options = full_strength_options();

    for (const int sample_rate : {16000, 22050, 44100, 48000, 96000}) {
        const std::size_t fed = static_cast<std::size_t>(sample_rate) * 2 + 7;
        const std::vector<float> input = make_signal(fed, sample_rate);

        speech_enhancer_manager manager(model_dir.string());
        ASSERT_TRUE(manager.prepare(sample_rate)) << "rate " << sample_rate;

        const std::int64_t latency = manager.latency_samples();
        const std::int64_t expected_latency =
            sample_rate == 48000
                ? 1440
                : static_cast<std::int64_t>(std::llround(1440.0 * sample_rate / 48000.0));
        EXPECT_EQ(latency, expected_latency) << "rate " << sample_rate;

        const aligned_run run = run_aligned(manager, input, 1024, options);
        EXPECT_EQ(run.returned.size(), fed) << "rate " << sample_rate;
        EXPECT_EQ(run.dropped, static_cast<std::size_t>(latency)) << "rate " << sample_rate;
        EXPECT_GE(run.emitted, fed + static_cast<std::size_t>(latency)) << "rate " << sample_rate;
        EXPECT_TRUE(std::all_of(
            run.returned.begin(), run.returned.end(), [](float v) { return std::isfinite(v); }))
            << "rate " << sample_rate;
    }
}

TEST(Manager, FortyFourOneAdaptiveChunkingIsBitExact) {
    temp_model_dir model_dir;
    const std::vector<float> input = make_signal(3 * 44100 + 7, 44100);
    enhance_options options;
    options.strength = 0.85f;  // the QuietRoom preset's ceiling
    options.adaptive_strength = true;
    options.post_filter_beta = 0.01f;
    options.attenuation_limit_db = 18.0f;

    speech_enhancer_manager reference_manager(model_dir.string());
    ASSERT_TRUE(reference_manager.prepare(44100));
    const std::vector<float> expected = run_native(reference_manager, input, 44100, options);
    ASSERT_FALSE(expected.empty());

    for (const std::size_t chunk : {337u, 1024u, 4410u}) {
        speech_enhancer_manager manager(model_dir.string());
        ASSERT_TRUE(manager.prepare(44100));
        const std::vector<float> actual = run_native(manager, input, chunk, options);
        ASSERT_EQ(actual.size(), expected.size()) << "chunk " << chunk;
        for (std::size_t i = 0; i < actual.size(); ++i) {
            ASSERT_FLOAT_EQ(actual[i], expected[i]) << "chunk " << chunk << " index " << i;
        }
    }
}

TEST(Manager, ResetReplaysIdenticallyAtFortyFourOne) {
    temp_model_dir model_dir;
    const std::vector<float> input = make_signal(44100, 44100);
    const auto options = full_strength_options();

    speech_enhancer_manager manager(model_dir.string());
    ASSERT_TRUE(manager.prepare(44100));
    const std::vector<float> first = run_native(manager, input, 1024, options);

    manager.reset();
    // The stream is finished after the first pass; reset() must make it replayable.
    const std::vector<float> second = run_native(manager, input, 1024, options);

    ASSERT_EQ(first.size(), second.size());
    for (std::size_t i = 0; i < first.size(); ++i) {
        ASSERT_FLOAT_EQ(first[i], second[i]) << "index " << i;
    }
}
