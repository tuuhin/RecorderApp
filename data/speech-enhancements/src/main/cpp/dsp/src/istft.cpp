#include "istft.h"

#include <algorithm>
#include <cstring>

namespace dfn::dsp {

Istft::Istft(stft_config config) : _stft_config(config) {
    validate_stft_config(_stft_config);
    _window = make_analysis_window(_stft_config.fft_size, _stft_config.hop_size);
    _synthesis_mem.assign(static_cast<std::size_t>(_stft_config.fft_size - _stft_config.hop_size),
                          0.0f);
    _fft_output.assign(static_cast<std::size_t>(_stft_config.fft_size), 0.0f);
    _fft = std::make_unique<RealFft>(_stft_config.fft_size);
}

void Istft::reset() {
    std::fill(_synthesis_mem.begin(), _synthesis_mem.end(), 0.0f);
}

void Istft::process(const std::complex<float>* spectrum, float* frame) {
    const int n = _stft_config.fft_size;
    const int hop = _stft_config.hop_size;
    const int history = n - hop;

    _fft->backward(std::span{spectrum, static_cast<std::size_t>(n_freqs())}, _fft_output);

    // Synthesis window (the analysis normalization is already part of the spectrum).
    const auto* window = _window.coefficients.data();
    for (int i = 0; i < n; ++i) {
        _fft_output[static_cast<std::size_t>(i)] *= window[i];
    }

    // Emit the overlap of the current frame with the buffered tail.
    for (int i = 0; i < hop; ++i) {
        frame[i] =
            _fft_output[static_cast<std::size_t>(i)] + _synthesis_mem[static_cast<std::size_t>(i)];
    }

    const int overlap = history - hop;  // N - 2*hop
    if (overlap > 0) {
        std::memmove(_synthesis_mem.data(),
                     _synthesis_mem.data() + hop,
                     sizeof(float) * static_cast<std::size_t>(overlap));
    }
    // Accumulate the second half of the frame (overlap-add) and store the tail.
    for (int i = 0; i < overlap; ++i) {
        _synthesis_mem[static_cast<std::size_t>(i)] +=
            _fft_output[static_cast<std::size_t>(hop + i)];
    }
    for (int i = overlap; i < history; ++i) {
        _synthesis_mem[static_cast<std::size_t>(i)] =
            _fft_output[static_cast<std::size_t>(hop + i)];
    }
}

std::vector<float> Istft::synthesize(const std::complex<float>* spectrogram, int frame_count) {
    const int hop = _stft_config.hop_size;
    const auto bins = static_cast<std::size_t>(n_freqs());
    std::vector<float> output(static_cast<std::size_t>(frame_count) *
                              static_cast<std::size_t>(hop));
    for (int f = 0; f < frame_count; ++f) {
        process(spectrogram + static_cast<std::size_t>(f) * bins,
                output.data() + static_cast<std::size_t>(f) * static_cast<std::size_t>(hop));
    }
    return output;
}

}  // namespace dfn::dsp
