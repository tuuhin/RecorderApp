// Real-model regression for the resampled paths: enhances the same speech content at 48 kHz
// and at 44.1 kHz, then checks that the resampled result matches enhancing at 48 kHz and
// resampling afterwards. This is the exact invariant that was missing a test before.
//
// Requires an ONNX Runtime host build and:
//   - DFN_TEST_MANAGER_MODEL_DIR: config.ini + enc.onnx + erb_dec.onnx + df_dec.onnx
//   - DFN_TEST_ENHANCER_DATA:     speech48.wav (mono, 48 kHz, PCM16)
// The test skips when either is absent.
#include <gtest/gtest.h>

#include <algorithm>
#include <cmath>
#include <cstdint>
#include <cstdio>
#include <cstring>
#include <fstream>
#include <span>
#include <string>
#include <vector>

#include "resampler.h"
#include "speech_enhancer_manager.h"

#ifndef DFN_TEST_MANAGER_MODEL_DIR
#define DFN_TEST_MANAGER_MODEL_DIR ""
#endif
#ifndef DFN_TEST_ENHANCER_DATA
#define DFN_TEST_ENHANCER_DATA ""
#endif

namespace {

using dfn::jni::enhance_options;
using dfn::jni::speech_enhancer_manager;

bool model_dir_available() {
    const std::string dir = DFN_TEST_MANAGER_MODEL_DIR;
    if (dir.empty()) return false;
    std::ifstream probe(dir + "/enc.onnx", std::ios::binary);
    return probe.good();
}

std::vector<float> load_wav48(const std::string& path) {
    std::ifstream file(path, std::ios::binary | std::ios::ate);
    if (!file.good()) return {};
    const auto size = static_cast<std::size_t>(file.tellg());
    file.seekg(0, std::ios::beg);
    std::vector<char> bytes(size);
    file.read(bytes.data(), static_cast<std::streamsize>(size));
    if (size < 44 || std::memcmp(bytes.data(), "RIFF", 4) != 0 ||
        std::memcmp(bytes.data() + 8, "WAVE", 4) != 0) {
        return {};
    }
    std::size_t offset = 12;
    std::int16_t channels = 0;
    std::int32_t rate = 0;
    std::int16_t bits = 0;
    std::size_t data_offset = 0;
    std::size_t data_size = 0;
    while (offset + 8 <= bytes.size()) {
        char id[5] = {0};
        std::memcpy(id, bytes.data() + offset, 4);
        std::uint32_t chunk_size = 0;
        std::memcpy(&chunk_size, bytes.data() + offset + 4, 4);
        const std::size_t body = offset + 8;
        if (std::memcmp(id, "fmt ", 4) == 0 && body + 16 <= bytes.size()) {
            std::memcpy(&channels, bytes.data() + body + 2, 2);
            std::memcpy(&rate, bytes.data() + body + 4, 4);
            std::memcpy(&bits, bytes.data() + body + 14, 2);
        } else if (std::memcmp(id, "data", 4) == 0) {
            data_offset = body;
            data_size = chunk_size;
            if (data_offset + data_size > bytes.size()) data_size = bytes.size() - data_offset;
        }
        offset = body + chunk_size + (chunk_size & 1u);
    }
    if (channels != 1 || bits != 16 || rate != 48000 || data_offset == 0) return {};
    const auto frames = data_size / 2;
    std::vector<float> samples(frames);
    for (std::size_t i = 0; i < frames; ++i) {
        std::int16_t value = 0;
        std::memcpy(&value, bytes.data() + data_offset + i * 2, 2);
        samples[i] = static_cast<float>(value) / 32768.0f;
    }
    return samples;
}

std::vector<float> resample(const std::vector<float>& input, int in_rate, int out_rate) {
    dfn::dsp::Resampler resampler(in_rate, out_rate);
    std::vector<float> output;
    std::vector<float> buffer;
    std::size_t offset = 0;
    while (offset < input.size()) {
        const std::size_t count = std::min<std::size_t>(4096, input.size() - offset);
        buffer.resize(resampler.max_output_samples(count));
        const auto produced = resampler.process(std::span{input}.subspan(offset, count), buffer);
        output.insert(
            output.end(), buffer.begin(), buffer.begin() + static_cast<std::ptrdiff_t>(produced));
        offset += count;
    }
    buffer.resize(resampler.max_flush_outputs());
    const auto produced = resampler.flush(buffer);
    output.insert(
        output.end(), buffer.begin(), buffer.begin() + static_cast<std::ptrdiff_t>(produced));
    return output;
}

std::vector<float> run_manager(speech_enhancer_manager& manager, const std::vector<float>& input,
                               const enhance_options& options) {
    std::vector<float> output;
    std::size_t offset = 0;
    while (offset < input.size()) {
        const std::size_t count = std::min<std::size_t>(1024, input.size() - offset);
        const auto emitted =
            manager.stream_process(std::span{input}.subspan(offset, count), options);
        output.insert(output.end(), emitted.begin(), emitted.end());
        offset += count;
    }
    const auto tail = manager.stream_finish(options);
    output.insert(output.end(), tail.begin(), tail.end());
    return output;
}

double rms(std::span<const float> samples) {
    double sum = 0.0;
    for (const float v : samples) sum += static_cast<double>(v) * v;
    return samples.empty() ? 0.0 : std::sqrt(sum / static_cast<double>(samples.size()));
}

double correlation(std::span<const float> a, std::span<const float> b, std::size_t margin) {
    double dot = 0.0, ea = 0.0, eb = 0.0;
    const std::size_t n = std::min(a.size(), b.size());
    for (std::size_t i = margin; i + margin < n; ++i) {
        dot += static_cast<double>(a[i]) * b[i];
        ea += static_cast<double>(a[i]) * a[i];
        eb += static_cast<double>(b[i]) * b[i];
    }
    return dot / (std::sqrt(ea * eb) + 1e-12);
}

std::vector<float> drop_latency(const std::vector<float>& values, int latency) {
    if (latency <= 0 || static_cast<std::size_t>(latency) >= values.size()) return values;
    return {values.begin() + latency, values.end()};
}

void expect_matches_48k_reference(int rate) {
    if (!model_dir_available()) {
        GTEST_SKIP() << "set DFN_TEST_MANAGER_MODEL_DIR to the manager model directory";
    }
    const std::string wav = std::string{DFN_TEST_ENHANCER_DATA} + "/speech48.wav";
    const std::vector<float> input48 = load_wav48(wav);
    if (input48.empty()) {
        GTEST_SKIP() << "add a 48 kHz mono PCM16 speech clip as " << wav;
    }

    enhance_options options;  // full strength, no blend

    speech_enhancer_manager manager48(DFN_TEST_MANAGER_MODEL_DIR);
    ASSERT_TRUE(manager48.prepare(48000));
    const auto out48 = run_manager(manager48, input48, options);

    const std::vector<float> input44 = resample(input48, 48000, rate);
    speech_enhancer_manager manager_rate(DFN_TEST_MANAGER_MODEL_DIR);
    ASSERT_TRUE(manager_rate.prepare(rate));
    const auto out_rate = run_manager(manager_rate, input44, options);

    // Reference: enhance at 48 kHz, then resample the result to the target rate.
    const auto reference = resample(out48, 48000, rate);

    const int latency = manager_rate.latency_samples();
    EXPECT_EQ(latency, static_cast<int>(std::llround(1440.0 * rate / 48000.0)));

    const auto actual_aligned = drop_latency(out_rate, latency);
    const auto reference_aligned = drop_latency(reference, latency);
    ASSERT_FALSE(actual_aligned.empty());
    EXPECT_EQ(out_rate.size(), input44.size() + static_cast<std::size_t>(latency))
        << "finish() must drain every fed sample at " << rate << " Hz";
    EXPECT_TRUE(
        std::all_of(out_rate.begin(), out_rate.end(), [](float v) { return std::isfinite(v); }));

    const std::size_t margin = static_cast<std::size_t>(rate) / 10;
    const double corr = correlation(actual_aligned, reference_aligned, margin);
    const double gain = rms(actual_aligned) / rms(reference_aligned);
    EXPECT_GT(corr, 0.98) << "rate " << rate << " Hz output diverges from the 48 kHz reference";
    EXPECT_NEAR(gain, 1.0, 0.1) << "rate " << rate << " Hz output level changed";
}

}  // namespace

TEST(ResampledRates, FortyFourOneMatchesThe48kReference) {
    expect_matches_48k_reference(44100);
}

TEST(ResampledRates, TwentyTwoOhFiveMatchesThe48kReference) {
    expect_matches_48k_reference(22050);
}

TEST(ResampledRates, SixteenMatchesThe48kReference) {
    expect_matches_48k_reference(16000);
}
