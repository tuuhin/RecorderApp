#include "resampler.h"

#include <algorithm>
#include <cmath>
#include <cstddef>
#include <cstdint>
#include <cstring>
#include <numbers>
#include <ranges>
#include <span>
#include <stdexcept>

namespace dfn::dsp {
namespace {

constexpr int kTaps = 16;            // kernel half-width in input samples
constexpr double kRolloff = 0.95;    // cutoff as a fraction of the smaller Nyquist frequency
constexpr double kKaiserBeta = 8.6;  // kaiser_fast-like window shape
constexpr int kPhases = 512;         // sub-sample resolution of the polyphase kernel

// Modified Bessel function of the first kind, order 0 (series expansion; converges quickly
// for the beta values used here).
[[nodiscard]] double bessel_i0(double x) noexcept {
    double sum = 1.0;
    double term = 1.0;
    const double half_x_sq = (x * x) / 4.0;
    for (const int k : std::views::iota(1, 64)) {
        term *= half_x_sq / static_cast<double>(k * k);
        sum += term;
        if (term < sum * 1e-17) break;
    }
    return sum;
}

[[nodiscard]] double sinc(double x) noexcept {
    if (std::abs(x) < 1e-12) {
        return 1.0;
    }
    const double arg = std::numbers::pi * x;
    return std::sin(arg) / arg;
}

}  // namespace

Resampler::Resampler(int input_rate, int output_rate)
    : _input_rate(input_rate), _output_rate(output_rate) {
    if (_input_rate <= 0 || _output_rate <= 0)
        throw std::invalid_argument("Resampler requires positive sample rates");

    _ratio = static_cast<double>(_input_rate) / static_cast<double>(_output_rate);
    _history.reserve(4096);
    build_kernel();
}

void Resampler::build_kernel() {
    if (is_identity()) return;

    const auto row_length = 2 * kTaps + 1;
    const double cutoff =
        0.5 * std::min(1.0, static_cast<double>(_output_rate) / static_cast<double>(_input_rate)) *
        kRolloff;

    const double i0_beta = bessel_i0(kKaiserBeta);

    kernel_.assign(static_cast<std::size_t>(kPhases) * row_length, 0.0f);

    for (int phase = 0; phase < kPhases; ++phase) {
        const double d = static_cast<double>(phase) / static_cast<double>(kPhases);
        auto row =
            std::span{kernel_}.subspan(static_cast<std::size_t>(phase) * row_length, row_length);
        double sum = 0.0;

        for (int j = -kTaps; j <= kTaps; ++j) {
            const double x = d - static_cast<double>(j);
            const double u = x / static_cast<double>(kTaps);
            double weight = 0.0;
            if (u > -1.0 && u < 1.0) {
                const double window = bessel_i0(kKaiserBeta * std::sqrt(1.0 - u * u)) / i0_beta;
                weight = 2.0 * cutoff * sinc(2.0 * cutoff * x) * window;
            }
            row[j + kTaps] = static_cast<float>(weight);
            sum += weight;
        }
        // Per-output normalization guarantees unity DC gain, matching the reference kernel.
        if (std::abs(sum) > 1e-12) {
            for (auto& coefficient : row)
                coefficient = static_cast<float>(static_cast<double>(coefficient) / sum);
        }
    }
}

void Resampler::reset() noexcept {
    _history.clear();
    _history_head = 0;
    _history_start = 0;
    _total_input = 0;
    _next_output = 0;
}

std::size_t Resampler::max_output_samples(std::size_t input_count) const {
    const double produced = static_cast<double>(input_count) * static_cast<double>(_output_rate) /
                            static_cast<double>(_input_rate);
    return static_cast<std::size_t>(std::ceil(produced)) + static_cast<std::size_t>(kTaps) + 4;
}

std::size_t Resampler::output_length(std::size_t input_count) const {
    if (is_identity()) {
        return input_count;
    }
    const double produced = static_cast<double>(input_count) * static_cast<double>(_output_rate) /
                            static_cast<double>(_input_rate);
    return static_cast<std::size_t>(std::llround(produced));
}

std::size_t Resampler::max_flush_outputs() const {
    if (is_identity()) return 0;
    // process() stops emitting once the window tail runs past the available input, so the
    // deferral is bounded by the kernel half-width in output samples plus rounding slack.
    const double deferred = static_cast<double>(kTaps) / _ratio + 2.0;
    return static_cast<std::size_t>(std::ceil(deferred)) + 4;
}

std::size_t Resampler::process(std::span<const float> input, std::span<float> out) {
    if (is_identity()) {
        const std::size_t n = std::min(input.size(), out.size());
        std::ranges::copy(input.first(n), out.begin());
        _total_input += input.size();
        _next_output += n;
        return n;
    }

    if (!input.empty()) {
        const std::size_t available = _history.size() - _history_head;
        // Reuse the prefix of the vector when it has been consumed.
        if (_history_head > 4096 && _history_head > available) {
            std::memmove(
                _history.data(), _history.data() + _history_head, sizeof(float) * available);
            _history.resize(available);
            _history_head = 0;
        }
        _history.insert(_history.end(), input.begin(), input.end());
        _total_input += input.size();
    }

    std::size_t written = 0;
    const std::int64_t last_available = static_cast<std::int64_t>(_total_input) - 1;
    while (written < out.size()) {
        const double position = static_cast<double>(_next_output) * _ratio;
        const auto center = static_cast<std::int64_t>(std::floor(position));
        // Need samples up to center + kTaps to compute this output.
        if (center + kTaps > last_available) break;

        out[written++] = interpolate(position);
        ++_next_output;
        trim_history(
            static_cast<std::int64_t>(std::floor(static_cast<double>(_next_output) * _ratio)));
    }
    return written;
}

std::size_t Resampler::flush(std::span<float> out) {
    const std::size_t target = output_length(_total_input);
    std::size_t written = 0;
    while (written < out.size() && _next_output < target) {
        const double position = static_cast<double>(_next_output) * _ratio;
        out[written++] = interpolate(position);
        ++_next_output;
    }
    return written;
}

float Resampler::sample_at(std::int64_t index) const noexcept {
    if (index < 0 || index < _history_start) return 0.0f;

    const std::size_t available = _history.size() - _history_head;
    const auto offset = static_cast<std::int64_t>(index) - _history_start;
    if (offset < 0 || static_cast<std::size_t>(offset) >= available) return 0.0f;
    return _history[_history_head + static_cast<std::size_t>(offset)];
}

float Resampler::interpolate(double position) const {
    const auto center = static_cast<std::int64_t>(std::floor(position));
    const double frac = position - static_cast<double>(center);
    const auto phase = static_cast<std::size_t>(
        std::min<long>(kPhases - 1, std::lround(frac * static_cast<double>(kPhases))));
    const auto row_offset = phase * static_cast<std::size_t>(2 * kTaps + 1);
    const auto* row = kernel_.data() + row_offset;

    double acc = 0.0;
    for (int j = -kTaps; j <= kTaps; ++j) {
        acc += static_cast<double>(row[j + kTaps]) *
               static_cast<double>(sample_at(center + static_cast<std::int64_t>(j)));
    }
    return static_cast<float>(acc);
}

void Resampler::trim_history(std::int64_t next_position) {
    const std::int64_t keep_from = std::max<std::int64_t>(0, next_position - kTaps);
    if (keep_from <= _history_start) return;

    const std::size_t available = _history.size() - _history_head;
    const auto advance = static_cast<std::size_t>(keep_from - _history_start);
    if (advance >= available) {
        _history.clear();
        _history_head = 0;
        _history_start = keep_from;
        return;
    }
    _history_head += advance;
    _history_start = keep_from;
    if (_history_head > 8192) {
        const std::size_t remaining = _history.size() - _history_head;
        std::memmove(_history.data(), _history.data() + _history_head, sizeof(float) * remaining);
        _history.resize(remaining);
        _history_head = 0;
    }
}

}  // namespace dfn::dsp
