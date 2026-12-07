#ifndef DFN_DSP_ISTFT_H_
#define DFN_DSP_ISTFT_H_

// Streaming inverse STFT with weighted overlap-add. Ref: libDF/src/lib.rs, frame_synthesis.

#include <complex>
#include <cstddef>
#include <memory>
#include <vector>

#include "fft.h"
#include "stft.h"

namespace dfn::dsp {

class Istft {
   public:
    explicit Istft(stft_config config);

    int n_freqs() const { return freq_size(_stft_config.fft_size); }

    const std::vector<float>& window() const { return _window.coefficients; }

    void reset();

    // Consumes one spectrum of n_freqs() bins and writes exactly hop_size() samples.
    void process(const std::complex<float>* spectrum, float* frame);

    // Reconstructs `frame_count` frames; the result is delayed by fft_size() - hop_size().
    std::vector<float> synthesize(const std::complex<float>* spectrogram, int frame_count);

   private:
    [[nodiscard]] const stft_config& config() const { return _stft_config; }
    [[nodiscard]] int fft_size() const { return _stft_config.fft_size; }
    [[nodiscard]] int hop_size() const { return _stft_config.hop_size; }

    stft_config _stft_config;
    analysis_window _window;
    std::vector<float> _synthesis_mem;
    std::vector<float> _fft_output;
    std::unique_ptr<RealFft> _fft;
};

}  // namespace dfn::dsp

#endif  // DFN_DSP_ISTFT_H_
