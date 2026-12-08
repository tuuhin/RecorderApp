#include "deepfilter_engine.h"

#include <algorithm>
#include <cmath>
#include <complex>
#include <cstddef>
#include <cstring>
#include <ranges>
#include <span>
#include <stdexcept>
#include <utility>
#include <vector>

#include "deep_filter.h"
#include "dsp_features.h"
#include "erb.h"

namespace dfn::enhancer {
namespace {

template <typename T>
void shift_and_append(std::vector<T>& window, std::size_t frame_length, std::span<const T> frame) {
    if (frame_length == 0 || window.size() < frame_length) {
        return;
    }
    const auto frame_span = frame.first(frame_length);
    auto win_span = std::span{window};

    if (win_span.size() > frame_length) {
        const std::size_t keep = win_span.size() - frame_length;
        // Left shift in place; std::memmove is safe for overlapping trivially copyable elements.
        std::memmove(win_span.data(), win_span.subspan(frame_length).data(), sizeof(T) * keep);
    }

    auto tail = win_span.subspan(win_span.size() - frame_length, frame_length);
    std::ranges::copy(frame_span, tail.begin());
}

// Number of history frames the stacked inputs of one chunk need in front of its first hop.
[[nodiscard]] std::size_t encoder_history(const model_config& cfg) noexcept {
    return static_cast<std::size_t>(cfg.encoder_window_frames() - 1);
}

[[nodiscard]] constexpr std::size_t df_history() noexcept {
    return static_cast<std::size_t>(model_config::df_decoder_window_frames() - 1);
}

[[nodiscard]] constexpr bool needs_erb_gains(EnhancementStage stage) noexcept {
    return stage == EnhancementStage::kErbOnly || stage == EnhancementStage::kErbAndDf;
}

}  // namespace

DeepFilterEngine::DeepFilterEngine(model_config config, std::shared_ptr<model_runner> runner,
                                   EnhancerOptions options)
    : _state(std::move(config)), _runner(std::move(runner)), _options(options) {
    if (_runner == nullptr) {
        throw std::invalid_argument("DeepFilterEngine requires a model runner");
    }
    if (_options.frames_per_call < 1) {
        throw std::invalid_argument("frames_per_call must be at least 1");
    }
    _state.config.validate();
    _erb_widths = dsp::erb_band_widths(_state.config.sample_rate,
                                       _state.config.fft_size,
                                       _state.config.nb_erb,
                                       _state.config.min_nb_erb_freqs);
    if (dsp::erb_total_width(_erb_widths) != _state.config.freq_size()) {
        throw std::invalid_argument("ERB filterbank does not cover every frequency bin");
    }
    _complex_feature_scratch.assign(2 * static_cast<std::size_t>(_state.config.nb_df), 0.0f);

    const auto frames = static_cast<std::size_t>(_options.frames_per_call);
    const auto nb_erb = static_cast<std::size_t>(_state.config.nb_erb);
    const auto nb_df = static_cast<std::size_t>(_state.config.nb_df);
    const auto window = static_cast<std::size_t>(_state.config.encoder_window_frames());
    const auto df_window = static_cast<std::size_t>(model_config::df_decoder_window_frames());
    const auto hidden = static_cast<std::size_t>(_state.config.erb_hidden());
    const auto conv_ch = static_cast<std::size_t>(_state.config.conv_ch);

    _chunk_spec.assign(frames * static_cast<std::size_t>(_state.config.freq_size()), {0.0f, 0.0f});
    _encoder_erb_input.assign((frames + window - 1) * nb_erb, 0.0f);
    _encoder_spec_input.assign((frames + window - 1) * 2 * nb_df, 0.0f);
    _df_emb_input.assign((frames + df_window - 1) * hidden, 0.0f);
    _df_c0_input.assign((frames + df_window - 1) * conv_ch * nb_df, 0.0f);
    _chunk_encoder.assign(frames, encoder_result{});
    _chunk_stage.assign(frames, EnhancementStage::kBypass);
    _chunk_lsnrs.assign(frames, 0.0f);
    _chunk_mask.assign(frames * nb_erb, 0.0f);
    _chunk_coefs.assign(frames * static_cast<std::size_t>(_state.config.df_order) * nb_df * 2,
                        0.0f);

    _runner->init_state(_state.recurrent);
}

void DeepFilterEngine::reset() {
    _state.reset();
    std::ranges::fill(_complex_feature_scratch, 0.0f);
    std::ranges::fill(_chunk_spec, std::complex<float>{0.0f, 0.0f});
    std::ranges::fill(_encoder_erb_input, 0.0f);
    std::ranges::fill(_encoder_spec_input, 0.0f);
    std::ranges::fill(_df_emb_input, 0.0f);
    std::ranges::fill(_df_c0_input, 0.0f);
    std::ranges::fill(_chunk_lsnrs, 0.0f);
    std::ranges::fill(_chunk_mask, 0.0f);
    std::ranges::fill(_chunk_coefs, 0.0f);
    std::ranges::fill(_chunk_stage, EnhancementStage::kBypass);
    _runner->init_state(_state.recurrent);
    _last_lsnr = 0.0f;
    _last_stage = EnhancementStage::kBypass;
    _last_chunk_hops = 0;
}

void DeepFilterEngine::set_post_filter_beta(float beta) noexcept {
    _options.post_filter_beta = std::max(0.0f, beta);
}

void DeepFilterEngine::set_attenuation_limit_db(float db) noexcept {
    _options.attenuation_limit_db = db;
}

EnhancementStage DeepFilterEngine::select_stage(float lsnr) const noexcept {
    if (!_options.enable_erb_stage) {
        return EnhancementStage::kBypass;
    }
    if (lsnr < _options.min_db_thresh) {
        return EnhancementStage::kSilence;
    }
    if (lsnr > _options.max_db_erb_thresh) {
        return EnhancementStage::kBypass;
    }
    if (lsnr > _options.max_db_df_thresh || !_options.enable_df_stage) {
        return EnhancementStage::kErbOnly;
    }
    return EnhancementStage::kErbAndDf;
}

void DeepFilterEngine::push_feature_windows(std::span<const float> erb_feature,
                                            std::span<const float> complex_feature) {
    const model_config& cfg = _state.config;
    const auto nb_erb = static_cast<std::size_t>(cfg.nb_erb);
    const auto complex_len = 2 * static_cast<std::size_t>(cfg.nb_df);

    // ERB window: [window][nb_erb].
    shift_and_append(_state.erb_window, nb_erb, erb_feature);

    // Complex feature window: [window][2][nb_df].
    shift_and_append(_state.spec_window, complex_len, complex_feature);
}

void DeepFilterEngine::push_decoder_windows(const encoder_result& result) {
    const model_config& cfg = _state.config;
    shift_and_append(
        _state.emb_window, static_cast<std::size_t>(cfg.erb_hidden()), std::span{result.emb});
    shift_and_append(_state.c0_window,
                     static_cast<std::size_t>(cfg.conv_ch) * static_cast<std::size_t>(cfg.nb_df),
                     std::span{result.c0});
}

void DeepFilterEngine::gather_df_history() {
    const model_config& cfg = _state.config;
    const auto n_freqs = static_cast<std::size_t>(cfg.freq_size());
    const auto df_order = static_cast<std::size_t>(cfg.df_order);
    auto history_span = std::span{_state.df_history};

    for (const std::weakly_incrementable auto k : std::views::iota(std::size_t{0}, df_order)) {
        const auto frame_span = std::span{_state.rolling_x.frame(static_cast<int>(k)), n_freqs};
        auto dst = history_span.subspan(k * n_freqs, n_freqs);
        std::ranges::copy(frame_span, dst.begin());
    }
}

void DeepFilterEngine::seed_model_history() {
    const model_config& cfg = _state.config;
    const auto nb_erb = static_cast<std::size_t>(cfg.nb_erb);
    const auto complex_len = 2 * static_cast<std::size_t>(cfg.nb_df);
    const auto window = static_cast<std::size_t>(cfg.encoder_window_frames());
    const auto hist = encoder_history(cfg);

    // The rolling windows already hold the causal-convolution history of the next hop.
    std::ranges::copy(std::span{_state.erb_window}.subspan((window - hist) * nb_erb, hist * nb_erb),
                      _encoder_erb_input.begin());
    std::ranges::copy(
        std::span{_state.spec_window}.subspan((window - hist) * complex_len, hist * complex_len),
        _encoder_spec_input.begin());

    const auto df_win = static_cast<std::size_t>(model_config::df_decoder_window_frames());
    const auto df_hist = df_history();
    const auto hidden = static_cast<std::size_t>(cfg.erb_hidden());
    const auto c0_stride =
        static_cast<std::size_t>(cfg.conv_ch) * static_cast<std::size_t>(cfg.nb_df);

    std::ranges::copy(
        std::span{_state.emb_window}.subspan((df_win - df_hist) * hidden, df_hist * hidden),
        _df_emb_input.begin());
    std::ranges::copy(
        std::span{_state.c0_window}.subspan((df_win - df_hist) * c0_stride, df_hist * c0_stride),
        _df_c0_input.begin());
}

void DeepFilterEngine::run_decoder_stages(std::size_t hop_count) {
    const model_config& cfg = _state.config;
    const auto nb_erb = static_cast<std::size_t>(cfg.nb_erb);
    const auto df_order = static_cast<std::size_t>(cfg.df_order);
    const auto nb_df = static_cast<std::size_t>(cfg.nb_df);
    const auto hidden = static_cast<std::size_t>(cfg.erb_hidden());
    const auto c0_stride = static_cast<std::size_t>(cfg.conv_ch) * nb_df;
    const auto coef_size = df_order * nb_df * 2;
    const auto df_win = static_cast<std::size_t>(model_config::df_decoder_window_frames());

    // Frames needing a graph form consecutive runs, so one call covers a whole run.
    std::size_t first = 0;
    while (first < hop_count) {
        if (!needs_erb_gains(_chunk_stage[first])) {
            ++first;
            continue;
        }
        std::size_t end = first;
        while (end < hop_count && needs_erb_gains(_chunk_stage[end])) {
            ++end;
        }
        const std::size_t frames = end - first;
        _runner->run_erb_decoder_frames(
            std::span<const encoder_result>{_chunk_encoder}.subspan(first, frames),
            cfg.nb_erb,
            std::span{_chunk_mask}.subspan(first * nb_erb, frames * nb_erb),
            _state.recurrent);
        first = end;
    }

    first = 0;
    while (first < hop_count) {
        if (_chunk_stage[first] != EnhancementStage::kErbAndDf) {
            ++first;
            continue;
        }
        std::size_t end = first;
        while (end < hop_count && _chunk_stage[end] == EnhancementStage::kErbAndDf) {
            ++end;
        }
        const std::size_t frames = end - first;
        const auto stacked = static_cast<int>(frames + df_win - 1);
        _runner->run_df_decoder_frames(
            stacked_frames{std::span<const float>{_df_emb_input}.subspan(
                               first * hidden, static_cast<std::size_t>(stacked) * hidden),
                           static_cast<int>(hidden),
                           stacked},
            stacked_frames{std::span{_df_c0_input}.subspan(
                               first * c0_stride, static_cast<std::size_t>(stacked) * c0_stride),
                           static_cast<int>(c0_stride),
                           stacked},
            static_cast<int>(df_win),
            static_cast<int>(coef_size),
            std::span{_chunk_coefs}.subspan(first * coef_size, frames * coef_size),
            _state.recurrent);
        first = end;
    }
}

void DeepFilterEngine::process_chunk(std::span<const float> noisy, std::size_t hop_count,
                                     std::span<float> enhanced) {
    const model_config& cfg = _state.config;
    const auto n_freqs = static_cast<std::size_t>(cfg.freq_size());
    const auto nb_erb = static_cast<std::size_t>(cfg.nb_erb);
    const auto nb_df = static_cast<std::size_t>(cfg.nb_df);
    const auto df_order = static_cast<std::size_t>(cfg.df_order);
    const auto hop = static_cast<std::size_t>(cfg.hop_size);
    const auto enc_hist = encoder_history(cfg);
    const auto complex_len = 2 * nb_df;

    // 1. Seed the stacked inputs with the pre-chunk history, then STFT and features.
    seed_model_history();
    for (std::size_t i = 0; i < hop_count; ++i) {
        auto spec_span = std::span{_chunk_spec}.subspan(i * n_freqs, n_freqs);
        _state.stft.process(noisy.data() + i * hop, spec_span.data());

        dsp::feat_erb(spec_span,
                      _erb_widths,
                      cfg.norm_alpha,
                      _state.normalization.erb_state,
                      _state.erb_feature);

        auto complex_feat_span = std::span{_complex_feature_scratch}.first(complex_len);
        dsp::feat_cplx_transposed(
            spec_span, nb_df, cfg.norm_alpha, _state.normalization.unit_state, complex_feat_span);
        push_feature_windows(_state.erb_feature, complex_feat_span);

        std::ranges::copy(
            _state.erb_feature,
            _encoder_erb_input.begin() + static_cast<std::ptrdiff_t>((enc_hist + i) * nb_erb));
        std::ranges::copy(complex_feat_span,
                          _encoder_spec_input.begin() +
                              static_cast<std::ptrdiff_t>((enc_hist + i) * complex_len));
    }

    // 2. Encoder, one call for the whole chunk.
    const auto enc_frames = enc_hist + hop_count;
    _runner->run_encoder_frames(
        stacked_frames{std::span{_encoder_erb_input}.first(enc_frames * nb_erb),
                       static_cast<int>(nb_erb),
                       static_cast<int>(enc_frames)},
        stacked_frames{std::span{_encoder_spec_input}.first(enc_frames * complex_len),
                       static_cast<int>(complex_len),
                       static_cast<int>(enc_frames)},
        cfg.encoder_window_frames(),
        std::span{_chunk_encoder}.first(hop_count),
        _state.recurrent);

    // 3. Stage selection and the decoder input windows for every hop.
    const auto df_hist = df_history();
    const auto hidden = static_cast<std::size_t>(cfg.erb_hidden());
    const auto c0_stride = static_cast<std::size_t>(cfg.conv_ch) * nb_df;
    for (std::size_t i = 0; i < hop_count; ++i) {
        push_decoder_windows(_chunk_encoder[i]);
        _chunk_stage[i] = select_stage(_chunk_encoder[i].lsnr);
        _chunk_lsnrs[i] = _chunk_encoder[i].lsnr;
        std::ranges::copy(
            std::span{_chunk_encoder[i].emb},
            _df_emb_input.begin() + static_cast<std::ptrdiff_t>((df_hist + i) * hidden));
        std::ranges::copy(
            std::span{_chunk_encoder[i].c0},
            _df_c0_input.begin() + static_cast<std::ptrdiff_t>((df_hist + i) * c0_stride));
        std::ranges::fill(std::span{_chunk_mask}.subspan(i * nb_erb, nb_erb), 0.0f);
    }

    _last_lsnr = _chunk_lsnrs[hop_count - 1];
    _last_stage = _chunk_stage[hop_count - 1];
    _last_chunk_hops = hop_count;

    // 4. Mask and deep-filter decoding for the frames that need them.
    run_decoder_stages(hop_count);

    // 5. Per-hop synthesis, in stream order.
    const auto coef_size = df_order * nb_df * 2;
    auto enh_span = std::span{_state.enhanced}.first(n_freqs);
    for (std::size_t i = 0; i < hop_count; ++i) {
        const auto spec_span = std::span{_chunk_spec}.subspan(i * n_freqs, n_freqs);
        auto out_hop = enhanced.subspan(i * hop, hop);

        _state.rolling_y.push(spec_span.data());
        _state.rolling_x.push(spec_span.data());

        const auto delayed_frame = std::span{_state.rolling_y.frame(cfg.df_order - 1), n_freqs};
        std::ranges::copy(delayed_frame, enh_span.begin());

        const EnhancementStage stage = _chunk_stage[i];
        if (stage == EnhancementStage::kSilence) {
            std::ranges::fill(enh_span, std::complex<float>{0.0f, 0.0f});
        } else if (needs_erb_gains(stage)) {
            const auto mask = std::span{_chunk_mask}.subspan(i * nb_erb, nb_erb);
            dsp::erb_apply_interp_band_gain(enh_span, _erb_widths, mask);
        }

        if (stage == EnhancementStage::kErbAndDf) {
            gather_df_history();
            const auto coefs = std::span{_chunk_coefs}.subspan(i * coef_size, coef_size);
            const auto coef_complex = std::span{
                reinterpret_cast<const std::complex<float>*>(coefs.data()), df_order * nb_df};
            dsp::apply_deep_filter(
                _state.df_history, df_order, coef_complex, nb_df, n_freqs, enh_span);
        }

        // 6. Post filter and attenuation limit against the noisy output frame.
        const int lookahead = cfg.lookahead();
        const int noisy_index = _state.rolling_x.capacity_frames() - lookahead - 1;
        const auto noisy_spectrum = std::span{_state.rolling_x.frame(noisy_index), n_freqs};

        if (needs_erb_gains(stage) && _options.post_filter_beta > 0.0f) {
            dsp::apply_post_filter(noisy_spectrum, enh_span, n_freqs, _options.post_filter_beta);
        }
        if (_options.attenuation_limit_db < 100.0f) {
            const float alpha = std::pow(10.0f, -std::abs(_options.attenuation_limit_db) / 20.0f);
            dsp::apply_attenuation_limit(noisy_spectrum, enh_span, n_freqs, alpha);
        }

        _state.istft.process(enh_span.data(), out_hop.data());
    }
}

void DeepFilterEngine::process_frames(std::span<const float> noisy, std::size_t hop_count,
                                      std::span<float> enhanced) {
    const auto hop = static_cast<std::size_t>(_state.config.hop_size);
    const std::size_t samples = hop_count * hop;
    const auto input = noisy.first(samples);
    const auto output = enhanced.first(samples);
    const auto batch = static_cast<std::size_t>(_options.frames_per_call);

    for (std::size_t done = 0; done < hop_count; done += batch) {
        const std::size_t hops = std::min(batch, hop_count - done);
        process_chunk(
            input.subspan(done * hop, hops * hop), hops, output.subspan(done * hop, hops * hop));
    }
}

}  // namespace dfn::enhancer
