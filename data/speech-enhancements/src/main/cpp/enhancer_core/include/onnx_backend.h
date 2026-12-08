#ifndef DFN_ENHANCER_ONNX_BACKEND_H_
#define DFN_ENHANCER_ONNX_BACKEND_H_

// ONNX Runtime integration for the encoder, ERB decoder and DF decoder graphs. The graphs are
// the streaming variants from `onnx-tooling/prepare_models.py`; their layout and tensor shapes
// are validated at load time against `model_config`.

#include <algorithm>
#include <cstddef>
#include <cstdint>
#include <memory>
#include <ranges>
#include <span>
#include <string>
#include <string_view>
#include <vector>

#include "model_config.h"

namespace dfn::enhancer {

struct encoder_result {
    std::vector<float> e0;   // [conv_ch][nb_erb]
    std::vector<float> e1;   // [conv_ch][nb_erb/2]
    std::vector<float> e2;   // [conv_ch][nb_erb/4]
    std::vector<float> e3;   // [conv_ch][nb_erb/4]
    std::vector<float> emb;  // [erb_hidden]
    std::vector<float> c0;   // [conv_ch][nb_df]
    float lsnr = 0.0f;
};

struct tensor {
    std::string name;
    std::vector<int64_t> shape;  // -1 for dynamic dimensions
    int32_t element_type = 0;    // ONNX TensorProto element type
};

struct recurrent_state {
    std::vector<std::vector<float>> encoder;
    std::vector<std::vector<float>> erb_decoder;
    std::vector<std::vector<float>> df_decoder;

    void clear() noexcept {
        encoder.clear();
        erb_decoder.clear();
        df_decoder.clear();
    }
};

// `frames` blocks of `stride` floats, oldest first.
struct stacked_frames {
    std::span<const float> data;
    int stride = 0;
    int frames = 0;
};

class model_runner {
   public:
    virtual ~model_runner() = default;

    // feat_erb: [window][nb_erb]; feat_spec: [2][window][nb_df].
    virtual encoder_result run_encoder(std::span<const float> feat_erb, int window_frames,
                                       std::span<const float> feat_spec,
                                       recurrent_state& state) = 0;

    virtual const std::vector<float>& run_erb_decoder(const encoder_result& encoder,
                                                      recurrent_state& state) = 0;

    // Returns df_order*nb_df*2 values laid out as [df_order][nb_df][2].
    virtual const std::vector<float>& run_df_decoder(std::span<const float> emb_window,
                                                     std::span<const float> c0_window,
                                                     recurrent_state& state) = 0;

    virtual void init_state(recurrent_state& state) const = 0;

    // Multi-frame entry points: one call per chunk instead of one per hop. The defaults loop
    // the per-frame calls, so results stay bit-identical for any chunk size.
    virtual void run_encoder_frames(stacked_frames erb, stacked_frames spec, int window_frames,
                                    std::span<encoder_result> out, recurrent_state& state) {
        const auto window = static_cast<std::size_t>(window_frames);
        const auto erb_window = window * static_cast<std::size_t>(erb.stride);
        const auto spec_window = window * static_cast<std::size_t>(spec.stride);
        for (std::size_t i = 0; i < out.size(); ++i) {
            out[i] = run_encoder(
                erb.data.subspan(i * static_cast<std::size_t>(erb.stride), erb_window),
                window_frames,
                spec.data.subspan(i * static_cast<std::size_t>(spec.stride), spec_window),
                state);
        }
    }

    // `masks` receives mask_size floats per frame. Only frames whose stage needs a mask are
    // passed in, so the recurrent state advances exactly as in the per-frame path.
    virtual void run_erb_decoder_frames(std::span<const encoder_result> encoders, int mask_size,
                                        std::span<float> masks, recurrent_state& state) {
        const auto size = static_cast<std::size_t>(mask_size);
        for (std::size_t i = 0; i < encoders.size(); ++i) {
            const std::vector<float>& mask = run_erb_decoder(encoders[i], state);
            const auto count = std::min(size, mask.size());
            auto dst = masks.subspan(i * size, size);
            std::ranges::copy(mask | std::views::take(count), dst.begin());
        }
    }

    // `coefs` receives one [df_order][nb_df][2] block per frame.
    virtual void run_df_decoder_frames(stacked_frames emb, stacked_frames c0, int window_frames,
                                       int coef_size, std::span<float> coefs,
                                       recurrent_state& state) {
        const auto window = static_cast<std::size_t>(window_frames);
        const auto size = static_cast<std::size_t>(coef_size);
        const auto emb_window = window * static_cast<std::size_t>(emb.stride);
        const auto c0_window = window * static_cast<std::size_t>(c0.stride);
        const std::size_t frames = size == 0 ? 0 : coefs.size() / size;
        for (std::size_t i = 0; i < frames; ++i) {
            const std::vector<float>& frame = run_df_decoder(
                emb.data.subspan(i * static_cast<std::size_t>(emb.stride), emb_window),
                c0.data.subspan(i * static_cast<std::size_t>(c0.stride), c0_window),
                state);
            auto dst = coefs.subspan(i * size, size);
            const auto count = std::min(size, frame.size());
            std::ranges::copy(frame | std::views::take(count), dst.begin());
        }
    }
};

class onnx_backend_runner : public model_runner {
   public:
    struct Options {
        int intra_op_threads = 1;
        int inter_op_threads = 1;
        bool use_nnapi = false;
        int graph_optimization_level = 99;  // ORT_ENABLE_ALL
    };

    [[nodiscard]] static std::unique_ptr<onnx_backend_runner> from_files(
        std::string_view encoder_path, std::string_view erb_decoder_path,
        std::string_view df_decoder_path, const model_config& config, Options options,
        std::string* error);

    [[nodiscard]] static std::unique_ptr<onnx_backend_runner> from_memory(
        std::span<const std::uint8_t> encoder, std::span<const std::uint8_t> erb_decoder,
        std::span<const std::uint8_t> df_decoder, const model_config& config, Options options,
        std::string* error);

    ~onnx_backend_runner() override;

    [[nodiscard]] const std::vector<tensor>& encoder_inputs() const noexcept;
    [[nodiscard]] const std::vector<tensor>& encoder_outputs() const noexcept;
    [[nodiscard]] const std::vector<tensor>& erb_decoder_inputs() const noexcept;
    [[nodiscard]] const std::vector<tensor>& df_decoder_inputs() const noexcept;

    encoder_result run_encoder(std::span<const float> feat_erb, int window_frames,
                               std::span<const float> feat_spec, recurrent_state& state) override;
    const std::vector<float>& run_erb_decoder(const encoder_result& encoder,
                                              recurrent_state& state) override;
    const std::vector<float>& run_df_decoder(std::span<const float> emb_window,
                                             std::span<const float> c0_window,
                                             recurrent_state& state) override;
    void init_state(recurrent_state& state) const override;

    // TODO(multi-frame): override the *_frames entry points with one Run() per chunk once the
    // graphs carry a dynamic time axis. The expected IO contract is in
    // `onnx-tooling/dynamic_t_export.md`; until then a chunk costs T Run() calls per graph.

   private:
    struct Impl;
    onnx_backend_runner();
    bool init(const model_config& config, std::string* error);

    std::unique_ptr<Impl> _impl;
};

}  // namespace dfn::enhancer

#endif  // DFN_ENHANCER_ONNX_BACKEND_H_
