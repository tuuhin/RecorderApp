// Multi-frame ("T hops per inference call") streaming: batching, chunking, the progressive
// ramp and the chunking delay. Everything here runs against the deterministic StubRunner,
// whose batched entry points are the loop-based defaults of `model_runner`, so the
// expected output is the per-frame output of the same engine.

#include <gtest/gtest.h>

#include <algorithm>
#include <bit>
#include <cmath>
#include <cstddef>
#include <cstdint>
#include <memory>
#include <span>
#include <stdexcept>
#include <vector>

#include "deepfilter_engine.h"
#include "enhancer_session.h"
#include "support/stub_runner.h"

namespace dfn::enhancer {
namespace {

model_config test_config() {
    return model_config::deepfilternet3_default();
}

std::shared_ptr<test::StubRunner> make_runner(const model_config& config) {
    return std::make_shared<test::StubRunner>(config);
}

std::vector<float> make_signal(std::size_t samples) {
    std::vector<float> signal(samples);
    for (std::size_t i = 0; i < samples; ++i) {
        const auto t = static_cast<float>(i);
        signal[i] = 0.35f * std::sin(0.01f * t) + 0.12f * std::sin(0.31f * t) +
                    0.05f * std::sin(0.003f * t);
    }
    return signal;
}

void expect_bit_identical(const std::vector<float>& expected, const std::vector<float>& actual,
                          std::string_view what) {
    ASSERT_EQ(actual.size(), expected.size()) << what;
    for (std::size_t i = 0; i < expected.size(); ++i) {
        ASSERT_EQ(std::bit_cast<std::uint32_t>(actual[i]),
                  std::bit_cast<std::uint32_t>(expected[i]))
            << what << " index " << i;
    }
}

// Runs the engine one hop at a time through the single-hop entry point.
std::vector<float> run_per_frame(DeepFilterEngine& engine, const std::vector<float>& input) {
    const auto hop = static_cast<std::size_t>(engine.config().hop_size);
    std::vector<float> output(input.size(), 0.0f);
    for (std::size_t offset = 0; offset + hop <= input.size(); offset += hop) {
        engine.process_frame(std::span<const float>{input}.subspan(offset, hop),
                             std::span<float>{output}.subspan(offset, hop));
    }
    return output;
}

// Hands `hops_per_call` hops to `process_frames` per call. The iteration count deliberately
// is not a divisor of the frame count, so the last call is a short batch.
std::vector<float> run_hops_per_call(DeepFilterEngine& engine, const std::vector<float>& input,
                                     std::size_t hops_per_call) {
    const auto hop = static_cast<std::size_t>(engine.config().hop_size);
    const std::size_t frames = input.size() / hop;
    std::vector<float> output(frames * hop, 0.0f);

    std::size_t frame = 0;
    std::size_t step = 1;
    while (frame < frames) {
        const std::size_t hops = std::min({hops_per_call, frames - frame, step});
        const std::size_t offset = frame * hop;
        engine.process_frames(std::span<const float>{input}.subspan(offset, hops * hop),
                              hops,
                              std::span<float>{output}.subspan(offset, hops * hop));
        frame += hops;
        ++step;
    }
    return output;
}

struct stream_result {
    std::vector<float> output;
    std::size_t latency = 0;
    std::uint64_t fed = 0;
    std::uint64_t frames = 0;
};

stream_result run_stream(const std::vector<float>& input, std::size_t chunk, int frames_per_call,
                         bool progressive_ramp = true) {
    const model_config config = test_config();
    EnhancerOptions options;
    options.frames_per_call = frames_per_call;
    options.progressive_ramp = progressive_ramp;

    EnhancerSession session(make_runner(config), config, options);
    stream_result result;
    result.latency = static_cast<std::size_t>(session.latency_samples());
    result.output.reserve(input.size() + 8 * static_cast<std::size_t>(config.hop_size));

    for (std::size_t offset = 0; offset < input.size(); offset += chunk) {
        const std::size_t count = std::min(chunk, input.size() - offset);
        session.process(input.data() + offset, count, result.output);
    }
    session.flush(result.output);

    result.fed = session.stats().input_samples;
    result.frames = session.stats().frames_processed;
    return result;
}

// ------------------------------------------------------------------- single-hop regression

TEST(MultiFramePipeline, SingleHopIsBitIdenticalToProcessFrame) {
    const model_config config = test_config();
    const std::vector<float> input = make_signal(37 * static_cast<std::size_t>(config.hop_size));

    DeepFilterEngine reference(config, make_runner(config));
    const std::vector<float> expected = run_per_frame(reference, input);

    DeepFilterEngine batched(config, make_runner(config));
    const std::vector<float> actual = run_hops_per_call(batched, input, 1);

    expect_bit_identical(expected, actual, "process_frames(n_hops = 1) vs process_frame");
}

TEST(MultiFramePipeline, ChunkedEngineMatchesPerFrameAtAnyFramesPerCall) {
    const model_config config = test_config();
    const std::vector<float> input = make_signal(41 * static_cast<std::size_t>(config.hop_size));

    DeepFilterEngine reference(config, make_runner(config));
    const std::vector<float> expected = run_per_frame(reference, input);

    // The loop-based batched defaults of model_runner must be output-identical: batching
    // only changes how many frames share one call, never the arithmetic.
    for (const int frames_per_call : {2, 3, 5, 10}) {
        EnhancerOptions options;
        options.frames_per_call = frames_per_call;
        DeepFilterEngine engine(config, make_runner(config), options);
        const std::vector<float> actual = run_hops_per_call(engine, input, 5);
        expect_bit_identical(
            expected, actual, "frames_per_call " + std::to_string(frames_per_call));
    }
}

TEST(MultiFramePipeline, RejectsInvalidFramesPerCall) {
    const model_config config = test_config();
    EnhancerOptions options;
    options.frames_per_call = 0;
    EXPECT_THROW(DeepFilterEngine(config, make_runner(config), options), std::invalid_argument);
}

// Records the windows the engine hands to each graph. The batched path must assemble, for
// every hop, exactly the window the per-frame path passes - including the history frames a
// chunk inherits from the previous one.
class window_recording_runner : public model_runner {
   public:
    explicit window_recording_runner(const model_config& config) : _config(config), _stub(config) {}

