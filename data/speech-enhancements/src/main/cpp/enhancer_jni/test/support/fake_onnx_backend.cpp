// Host-only fake for dfn::enhancer::onnx_backend_runner: delegates every call to the
// deterministic dfn::test::StubRunner so the production speech_enhancer_manager can be
// exercised without ONNX Runtime, Android or model files.
#include "onnx_backend.h"

#include <memory>
#include <span>
#include <string>
#include <string_view>
#include <utility>
#include <vector>

#include "support/stub_runner.h"

namespace dfn::enhancer {

struct onnx_backend_runner::Impl {
    std::unique_ptr<dfn::test::StubRunner> stub;
};

onnx_backend_runner::onnx_backend_runner() = default;

onnx_backend_runner::~onnx_backend_runner() = default;

std::unique_ptr<onnx_backend_runner> onnx_backend_runner::from_files(
    std::string_view encoder_path, std::string_view erb_decoder_path,
    std::string_view df_decoder_path, const model_config& config, Options options,
    std::string* error) {
    (void)encoder_path;
    (void)erb_decoder_path;
    (void)df_decoder_path;
    (void)options;
    auto runner = std::unique_ptr<onnx_backend_runner>(new onnx_backend_runner());
    runner->impl_ = std::make_unique<Impl>();
    runner->impl_->stub = std::make_unique<dfn::test::StubRunner>(config);
    if (error != nullptr) error->clear();
    return runner;
}

encoder_result onnx_backend_runner::run_encoder(std::span<const float> feat_erb, int window_frames,
                                                std::span<const float> feat_spec,
                                                recurrent_state& state) {
    return impl_->stub->run_encoder(feat_erb, window_frames, feat_spec, state);
}

const std::vector<float>& onnx_backend_runner::run_erb_decoder(const encoder_result& encoder,
                                                               recurrent_state& state) {
    return impl_->stub->run_erb_decoder(encoder, state);
}

const std::vector<float>& onnx_backend_runner::run_df_decoder(std::span<const float> emb_window,
                                                              std::span<const float> c0_window,
                                                              recurrent_state& state) {
    return impl_->stub->run_df_decoder(emb_window, c0_window, state);
}

void onnx_backend_runner::init_state(recurrent_state& state) const {
    impl_->stub->init_state(state);
}

bool onnx_backend_runner::init(const model_config& config, std::string* error) {
    (void)config;
    if (error != nullptr) error->clear();
    return true;
}

}  // namespace dfn::enhancer
