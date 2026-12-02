#ifndef DFN_ENHANCER_JNI_SPEECH_ENHANCER_MANAGER_H_
#define DFN_ENHANCER_JNI_SPEECH_ENHANCER_MANAGER_H_

#include <cstddef>
#include <cstdint>
#include <deque>
#include <memory>
#include <mutex>
#include <span>
#include <string>
#include <vector>

#include "enhancer_session.h"
#include "model_config.h"
#include "onnx_backend.h"
#include "resampler.h"

namespace dfn::jni {

struct enhance_options {
    float strength = 1.0f;
    bool adaptive_strength = false;
    float post_filter_beta = 0.0f;
    float attenuation_limit_db = 100.0f;
};

class speech_enhancer_manager {
   public:
    explicit speech_enhancer_manager(std::string model_dir);

    speech_enhancer_manager(const speech_enhancer_manager&) = delete;
    speech_enhancer_manager& operator=(const speech_enhancer_manager&) = delete;

    // Prepares the model for streams arriving at `sample_rate`; the engine runs at the
    // model's 48 kHz and non-matching rates are resampled on both sides.
    bool prepare(int sample_rate = 48'000);

    // Returns true when a session was actually reset.
    bool reset();

    [[nodiscard]] int latency_samples();

    // Feeds one chunk and returns the emitted samples; finish() drains the tail.
    std::span<const float> stream_process(std::span<const float> samples,
                                          const enhance_options& options = {});

    std::span<const float> stream_finish(const enhance_options& options = {});

   private:
    // Per-stream state used by the blend.
    struct stream_state {
        bool finished = false;
        std::uint64_t consumed = 0;       // input samples fed
        std::uint64_t emitted = 0;        // samples emitted
        std::deque<float> input_history;  // input kept for the blend
        std::uint64_t history_start = 0;
        float speech_reference_db = -200.0f;
    };

    // Blends the emitted batch against the input. mutex_ held.
    void blend_emitted(std::vector<float>& batch, std::uint64_t emitted_before,
                       const enhance_options& options);

    // Resamples the blended model-rate batch and appends it to `_results`. mutex_ held.
    void append_presented();

    // Drops input history the blend no longer needs. mutex_ held.
    void trim_history();

    [[nodiscard]] float input_at(std::uint64_t index) const;

    [[nodiscard]] bool validate_model_path() const;

    [[nodiscard]] const dfn::enhancer::model_config& config();
    void ensure_engine();

    std::recursive_mutex mutex_;

    std::string _model_dir;
    std::shared_ptr<const dfn::enhancer::model_config> _model_config;
    std::shared_ptr<dfn::enhancer::model_runner> _model_runner;
    std::shared_ptr<dfn::enhancer::EnhancerSession> _model_session;
    std::vector<float> _results;  // input-rate samples handed back to the caller
    std::vector<float> _blended;  // model-rate samples coming out of the blend
    std::unique_ptr<dfn::dsp::Resampler> _resampler_in;   // stream rate -> model rate
    std::unique_ptr<dfn::dsp::Resampler> _resampler_out;  // model rate -> stream rate
    int _sample_rate = 0;                                 // stream rate; 0 until prepare()
    stream_state _stream;
};

}  // namespace dfn::jni

#endif  // DFN_ENHANCER_JNI_SPEECH_ENHANCER_MANAGER_H_
