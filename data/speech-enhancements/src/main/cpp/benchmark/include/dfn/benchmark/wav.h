#ifndef DFN_BENCHMARK_WAV_H_
#define DFN_BENCHMARK_WAV_H_

// Mono WAV reader: PCM16 or float32, any rate, WAVE_FORMAT_EXTENSIBLE accepted.

#include <cstddef>
#include <filesystem>
#include <string>
#include <vector>

namespace dfn::benchmark {

struct wav_audio {
    int sample_rate = 0;
    int bits_per_sample = 0;
    bool is_float = false;
    std::vector<float> samples;  // mono, normalised to [-1, 1)

    [[nodiscard]] double duration_seconds() const noexcept {
        return sample_rate <= 0
                   ? 0.0
                   : static_cast<double>(samples.size()) / static_cast<double>(sample_rate);
    }

    [[nodiscard]] const char* format_name() const noexcept {
        return is_float ? "mono float32" : "mono PCM16";
    }
};

// Returns false and fills `error` when the file is not a mono PCM16 / float32 RIFF/WAVE file.
[[nodiscard]] bool load_wav(const std::filesystem::path& path, wav_audio& out, std::string& error);

}  // namespace dfn::benchmark

#endif  // DFN_BENCHMARK_WAV_H_
