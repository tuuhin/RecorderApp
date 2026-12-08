#ifndef DFN_ENHANCER_DEEPFILTER_ENGINE_H_
#define DFN_ENHANCER_DEEPFILTER_ENGINE_H_

// DeepFilterNet 3 pipeline for one stream. Ref: libDF/src/tract.rs.
//
// Output is delayed by `latency_samples()`; callers drop that many leading samples.
// `frames_per_call` hops share one model call per graph, and the output does not depend on
// how hops are split across calls.

#include <cstddef>
#include <memory>
#include <span>
#include <vector>

#include "enhancer_config.h"
#include "enhancer_state.h"
#include "model_config.h"
#include "onnx_backend.h"

namespace dfn::enhancer {

class DeepFilterEngine {
   public:
    DeepFilterEngine(model_config config, std::shared_ptr<model_runner> runner,
                     EnhancerOptions options = {});

    [[nodiscard]] const model_config& config() const noexcept { return _state.config; }
    [[nodiscard]] const EnhancerState& state() const noexcept { return _state; }
    [[nodiscard]] constexpr int frames_per_call() const noexcept {
        return _options.frames_per_call;
    }
    [[nodiscard]] constexpr bool progressive_ramp() const noexcept {
        return _options.progressive_ramp;
    }

    void reset();

    // Consumes and emits `hop_count * hop_size` samples.
    void process_frames(std::span<const float> noisy, std::size_t hop_count,
                        std::span<float> enhanced);
    void process_frames(const float* noisy, std::size_t hop_count, float* enhanced) {
        const auto samples = hop_count * static_cast<std::size_t>(_state.config.hop_size);
        process_frames(std::span{noisy, samples}, hop_count, std::span{enhanced, samples});
    }

    void process_frame(std::span<const float> noisy, std::span<float> enhanced) {
        process_frames(noisy, 1, enhanced);
    }

    // Idle for 1440 samples at frames_per_call == 1.
    [[nodiscard]] constexpr int latency_samples() const noexcept {
        return _state.config.latency_samples() +
               (_options.frames_per_call - 1) * _state.config.hop_size;
    }

    [[nodiscard]] constexpr float last_lsnr() const noexcept { return _last_lsnr; }
    [[nodiscard]] constexpr EnhancementStage last_stage() const noexcept { return _last_stage; }

    // Local SNR of every hop of the last chunk, oldest first.
    [[nodiscard]] std::span<const float> chunk_lsnrs() const noexcept {
        return std::span{_chunk_lsnrs}.first(_last_chunk_hops);
    }

    void set_post_filter_beta(float beta) noexcept;
    void set_attenuation_limit_db(float db) noexcept;

    // Exposed for tests.
    [[nodiscard]] EnhancementStage select_stage(float lsnr) const noexcept;

   private:
    [[nodiscard]] constexpr float post_filter_beta() const noexcept {
        return _options.post_filter_beta;
    }

    void process_chunk(std::span<const float> noisy, std::size_t hop_count,
                       std::span<float> enhanced);
    void seed_model_history();
    void run_decoder_stages(std::size_t hop_count);
    void push_feature_windows(std::span<const float> erb_feature,
                              std::span<const float> complex_feature);
    void push_decoder_windows(const encoder_result& result);
    void gather_df_history();

    EnhancerState _state;
    std::shared_ptr<model_runner> _runner;
    EnhancerOptions _options;
    std::vector<int> _erb_widths;
    std::vector<float> _complex_feature_scratch;

    // Per-chunk scratch, sized for `frames_per_call()` hops.
    std::vector<std::complex<float>> _chunk_spec;  // [hop_count][freq_size]
    std::vector<float> _encoder_erb_input;         // [hop_count + window - 1][nb_erb]
    std::vector<float> _encoder_spec_input;        // [hop_count + window - 1][2][nb_df]
    std::vector<float> _df_emb_input;              // [hop_count + df_window - 1][erb_hidden]
    std::vector<float> _df_c0_input;               // [hop_count + df_window - 1][conv_ch][nb_df]
    std::vector<encoder_result> _chunk_encoder;    // [hop_count]
    std::vector<EnhancementStage> _chunk_stage;    // [hop_count]
    std::vector<float> _chunk_lsnrs;               // [hop_count]
    std::vector<float> _chunk_mask;                // [hop_count][nb_erb]
    std::vector<float> _chunk_coefs;               // [hop_count][df_order][nb_df][2]

    float _last_lsnr = 0.0f;
    EnhancementStage _last_stage = EnhancementStage::kBypass;
    std::size_t _last_chunk_hops = 0;
};

}  // namespace dfn::enhancer

#endif  // DFN_ENHANCER_DEEPFILTER_ENGINE_H_
