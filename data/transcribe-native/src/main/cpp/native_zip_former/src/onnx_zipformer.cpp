#include "onnx_zipformer.h"

#include <android/log.h>
#include <sys/stat.h>

#include <cinttypes>
#include <cstring>
#include <mutex>
#include <utility>

#define LOG_TAG "ONNX_ZIP_FORMER"
#define LOG_I(...) __android_log_print(ANDROID_LOG_INFO, LOG_TAG, __VA_ARGS__)
#define LOG_E(...) __android_log_print(ANDROID_LOG_ERROR, LOG_TAG, __VA_ARGS__)
#define LOG_D(...) __android_log_print(ANDROID_LOG_DEBUG, LOG_TAG, __VA_ARGS__)

#if defined(DEBUG) || !defined(NDEBUG)
#define IS_DEBUG 1
#else
#define IS_DEBUG 0
#endif

namespace {

bool check_file_exists(const std::string& path) {
    struct stat buffer{};
    return stat(path.c_str(), &buffer) == 0;
}

// Token timestamps are expressed in seconds relative to the current segment.
int64_t to_millis(float seconds) {
    return static_cast<int64_t>(seconds * 1000.0f);
}

transcription_result read_hypothesis(const SherpaOnnxOnlineRecognizer* recognizer,
                                     const SherpaOnnxOnlineStream* stream) {
    transcription_result result{};

    const auto* hypothesis = SherpaOnnxGetOnlineStreamResult(recognizer, stream);
    if (hypothesis == nullptr) return result;

    if (hypothesis->text != nullptr && std::strlen(hypothesis->text) > 0) {
        result.text = hypothesis->text;
        if (hypothesis->timestamps != nullptr && hypothesis->count > 0) {
            result.start_time_millis = to_millis(hypothesis->timestamps[0]);
            result.end_time_millis = to_millis(hypothesis->timestamps[hypothesis->count - 1]);
        }
    }

    SherpaOnnxDestroyOnlineRecognizerResult(hypothesis);
    return result;
}

void decode_until_drained(const SherpaOnnxOnlineRecognizer* recognizer,
                          const SherpaOnnxOnlineStream* stream) {
    while (SherpaOnnxIsOnlineStreamReady(recognizer, stream)) {
        SherpaOnnxDecodeOnlineStream(recognizer, stream);
    }
}

}  // namespace

zip_former::zip_former() = default;

zip_former::~zip_former() {
    cleanup();
}

zip_former::zip_former(zip_former&& other) noexcept {
    *this = std::move(other);
}

zip_former& zip_former::operator=(zip_former&& other) noexcept {
    if (this != &other) {
        std::scoped_lock lock(_mutex, other._mutex);

        cleanup_locked();

        _online_recognizer = other._online_recognizer;
        _online_stream = other._online_stream;
        _isReady = other._isReady;
        _current_segment = std::move(other._current_segment);
        _segment_id = other._segment_id;

        other._online_recognizer = nullptr;
        other._online_stream = nullptr;
        other._isReady = false;
        other._segment_id = 1;
    }
    return *this;
}

void zip_former::cleanup() {
    std::lock_guard<std::mutex> lock(_mutex);
    cleanup_locked();
}

void zip_former::cleanup_locked() {
    if (_online_stream) {
        LOG_D("CLEARING ONLINE STREAM");
        SherpaOnnxDestroyOnlineStream(_online_stream);
        _online_stream = nullptr;
    }
    if (_online_recognizer) {
        LOG_D("CLEARING ONLINE RECOGNIZER");
        SherpaOnnxDestroyOnlineRecognizer(_online_recognizer);
        _online_recognizer = nullptr;
    }
    _isReady = false;
    _current_segment.clear();
}

