#ifndef DFN_DSP_FFT_H_
#define DFN_DSP_FFT_H_

// Real FFT over PFFFT. Transforms are unnormalized, so backward() yields N * IFFT.
// Ref: libDF/src/lib.rs (DFState) uses realfft with the same convention.

#include <complex>
#include <cstddef>
#include <memory>
#include <span>

struct PFFFT_Setup;

namespace dfn::dsp {

class RealFft {
   public:
    explicit RealFft(int fft_size);
    ~RealFft() = default;

    RealFft(const RealFft&) = delete;
    RealFft& operator=(const RealFft&) = delete;
    RealFft(RealFft&&) noexcept = default;
    RealFft& operator=(RealFft&&) noexcept = default;

    // `input`: fft_size() samples. `output`: freq_size() bins.
    void forward(std::span<const float> input, std::span<std::complex<float>> output);

    // `input`: freq_size() bins (imaginary part of DC/Nyquist ignored). `output`: fft_size()
    // samples, scaled by fft_size().
    void backward(std::span<const std::complex<float>> input, std::span<float> output);

   private:
    [[nodiscard]] constexpr int fft_size() const noexcept { return _fft_size; }
    [[nodiscard]] constexpr int freq_size() const noexcept { return _fft_size / 2 + 1; }

    struct SetupDeleter {
        void operator()(PFFFT_Setup* setup) const noexcept;
    };
    struct AlignedBufferDeleter {
        void operator()(float* ptr) const noexcept;
    };

    int _fft_size = 0;
    std::unique_ptr<PFFFT_Setup, SetupDeleter> _setup;
    std::unique_ptr<float, AlignedBufferDeleter> _packed;  // N floats, PFFFT real layout
    std::unique_ptr<float, AlignedBufferDeleter> _work;    // N floats of scratch
};

}  // namespace dfn::dsp

#endif  // DFN_DSP_FFT_H_
