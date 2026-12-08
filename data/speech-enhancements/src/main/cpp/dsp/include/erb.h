#ifndef DFN_DSP_ERB_H_
#define DFN_DSP_ERB_H_

// ERB filterbank and band processing. Ref: libDF/src/lib.rs.

#include <complex>
#include <span>
#include <vector>

namespace dfn::dsp {

// 9.265 * ln(1 + f / (24.7 * 9.265)).
[[nodiscard]] float erb_from_hz(float freq_hz);
[[nodiscard]] float hz_from_erb(float erb);

// Widths always sum to fft_size / 2 + 1.
[[nodiscard]] std::vector<int> erb_band_widths(int sample_rate, int fft_size, int nb_bands,
                                               int min_nb_freqs = 2);

[[nodiscard]] int erb_total_width(std::span<const int> widths);

void erb_band_correlation(std::span<const std::complex<float>> x,
                          std::span<const std::complex<float>> p, std::span<const int> widths,
                          std::span<float> out);

void erb_band_compress(std::span<const float> x, std::span<const int> widths, std::span<float> out);

void erb_interp_band_gain(std::span<float> out, std::span<const int> widths,
                          std::span<const float> gains);

void erb_apply_interp_band_gain(std::span<std::complex<float>> spectrum,
                                std::span<const int> widths, std::span<const float> gains);

}  // namespace dfn::dsp

#endif  // DFN_DSP_ERB_H_
