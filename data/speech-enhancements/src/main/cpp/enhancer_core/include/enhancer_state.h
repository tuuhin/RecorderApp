#ifndef DFN_ENHANCER_ENHANCER_STATE_H_
#define DFN_ENHANCER_ENHANCER_STATE_H_

// Per-stream DSP and model state.

#include <complex>
#include <vector>

#include "dsp_features.h"
#include "istft.h"
#include "model_config.h"
#include "onnx_backend.h"
#include "stft.h"

namespace dfn::enhancer {

// Fixed-size ring of spectra, oldest -> newest and contiguous.
class FrameRing {
   public:
    FrameRing() = default;
    FrameRing(int capacity_frames, int frame_size);

    void reset();
    void push(const std::complex<float>* frame);

    int capacity_frames() const { return _capacity_frames; }
    const std::complex<float>* data() const { return _data.data(); }

    // Index counted from the oldest frame.
    const std::complex<float>* frame(int index) const {
        return _data.data() +
               static_cast<std::size_t>(index) * static_cast<std::size_t>(_frame_size);
    }

   private:
    int frame_size() const { return _frame_size; }

    int _capacity_frames = 0;
    int _frame_size = 0;
    std::vector<std::complex<float>> _data;
};

struct EnhancerState {
    explicit EnhancerState(model_config config);

    void reset();

    model_config config;
    dsp::Stft stft;
    dsp::Istft istft;
    dsp::FeatureNormState normalization;
    recurrent_state recurrent;

    // Rolling model input windows.
    std::vector<float> erb_window;   // [encoder_window][nb_erb]
    std::vector<float> spec_window;  // [2][encoder_window][nb_df]
    std::vector<float> emb_window;   // [df_window][erb_hidden]
    std::vector<float> c0_window;    // [df_window][conv_ch][nb_df]

    // Rolling spectra used by the mask / deep-filter stages.
    FrameRing rolling_y;
    FrameRing rolling_x;

    // Scratch for one frame.
    std::vector<std::complex<float>> spectrum;
    std::vector<std::complex<float>> enhanced;
    std::vector<std::complex<float>> df_history;
    std::vector<float> erb_feature;
    std::vector<float> df_coefs;
};

}  // namespace dfn::enhancer

#endif  // DFN_ENHANCER_ENHANCER_STATE_H_
