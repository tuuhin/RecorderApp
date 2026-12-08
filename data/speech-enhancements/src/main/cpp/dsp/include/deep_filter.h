#ifndef DFN_DSP_DEEP_FILTER_H_
#define DFN_DSP_DEEP_FILTER_H_

// Deep filtering and the optional post-filter. Ref: libDF/src/tract.rs `df()`,
// libDF/src/lib.rs `post_filter`.

#include <complex>
#include <cstddef>
#include <span>

namespace dfn::dsp {

// out[t, f] = sum_k coefs[k, f] * history[k, f] over the first `nb_df` bins.
// history: `df_order * n_freqs` complex values, frame-major, oldest first.
// coefs:   `df_order * nb_df` complex values, `coefs[k * nb_df + f]`.
void apply_deep_filter(std::span<const std::complex<float>> history, std::size_t df_order,
                       std::span<const std::complex<float>> coefs, std::size_t nb_df,
                       std::size_t n_freqs, std::span<std::complex<float>> spectrum);

void apply_post_filter(std::span<const std::complex<float>> noisy,
                       std::span<std::complex<float>> enhanced, std::size_t count, float beta);

// out = (1 - alpha) * enhanced + alpha * noisy.
void apply_attenuation_limit(std::span<const std::complex<float>> noisy,
                             std::span<std::complex<float>> enhanced, std::size_t count,
                             float alpha);

}  // namespace dfn::dsp

#endif  // DFN_DSP_DEEP_FILTER_H_