    void init_state(recurrent_state& state) const override { _stub.init_state(state); }

    encoder_result run_encoder(std::span<const float> feat_erb, int window_frames,
                               std::span<const float> feat_spec, recurrent_state& state) override {
        const auto erb_len =
            static_cast<std::size_t>(window_frames) * static_cast<std::size_t>(_config.nb_erb);
        const auto spec_len =
            static_cast<std::size_t>(window_frames) * 2 * static_cast<std::size_t>(_config.nb_df);
        encoder_erb_windows.emplace_back(feat_erb.begin(), feat_erb.begin() + erb_len);
        encoder_spec_windows.emplace_back(feat_spec.begin(), feat_spec.begin() + spec_len);
        return _stub.run_encoder(feat_erb, window_frames, feat_spec, state);
    }

    const std::vector<float>& run_erb_decoder(const encoder_result& encoder,
                                              recurrent_state& state) override {
        return _stub.run_erb_decoder(encoder, state);
    }

    const std::vector<float>& run_df_decoder(std::span<const float> emb_window,
                                             std::span<const float> c0_window,
                                             recurrent_state& state) override {
        const auto win = static_cast<std::size_t>(model_config::df_decoder_window_frames());
        const auto emb_len = win * static_cast<std::size_t>(_config.erb_hidden());
        const auto c0_len = win * static_cast<std::size_t>(_config.conv_ch) *
                            static_cast<std::size_t>(_config.nb_df);
        decoder_emb_windows.emplace_back(emb_window.begin(), emb_window.begin() + emb_len);
        decoder_c0_windows.emplace_back(c0_window.begin(), c0_window.begin() + c0_len);
        return _stub.run_df_decoder(emb_window, c0_window, state);
    }

    std::vector<std::vector<float>> encoder_erb_windows;
    std::vector<std::vector<float>> encoder_spec_windows;
    std::vector<std::vector<float>> decoder_emb_windows;
    std::vector<std::vector<float>> decoder_c0_windows;

