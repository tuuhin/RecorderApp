#ifndef DFN_ENHANCER_MODEL_CONFIG_H_
#define DFN_ENHANCER_MODEL_CONFIG_H_

// DeepFilterNet model configuration from `config.ini`. Ref: DeepFilterNet/df/config.py,
// libDF/src/tract.rs. The DSP layer never hardcodes these values.

#include <algorithm>
#include <map>
#include <string>
#include <string_view>

namespace dfn::enhancer {

struct model_config {
    // [df]
    int sample_rate = 48000;
    int fft_size = 960;
    int hop_size = 480;
    int nb_erb = 32;
    int nb_df = 96;
    int min_nb_erb_freqs = 2;
    int df_order = 5;
    int df_lookahead = 2;
    float norm_tau = 1.0f;

    // [deepfilternet]
    int conv_lookahead = 2;
    int conv_ch = 64;

    // [train]
    std::string model_type = "deepfilternet3";

    // Derived.
    float norm_alpha = 0.99f;

    [[nodiscard]] constexpr int freq_size() const noexcept { return fft_size / 2 + 1; }
    [[nodiscard]] constexpr int erb_hidden() const noexcept { return conv_ch * nb_erb / 4; }

    [[nodiscard]] constexpr int lookahead() const noexcept {
        return std::max(df_lookahead, conv_lookahead);
    }

    // Model lookahead plus the STFT window delay.
    [[nodiscard]] constexpr int latency_samples() const noexcept {
        return lookahead() * hop_size + (fft_size - hop_size);
    }

    // Input frames each graph needs per call.
    [[nodiscard]] constexpr int encoder_window_frames() const noexcept {
        return conv_lookahead + 1;
    }
    [[nodiscard]] constexpr int erb_decoder_window_frames() const noexcept { return 1; }
    [[nodiscard]] static constexpr int df_decoder_window_frames() noexcept { return 4 + 1; }

    // Mirrors libDF's calc_norm_alpha.
    [[nodiscard]] static float compute_norm_alpha(int sample_rate, int hop_size, float tau);

    // Unknown sections and keys are ignored.
    [[nodiscard]] static model_config from_ini_string(std::string_view text);

    // Falls back to the DeepFilterNet 3 defaults when the file cannot be read (with `error`).
    [[nodiscard]] static model_config from_ini_file(std::string_view path,
                                                    std::string* error = nullptr);

    [[nodiscard]] static model_config deepfilternet3_default();

    // Throws std::invalid_argument for unusable values.
    void validate() const;

   private:
    void apply_section(std::string_view section, const std::map<std::string, std::string>& values);
};

}  // namespace dfn::enhancer

#endif  // DFN_ENHANCER_MODEL_CONFIG_H_
