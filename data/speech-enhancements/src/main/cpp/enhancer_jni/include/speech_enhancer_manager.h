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
    // `frames_per_call` hops per inference call; values > 1 add that many hops to the latency.
    explicit speech_enhancer_manager(std::string model_dir, int frames_per_call = 1);

    speech_enhancer_manager(const speech_enhancer_manager&) = delete;
    speech_enhancer_manager& operator=(const speech_enhancer_manager&) = delete;

    // The engine runs at 48 kHz; other rates are resampled on both sides.
    bool prepare(int sample_rate = 48'000);

    // Returns true when a session was actually reset.
    bool reset();

    [[nodiscard]] int latency_samples();

    std::span<const float> stream_process(std::span<const float> samples,
                                          const enhance_options& options = {});

    std::span<const float> stream_finish(const enhance_options& options = {});

   private:
    struct stream_state {
        bool finished = false;
        std::uint64_t consumed = 0;
        std::uint64_t emitted = 0;
        std::deque<float> input_history;
        std::uint64_t history_start = 0;
        float speech_reference_db = -200.0f;
    };

    void blend_emitted(std::vector<float>& batch, std::uint64_t emitted_before,
                       const enhance_options& options);
    void append_presented();
    void trim_history();

    [[nodiscard]] float input_at(std::uint64_t index) const;

    [[nodiscard]] bool validate_model_path() const;

    [[nodiscard]] const dfn::enhancer::model_config& config();
    void ensure_engine();

    std::recursive_mutex _mutex;

    std::string _model_dir;
    int _frames_per_call = 1;
    std::shared_ptr<const dfn::enhancer::model_config> _model_config;
    std::shared_ptr<dfn::enhancer::model_runner> _model_runner;
    std::shared_ptr<dfn::enhancer::EnhancerSession> _model_session;
    std::vector<float> _results;                          // input-rate samples handed to the caller
    std::vector<float> _blended;                          // model-rate samples out of the blend
    std::unique_ptr<dfn::dsp::Resampler> _resampler_in;   // stream rate -> model rate
    std::unique_ptr<dfn::dsp::Resampler> _resampler_out;  // model rate -> stream rate
    int _sample_rate = 0;                                 // 0 until prepare()
    stream_state _stream;
};

}  // namespace dfn::jni

#endif  // DFN_ENHANCER_JNI_SPEECH_ENHANCER_MANAGER_H_
