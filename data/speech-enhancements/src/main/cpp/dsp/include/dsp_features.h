#ifndef DFN_DSP_FEATURES_H_
#define DFN_DSP_FEATURES_H_

// ERB and complex feature extraction for the encoder. Ref: libDF/src/lib.rs, `feat_erb`,
// `feat_cplx` and the `band_*_norm` helpers.

#include <complex>
#include <cstddef>
#include <span>
#include <vector>

namespace dfn::dsp {

inline constexpr float kMeanNormInitMin = -60.0f;
inline constexpr float kMeanNormInitMax = -90.0f;
inline constexpr float kUnitNormInitMin = 0.001f;
inline constexpr float kUnitNormInitMax = 0.0001f;
inline constexpr float kErbFeatureScale = 1.0f / 40.0f;
inline constexpr float kErbEnergyEpsilon = 1e-10f;

// Persistent exponential normalization state for one audio channel.
struct FeatureNormState {
    std::vector<float> erb_state;   // nb_erb
    std::vector<float> unit_state;  // nb_df

    void reset(int nb_erb, int nb_df);
};

void init_linear_state(std::span<float> state, float min, float max);

// `state` and `out` must both hold `widths.size()` entries.
void feat_erb(std::span<const std::complex<float>> spectrum, std::span<const int> widths,
              float alpha, std::span<float> state, std::span<float> out);

void feat_cplx(std::span<const std::complex<float>> spectrum, std::size_t nb_df, float alpha,
               std::span<float> state, std::span<std::complex<float>> out);

// Same as feat_cplx but real parts first, then imaginary parts.
void feat_cplx_transposed(std::span<const std::complex<float>> spectrum, std::size_t nb_df,
                          float alpha, std::span<float> state, std::span<float> out);

void feat_erb_sequence(std::span<const std::complex<float>> spectrogram, std::size_t frame_count,
                       std::span<const int> widths, float alpha, std::span<float> state,
                       std::span<float> out);

}  // namespace dfn::dsp

#endif  // DFN_DSP_FEATURES_H_
