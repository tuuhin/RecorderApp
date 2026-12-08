#include "dfn/benchmark/pipeline.h"

#include <algorithm>
#include <cstddef>
#include <span>
#include <stdexcept>
#include <string>
#include <vector>

#include "speech_enhancer_manager.h"

namespace dfn::benchmark {

std::vector<chunk_mode> chunk_modes(const wav_audio& audio) {
    std::vector<chunk_mode> modes;
    modes.push_back({"whole-file", audio.samples.size()});
    if (audio.sample_rate == kModelSampleRate && audio.samples.size() > kHopSamples) {
        modes.push_back({"480-samples", kHopSamples});
    }
    return modes;
}

pass_result run_pass(const std::string& model_dir, const wav_audio& audio,
                     std::size_t chunk_samples) {
    if (chunk_samples == 0) throw std::invalid_argument("chunk size must be positive");

    pass_result result;
    dfn::jni::speech_enhancer_manager manager{model_dir};
    if (!manager.prepare(audio.sample_rate)) {
        throw std::runtime_error("model files are unusable at " + model_dir);
    }
    result.latency_samples = manager.latency_samples();
    result.samples.reserve(audio.samples.size() + 16'384);

    const std::span<const float> samples{audio.samples};
    std::size_t offset = 0;
    while (offset < samples.size()) {
        const std::size_t count = std::min(chunk_samples, samples.size() - offset);
        const auto emitted = manager.stream_process(samples.subspan(offset, count));
        result.samples.insert(result.samples.end(), emitted.begin(), emitted.end());
        offset += count;
        ++result.calls;
    }

    const auto tail = manager.stream_finish();
    result.samples.insert(result.samples.end(), tail.begin(), tail.end());
    result.output_samples = result.samples.size();
    return result;
}

}  // namespace dfn::benchmark
