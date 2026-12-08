#ifndef DFN_DSP_AUDIO_FRAME_H_
#define DFN_DSP_AUDIO_FRAME_H_

// PCM16 <-> float32 conversion and hop-size framing.

#include <cstddef>
#include <cstdint>
#include <span>
#include <vector>

namespace dfn::dsp {

inline constexpr float kPcm16Scale = 32768.0f;
inline constexpr float kPcm16InvScale = 1.0f / kPcm16Scale;

[[nodiscard]] constexpr float pcm16_sample_to_float(std::int16_t sample) noexcept {
    return static_cast<float>(sample) * kPcm16InvScale;
}

// Rounds toward zero and saturates to the int16 range.
[[nodiscard]] std::int16_t float_sample_to_pcm16(float sample) noexcept;

void pcm16_to_float(std::span<const std::int16_t> input, std::span<float> output);
void float_to_pcm16(std::span<const float> input, std::span<std::int16_t> output);

[[nodiscard]] std::vector<float> pcm16_to_float(std::span<const std::int16_t> input);
[[nodiscard]] std::vector<std::int16_t> float_to_pcm16(std::span<const float> input);

// Splits a stream into frames of exactly `hop_size` samples, never duplicating, reordering or
// dropping a sample.
class frame_splitter {
   public:
    explicit frame_splitter(int hop_size) noexcept;

    void reset() noexcept;
    [[nodiscard]] constexpr std::size_t pending() const noexcept { return _pending.size(); }

    // Appends every complete frame to `frames` and returns how many were appended.
    std::size_t push(std::span<const float> input, std::vector<float>& frames);

    // Emits one zero-padded final frame; returns false when nothing was left.
    bool flush(std::vector<float>& frames);

   private:
    [[nodiscard]] constexpr int hop_size() const noexcept { return _hop_size; }

    int _hop_size = 1;
    std::vector<float> _pending;
};

}  // namespace dfn::dsp

#endif  // DFN_DSP_AUDIO_FRAME_H_
