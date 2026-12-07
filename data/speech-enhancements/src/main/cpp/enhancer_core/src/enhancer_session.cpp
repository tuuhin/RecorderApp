#include "enhancer_session.h"

#include <algorithm>
#include <cstddef>
#include <cstdint>
#include <ranges>
#include <span>
#include <utility>
#include <vector>

#include "audio_frame.h"

namespace dfn::enhancer {
namespace {

// Extra hops on flush: model lookahead plus STFT window delay, in hops.
[[nodiscard]] constexpr int flush_hop_count(const model_config& config) noexcept {
    return config.latency_samples() / config.hop_size;
}

}  // namespace

EnhancerSession::EnhancerSession(std::shared_ptr<model_runner> runner, model_config config,
                                 EnhancerOptions options)
    : _engine(std::move(config), std::move(runner), options) {}

void EnhancerSession::reset() {
    _engine.reset();
    _pending_frames.clear();
    _enhanced_scratch.clear();
    _frame_lsnrs.clear();
    _stats = Stats{};
    _chunk_hops = 1;
    _delay_emitted = false;
}

std::size_t EnhancerSession::current_chunk_hops() const noexcept {
    const auto steady = static_cast<std::size_t>(_engine.frames_per_call());
    return _engine.progressive_ramp() ? std::min(_chunk_hops, steady) : steady;
}

void EnhancerSession::advance_chunk_hops() noexcept {
    if (!_engine.progressive_ramp()) return;
    const auto steady = static_cast<std::size_t>(_engine.frames_per_call());
    _chunk_hops = _chunk_hops < 2 ? std::min<std::size_t>(2, steady) : steady;
}

void EnhancerSession::emit_chunk_delay(std::vector<float>& output) {
    if (_delay_emitted) return;
    _delay_emitted = true;

    const auto hop = static_cast<std::size_t>(_engine.config().hop_size);
    const auto hops = static_cast<std::size_t>(std::max(0, _engine.frames_per_call() - 1));
    output.insert(output.end(), hops * hop, 0.0f);
    _stats.output_samples += hops * hop;
}

void EnhancerSession::run_hops(std::span<const float> input, std::size_t hop_count,
                               std::vector<float>& output) {
    const auto hop = static_cast<std::size_t>(_engine.config().hop_size);
    const std::size_t samples = hop_count * hop;

    emit_chunk_delay(output);

    _enhanced_scratch.resize(samples);
    _engine.process_frames(input, hop_count, _enhanced_scratch);
    output.insert(output.end(), _enhanced_scratch.begin(), _enhanced_scratch.end());

    _stats.output_samples += samples;
    _stats.frames_processed += hop_count;
    _stats.last_lsnr = _engine.last_lsnr();
    _stats.last_stage = _engine.last_stage();

    const auto lsnrs = _engine.chunk_lsnrs();
    _frame_lsnrs.insert(_frame_lsnrs.end(), lsnrs.begin(), lsnrs.end());
}

void EnhancerSession::drain_chunks(std::vector<float>& output) {
    const auto hop = static_cast<std::size_t>(_engine.config().hop_size);
    std::size_t consumed = 0;

    while (true) {
        const std::size_t hops = current_chunk_hops();
        const std::size_t needed = hops * hop;
        if (_pending_frames.size() - consumed < needed) break;
        run_hops(std::span{_pending_frames}.subspan(consumed, needed), hops, output);
        consumed += needed;
        advance_chunk_hops();
    }

    if (consumed > 0) {
        _pending_frames.erase(_pending_frames.begin(),
                              _pending_frames.begin() + static_cast<std::ptrdiff_t>(consumed));
    }
}

std::size_t EnhancerSession::process(std::span<const float> input, std::vector<float>& output) {
    const std::size_t before = output.size();
    _stats.input_samples += input.size();
    _pending_frames.insert(_pending_frames.end(), input.begin(), input.end());
    drain_chunks(output);
    return output.size() - before;
}

std::size_t EnhancerSession::process_pcm16(std::span<const std::int16_t> input,
                                           std::vector<std::int16_t>& output) {
    const std::size_t before = output.size();
    const std::vector<float> converted = dsp::pcm16_to_float(input);

    std::vector<float> enhanced;
    enhanced.reserve(converted.size());
    process(converted, enhanced);

    const std::vector<std::int16_t> pcm = dsp::float_to_pcm16(enhanced);
    output.insert(output.end(), pcm.begin(), pcm.end());
    return output.size() - before;
}

std::size_t EnhancerSession::flush(std::vector<float>& output) {
    const std::size_t before = output.size();
    const auto hop = static_cast<std::size_t>(_engine.config().hop_size);
    const std::size_t chunk_samples = static_cast<std::size_t>(_engine.frames_per_call()) * hop;
    const auto fed = static_cast<std::size_t>(_stats.input_samples);

    // Round the fed length, not the boundaries, so the ramp cannot change the output.
    const std::size_t aligned = ((fed + chunk_samples - 1) / chunk_samples) * chunk_samples;
    const std::size_t processed = static_cast<std::size_t>(_stats.frames_processed) * hop;
    if (aligned > processed) {
        _pending_frames.resize(aligned - processed, 0.0f);
        while (!_pending_frames.empty()) {
            const std::size_t hops = std::min(current_chunk_hops(), _pending_frames.size() / hop);
            run_hops(std::span{_pending_frames}.first(hops * hop), hops, output);
            _pending_frames.erase(
                _pending_frames.begin(),
                _pending_frames.begin() + static_cast<std::ptrdiff_t>(hops * hop));
            advance_chunk_hops();
        }
    }

    // Push the model lookahead / STFT tail through the pipeline.
    const auto tail_hops = static_cast<std::size_t>(std::max(0, flush_hop_count(_engine.config())));
    std::vector<float> zeros(hop, 0.0f);
    for (const std::weakly_incrementable auto _ : std::views::iota(std::size_t{0}, tail_hops)) {
        (void)_;
        run_hops(zeros, 1, output);
    }

    return output.size() - before;
}

std::size_t EnhancerSession::flush_pcm16(std::vector<std::int16_t>& output) {
    const std::size_t before = output.size();
    std::vector<float> enhanced;
    flush(enhanced);

    const std::vector<std::int16_t> pcm = dsp::float_to_pcm16(enhanced);
    output.insert(output.end(), pcm.begin(), pcm.end());
    return output.size() - before;
}

}  // namespace dfn::enhancer
