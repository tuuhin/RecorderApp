#ifndef DFN_DSP_RESAMPLER_H_
#define DFN_DSP_RESAMPLER_H_

// Polyphase windowed-sinc resampler.

#include <cstddef>
#include <cstdint>
#include <span>
#include <vector>

namespace dfn::dsp {

class Resampler {
   public:
    Resampler(int input_rate, int output_rate);

    [[nodiscard]] constexpr int input_rate() const noexcept { return _input_rate; }
    [[nodiscard]] constexpr int output_rate() const noexcept { return _output_rate; }
    [[nodiscard]] constexpr bool is_identity() const noexcept {
        return _input_rate == _output_rate;
    }

    void reset() noexcept;

    [[nodiscard]] std::size_t max_output_samples(std::size_t input_count) const;
    [[nodiscard]] std::size_t output_length(std::size_t input_count) const;
    [[nodiscard]] std::size_t max_flush_outputs() const;

    // Writes at most `out.size()` samples and returns how many were written.
    std::size_t process(std::span<const float> input, std::span<float> out);

    // Emits the remaining samples, treating input beyond the end as silence.
    std::size_t flush(std::span<float> out);

    [[nodiscard]] constexpr std::size_t total_input() const noexcept { return _total_input; }

   private:
    [[nodiscard]] float sample_at(std::int64_t index) const noexcept;
    [[nodiscard]] float interpolate(double position) const;
    void trim_history(std::int64_t next_position);
    void build_kernel();

    int _input_rate = 0;
    int _output_rate = 0;
    double _ratio = 1.0;  // input_rate / output_rate

    // One row of coefficients per sub-sample phase, built once per instance.
    std::vector<float> _kernel;

    std::vector<float> _history;
    std::size_t _history_head = 0;
    std::int64_t _history_start = 0;
    std::size_t _total_input = 0;
    std::uint64_t _next_output = 0;
};

}  // namespace dfn::dsp

#endif  // DFN_DSP_RESAMPLER_H_
