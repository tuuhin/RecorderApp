#ifndef DFN_BENCHMARK_PIPELINE_H_
#define DFN_BENCHMARK_PIPELINE_H_

// Drives the production manager the way the JNI bridge does.

#include <cstddef>
#include <string>
#include <vector>

#include "dfn/benchmark/wav.h"

namespace dfn::benchmark {

inline constexpr std::size_t kHopSamples = 480;
inline constexpr int kModelSampleRate = 48'000;

struct chunk_mode {
    std::string label;
    std::size_t samples = 0;
};

struct pass_result {
    std::size_t calls = 0;
    std::size_t output_samples = 0;
    int latency_samples = 0;
    std::vector<float> samples;  // raw output, delay included
};

[[nodiscard]] std::vector<chunk_mode> chunk_modes(const wav_audio& audio);

// prepare -> stream_process in `chunk_samples` calls -> stream_finish, on a fresh manager so
// the model load stays inside the measured region.
[[nodiscard]] pass_result run_pass(const std::string& model_dir, const wav_audio& audio,
                                   std::size_t chunk_samples);

}  // namespace dfn::benchmark

#endif  // DFN_BENCHMARK_PIPELINE_H_