   private:
    model_config _config;
    test::StubRunner _stub;
};

void expect_same_windows(const std::vector<std::vector<float>>& expected,
                         const std::vector<std::vector<float>>& actual, std::string_view what) {
    ASSERT_EQ(actual.size(), expected.size()) << what;
    for (std::size_t i = 0; i < expected.size(); ++i) {
        expect_bit_identical(
            expected[i], actual[i], std::string{what} + " call " + std::to_string(i));
    }
}

TEST(MultiFramePipeline, BatchedCallsSeeTheSameWindowsAsPerFrame) {
    const model_config config = test_config();
    const std::vector<float> input = make_signal(24 * static_cast<std::size_t>(config.hop_size));

    auto reference_runner = std::make_shared<window_recording_runner>(config);
    DeepFilterEngine reference(config, reference_runner);
    run_per_frame(reference, input);

    EnhancerOptions options;
    options.frames_per_call = 5;
    auto batched_runner = std::make_shared<window_recording_runner>(config);
    DeepFilterEngine batched(config, batched_runner, options);
    run_hops_per_call(batched, input, 5);

    expect_same_windows(reference_runner->encoder_erb_windows,
                        batched_runner->encoder_erb_windows,
                        "encoder ERB window");
    expect_same_windows(reference_runner->encoder_spec_windows,
                        batched_runner->encoder_spec_windows,
                        "encoder spectrum window");
    expect_same_windows(reference_runner->decoder_emb_windows,
                        batched_runner->decoder_emb_windows,
                        "DF decoder embedding window");
    expect_same_windows(reference_runner->decoder_c0_windows,
                        batched_runner->decoder_c0_windows,
                        "DF decoder c0 window");
}

// ------------------------------------------------------------------------ stream accounting

TEST(MultiFrameSession, EmitsEveryFedSampleForEveryChunking) {
    const model_config config = test_config();
    const auto hop = static_cast<std::size_t>(config.hop_size);
    const std::vector<float> input = make_signal(97 * hop + 137);

    for (const int frames_per_call : {1, 2, 3, 5, 10}) {
        for (const bool ramp : {false, true}) {
            const std::size_t chunk_hop = hop * static_cast<std::size_t>(frames_per_call);
            const stream_result reference = run_stream(input, input.size(), frames_per_call, ramp);

            for (const std::size_t chunk : {std::size_t{1},
                                            std::size_t{7},
                                            hop - 1,
                                            hop,
                                            hop + 1,
                                            chunk_hop,
                                            chunk_hop + 1,
                                            std::size_t{5000},
                                            input.size() + 1}) {
                const stream_result actual = run_stream(input, chunk, frames_per_call, ramp);

                EXPECT_EQ(actual.fed, input.size());
                // The chunking delay is part of the reported latency and is emitted as a
                // silence prefix, so the drain always covers every fed sample.
                ASSERT_GE(actual.output.size(), input.size() + actual.latency)
                    << "T=" << frames_per_call << " chunk=" << chunk;
                ASSERT_GE(actual.output.size() - actual.latency, input.size())
                    << "T=" << frames_per_call << " chunk=" << chunk;
                // No duplicates and no gaps: the same stream, however it was fed.
                expect_bit_identical(
                    reference.output,
                    actual.output,
                    "T=" + std::to_string(frames_per_call) + " chunk=" + std::to_string(chunk));
            }
        }
    }
}

TEST(MultiFrameSession, ExactChunkMultiplesEmitInputPlusLatency) {
    const model_config config = test_config();
    const auto hop = static_cast<std::size_t>(config.hop_size);

    for (const int frames_per_call : {1, 2, 3, 5, 10}) {
        const std::size_t frames = 12 * static_cast<std::size_t>(frames_per_call);
        const std::vector<float> input = make_signal(frames * hop);
        const stream_result result = run_stream(input, 3 * hop, frames_per_call, false);

        EXPECT_EQ(result.output.size(), input.size() + result.latency) << "T=" << frames_per_call;
        EXPECT_EQ(result.output.size() - result.latency, input.size()) << "T=" << frames_per_call;
    }
}

// ------------------------------------------------------------------ chunk / ramp invariance

TEST(MultiFrameSession, OutputIsIndependentOfChunking) {
    const model_config config = test_config();
    const auto hop = static_cast<std::size_t>(config.hop_size);
    const std::vector<float> input = make_signal(60 * hop + 211);

    for (const int frames_per_call : {1, 2, 5, 10}) {
        const stream_result reference = run_stream(input, input.size(), frames_per_call);
        ASSERT_FALSE(reference.output.empty());

        for (const std::size_t chunk : {std::size_t{1},
                                        std::size_t{17},
                                        hop - 1,
                                        hop,
                                        hop + 1,
                                        std::size_t{2400},
                                        std::size_t{9600},
                                        std::size_t{20000}}) {
            const stream_result actual = run_stream(input, chunk, frames_per_call);
            expect_bit_identical(
                reference.output,
                actual.output,
                "T=" + std::to_string(frames_per_call) + " chunk=" + std::to_string(chunk));
        }
    }
}

TEST(MultiFrameSession, ProgressiveRampOnlyChangesScheduling) {
    const model_config config = test_config();
    const auto hop = static_cast<std::size_t>(config.hop_size);
    const std::vector<float> input = make_signal(43 * hop + 99);

    for (const int frames_per_call : {1, 2, 3, 5, 10}) {
        for (const std::size_t chunk : {std::size_t{1}, hop, std::size_t{4096}}) {
            const stream_result ramped = run_stream(input, chunk, frames_per_call, true);
            const stream_result steady = run_stream(input, chunk, frames_per_call, false);
            expect_bit_identical(
                steady.output,
                ramped.output,
                "T=" + std::to_string(frames_per_call) + " chunk=" + std::to_string(chunk));
        }
    }
}

TEST(MultiFrameSession, RampStartsWithOneHopChunks) {
    const model_config config = test_config();
    const auto hop = static_cast<std::size_t>(config.hop_size);
    const std::size_t frames = 8;
    const std::vector<float> input = make_signal(frames * hop);

    EnhancerOptions ramped_options;
    ramped_options.frames_per_call = 5;
    ramped_options.progressive_ramp = true;
    EnhancerSession ramped(make_runner(config), config, ramped_options);

    EnhancerOptions steady_options = ramped_options;
    steady_options.progressive_ramp = false;
    EnhancerSession steady(make_runner(config), config, steady_options);

    std::vector<float> ramped_output;
    std::vector<float> steady_output;
    std::vector<std::size_t> ramped_hops;
    std::vector<std::size_t> steady_hops;
    for (std::size_t i = 0; i < frames; ++i) {
        ramped.process(input.data() + i * hop, hop, ramped_output);
        steady.process(input.data() + i * hop, hop, steady_output);
        ramped_hops.push_back(ramped_output.size() / hop);
        steady_hops.push_back(steady_output.size() / hop);
    }

    // Chunking delay (4 hops) + a 1-hop chunk as soon as the first hop arrives, then a
    // 2-hop chunk at the third hop and 5-hop chunks from the eighth hop on.
    EXPECT_EQ(ramped_hops[0], 5u);
    EXPECT_EQ(ramped_hops[1], 5u);
    EXPECT_EQ(ramped_hops[2], 7u);
    EXPECT_EQ(ramped_hops[6], 7u);
    EXPECT_EQ(ramped_hops[7], 12u);

    // Without the ramp nothing is emitted until a whole chunk is buffered.
    EXPECT_EQ(steady_hops[3], 0u);
    EXPECT_EQ(steady_hops[4], 9u);
}

// ------------------------------------------------------------------------------- latency

TEST(MultiFrameSession, LatencyIncludesTheChunkingDelay) {
    const model_config config = test_config();
    const int base = config.lookahead() * config.hop_size + (config.fft_size - config.hop_size);

    for (const int frames_per_call : {1, 2, 3, 5, 10}) {
        EnhancerOptions options;
        options.frames_per_call = frames_per_call;
        EnhancerSession session(make_runner(config), config, options);
        EXPECT_EQ(session.latency_samples(), base + (frames_per_call - 1) * config.hop_size)
            << "T=" << frames_per_call;
    }

    EnhancerSession single_hop(make_runner(config), test_config(), EnhancerOptions{});
    EXPECT_EQ(single_hop.latency_samples(), 1440);
}

}  // namespace
}  // namespace dfn::enhancer
