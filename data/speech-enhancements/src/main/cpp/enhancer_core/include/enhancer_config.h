#ifndef DFN_ENHANCER_ENHANCER_CONFIG_H_
#define DFN_ENHANCER_ENHANCER_CONFIG_H_

// Runtime options of the engine; model geometry lives in model_config.

namespace dfn::enhancer {

// Stage selected from the local SNR estimate.
enum class EnhancementStage {
    kSilence,  // lsnr < min_db_thresh
    kBypass,   // lsnr > max_db_erb_thresh
    kErbOnly,  // lsnr > max_db_df_thresh
    kErbAndDf,
};

struct EnhancerOptions {
    float post_filter_beta = 0.0f;
    float attenuation_limit_db = 100.0f;  // >= 100 disables the limit

    // libDF defaults.
    float min_db_thresh = -10.0f;
    float max_db_erb_thresh = 30.0f;
    float max_db_df_thresh = 20.0f;

    bool enable_erb_stage = true;
    bool enable_df_stage = true;

    // Hops batched into one call per graph; must be >= 1. Values > 1 add
    // `(frames_per_call - 1)` hops of delay and are reported by latency_samples().
    int frames_per_call = 1;

    // Ramps 1 -> 2 -> frames_per_call so the first hop is emitted early. Does not change the
    // concatenated output.
    bool progressive_ramp = true;

    int intra_op_threads = 1;
    int inter_op_threads = 1;
    bool use_nnapi = false;
};

}  // namespace dfn::enhancer

#endif  // DFN_ENHANCER_ENHANCER_CONFIG_H_
