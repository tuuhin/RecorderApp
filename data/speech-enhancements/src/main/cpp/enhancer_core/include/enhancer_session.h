#ifndef DFN_ENHANCER_ENHANCER_SESSION_H_
#define DFN_ENHANCER_ENHANCER_SESSION_H_

// Streaming enhancement session: accepts float32 or PCM16 audio in any chunk size and emits
// enhanced audio in lockstep, delayed by `latency_samples()`. The output is independent of how
// the input was chunked.

#include <cstddef>
#include <cstdint>
#include <memory>
#include <span>
#include <vector>

#include "deepfilter_engine.h"
#include "enhancer_config.h"
#include "model_config.h"
#include "onnx_backend.h"

namespace dfn::enhancer {

class EnhancerSession {
   public:
    struct Stats {
        std::uint64_t input_samples = 0;
        std::uint64_t output_samples = 0;
        std::uint64_t frames_processed = 0;
        float last_lsnr = 0.0f;
        EnhancementStage last_stage = EnhancementStage::kBypass;
    };

    EnhancerSession(std::shared_ptr<model_runner> runner, model_config config,
                    EnhancerOptions options = {});

    // Appends the produced samples to `output` and returns their count.
    std::size_t process(std::span<const float> input, std::vector<float>& output);
    std::size_t process(const float* input, std::size_t count, std::vector<float>& output) {
        return process(std::span{input, count}, output);
    }

    std::size_t process_pcm16(std::span<const std::int16_t> input,
                              std::vector<std::int16_t>& output);
    std::size_t process_pcm16(const std::int16_t* input, std::size_t count,
                              std::vector<std::int16_t>& output) {
        return process_pcm16(std::span{input, count}, output);
    }

    // Pads a partial final chunk and drains the model / STFT tail into `output`.
    std::size_t flush(std::vector<float>& output);
    std::size_t flush_pcm16(std::vector<std::int16_t>& output);

    void reset();

    // Includes the chunking delay.
    [[nodiscard]] int latency_samples() const noexcept { return _engine.latency_samples(); }
    [[nodiscard]] constexpr const Stats& stats() const noexcept { return _stats; }
    [[nodiscard]] const model_config& config() const noexcept { return _engine.config(); }
    [[nodiscard]] DeepFilterEngine& engine() noexcept { return _engine; }
    [[nodiscard]] const DeepFilterEngine& engine() const noexcept { return _engine; }
    [[nodiscard]] const std::vector<float>& frame_lsnrs() const noexcept { return _frame_lsnrs; }

   private:
    // One during the progressive ramp, then the configured steady state.
    [[nodiscard]] std::size_t current_chunk_hops() const noexcept;
    void advance_chunk_hops() noexcept;

    void run_hops(std::span<const float> input, std::size_t hop_count, std::vector<float>& output);
    void drain_chunks(std::vector<float>& output);
    void emit_chunk_delay(std::vector<float>& output);

    DeepFilterEngine _engine;
    std::vector<float> _pending_frames;
    std::vector<float> _enhanced_scratch;
    std::vector<float> _frame_lsnrs;
    Stats _stats;
    std::size_t _chunk_hops = 1;
    bool _delay_emitted = false;
};

}  // namespace dfn::enhancer

#endif  // DFN_ENHANCER_ENHANCER_SESSION_H_