bool zip_former::Initialize(const std::string& encoder_path, const std::string& decoder_path,
                            const std::string& joiner_path, const std::string& tokens_path) {
    cleanup();

    if (!check_file_exists(encoder_path) || !check_file_exists(decoder_path) ||
        !check_file_exists(joiner_path) || !check_file_exists(tokens_path)) {
        LOG_E("MODEL FILE NOT FOUND. encoder=%s, decoder=%s, joiner=%s, tokens=%s",
              encoder_path.c_str(),
              decoder_path.c_str(),
              joiner_path.c_str(),
              tokens_path.c_str());
        return false;
    }

    std::lock_guard<std::mutex> lock(_mutex);

    SherpaOnnxOnlineRecognizerConfig online_cfg;
    std::memset(&online_cfg, 0, sizeof(online_cfg));
    online_cfg.feat_config.sample_rate = 16000;
    online_cfg.feat_config.feature_dim = 80;
    online_cfg.model_config.transducer.encoder = encoder_path.c_str();
    online_cfg.model_config.transducer.decoder = decoder_path.c_str();
    online_cfg.model_config.transducer.joiner = joiner_path.c_str();
    online_cfg.model_config.tokens = tokens_path.c_str();
    online_cfg.model_config.num_threads = 2;
    // Leave model_type empty: sherpa reads it from the encoder metadata, which
    // supports zipformer, zipformer2 and other transducer families.
    online_cfg.model_config.provider = "cpu";
    online_cfg.model_config.debug = IS_DEBUG;
    online_cfg.decoding_method = "modified_beam_search";
    online_cfg.max_active_paths = 4;
    online_cfg.enable_endpoint = 0;
    online_cfg.blank_penalty = 0.0f;

    LOG_D("TRYING TO CREATE ONLINE STREAM FOR RECOGNIZER");
    _online_recognizer = SherpaOnnxCreateOnlineRecognizer(&online_cfg);

    if (_online_recognizer == nullptr) {
        LOG_E("FAILED TO SETUP ZIP FORMER WITH GIVEN MODEL PATHS");
        return false;
    }
    _online_stream = SherpaOnnxCreateOnlineStream(_online_recognizer);
    if (_online_stream == nullptr) {
        LOG_E("FAILED TO CREATE A STREAM, CLEARING RECOGNIZER");
        SherpaOnnxDestroyOnlineRecognizer(_online_recognizer);
        _online_recognizer = nullptr;
        return false;
    }
    LOG_I("ZIP_FORMER SETUP COMPLETE");
    _segment_id = 1;
    _isReady = true;
    return true;
}

transcription_result zip_former::ProcessPCM(const float* pcm_data, int sample_count) {
    if (pcm_data == nullptr || sample_count <= 0) {
        LOG_D("NO SAMPLE DATA TO WORK WITH");
        return {};
    }

    std::lock_guard<std::mutex> lock(_mutex);

    if (!_isReady || _online_recognizer == nullptr || _online_stream == nullptr) {
        LOG_D("ONLINE RECOGNIZER IS NOT READY");
        return {};
    }

    SherpaOnnxOnlineStreamAcceptWaveform(_online_stream, 16000, pcm_data, sample_count);
    decode_until_drained(_online_recognizer, _online_stream);

    transcription_result result = read_hypothesis(_online_recognizer, _online_stream);
    if (result.is_empty() || result.text == _current_segment) return {};

    _current_segment = result.text;
    result.segment_id = _segment_id;

    LOG_D("[SEGMENT %" PRIu64 " HYPOTHESIS UPDATE='%s' | LENGTH=%zu DURATION:(%" PRId64
          " - %" PRId64 ")",
          _segment_id,
          _current_segment.c_str(),
          _current_segment.length(),
          result.start_time_millis,
          result.end_time_millis);

    return result;
}

transcription_result zip_former::Reset() {
    transcription_result final_result{};

    std::lock_guard<std::mutex> lock(_mutex);
    if (!_isReady || _online_recognizer == nullptr || _online_stream == nullptr)
        return final_result;

    // Note: InputFinished() is intentionally NOT called here. sherpa's
    // OnlineStream::Reset() does not reset the feature extractor, and sending
    // more audio after InputFinished() is an error, so the documented
    // endpoint/utterance-boundary flow is: drain, reset.
    decode_until_drained(_online_recognizer, _online_stream);

    transcription_result tail = read_hypothesis(_online_recognizer, _online_stream);
    if (!tail.is_empty() && tail.text != _current_segment) {
        tail.segment_id = _segment_id;
        final_result = std::move(tail);
    }

    _current_segment.clear();
    _segment_id++;
    SherpaOnnxOnlineStreamReset(_online_recognizer, _online_stream);
    LOG_D("SHERPA STREAM RESET");
    return final_result;
}
