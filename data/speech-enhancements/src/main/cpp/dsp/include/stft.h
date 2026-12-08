#ifndef DFN_DSP_STFT_H_
#define DFN_DSP_STFT_H_

// Streaming STFT. Ref: libDF/src/lib.rs, frame_analysis.

#include <complex>
#include <cstddef>
#include <memory>
#include <vector>

#include "fft.h"
#include "window.h"

namespace dfn::dsp {

struct stft_config {
    int fft_size = 960;
    int hop_size = 480;
};

int freq_size(int fft_size);

// Throws std::invalid_argument for configurations the DSP layer cannot represent.
void validate_stft_config(const stft_config& config);

class Stft {
   public:
    explicit Stft(stft_config config);

    [[nodiscard]] int fft_size() const { return _stft_config.fft_size; }
    [[nodiscard]] int hop_size() const { return _stft_config.hop_size; }
    [[nodiscard]] int n_freqs() const { return freq_size(_stft_config.fft_size); }

    [[nodiscard]] const std::vector<float>& window() const { return _analysis_window.coefficients; }
    [[nodiscard]] float window_norm() const { return _analysis_window.norm; }

    void reset();

    // Consumes exactly hop_size() samples and writes n_freqs() complex bins.
    void process(const float* frame, std::complex<float>* spectrum);

    // Analyzes every complete frame of `signal`; returns `frame_count * n_freqs()` bins.
    std::vector<std::complex<float>> analyze(const float* signal, std::size_t count,
                                             int* frame_count = nullptr);

   private:
    [[nodiscard]] const stft_config& config() const { return _stft_config; }

    stft_config _stft_config;
    analysis_window _analysis_window;
    std::vector<float> _input;
    std::vector<float> _analysis_memory;
    std::unique_ptr<RealFft> _fft;
};

}  // namespace dfn::dsp

#endif  // DFN_DSP_STFT_H_
