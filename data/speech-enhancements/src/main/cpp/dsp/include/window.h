#ifndef DFN_DSP_WINDOW_H_
#define DFN_DSP_WINDOW_H_

// Vorbis window and analysis normalization. Ref: libDF/src/lib.rs (DFState::new).

#include <vector>

namespace dfn::dsp {

std::vector<float> make_vorbis_window(int fft_size);

// 2 * hop_size / fft_size^2.
float analysis_window_norm(int fft_size, int hop_size);

struct analysis_window {
    std::vector<float> coefficients;
    float norm = 1.0f;
};

analysis_window make_analysis_window(int fft_size, int hop_size);

}  // namespace dfn::dsp

#endif  // DFN_DSP_WINDOW_H_
