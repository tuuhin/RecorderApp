#include <android/log.h>
#include <jni.h>

#include <exception>
#include <string>
#include <vector>

#include "sherpa_vad_manager.h"

#define LOG_TAG "VAD_JNI"
#define LOGE(...) __android_log_print(ANDROID_LOG_ERROR, LOG_TAG, __VA_ARGS__)

namespace {

constexpr const char* kSegmentClassName = "com/eva/transcribe_native/vad/JniVadSegment";
constexpr const char* kSegmentConstructorSignature = "(DD[F)V";

void throw_runtime_exception(JNIEnv* env, const char* message) {
    jclass klass = env->FindClass("java/lang/RuntimeException");
    if (klass == nullptr) return;
    env->ThrowNew(klass, message);
    env->DeleteLocalRef(klass);
}

void throw_illegal_argument(JNIEnv* env, const char* message) {
    jclass klass = env->FindClass("java/lang/IllegalArgumentException");
    if (klass == nullptr) return;
    env->ThrowNew(klass, message);
    env->DeleteLocalRef(klass);
}

// Validates that the direct buffer can hold `sample_count` floats.
bool validate_direct_buffer(JNIEnv* env, jobject direct_buffer, jint sample_count) {
    if (direct_buffer == nullptr) {
        throw_illegal_argument(env, "PCM buffer must not be null");
        return false;
    }
    if (sample_count <= 0) {
        throw_illegal_argument(env, "Sample count must be positive");
        return false;
    }

    const jlong capacity = env->GetDirectBufferCapacity(direct_buffer);
    if (capacity < 0) {
        throw_illegal_argument(env, "PCM buffer must be a direct buffer");
        return false;
    }
    if (static_cast<jlong>(sample_count) * static_cast<jlong>(sizeof(float)) > capacity) {
        throw_illegal_argument(env, "PCM buffer is smaller than the sample count");
        return false;
    }
    return true;
}

jobject build_segment(JNIEnv* env, const std::vector<float>& samples, int64_t start, int64_t end) {
    jfloatArray array = env->NewFloatArray(static_cast<jsize>(samples.size()));
    if (array == nullptr) return nullptr;
    env->SetFloatArrayRegion(array, 0, static_cast<jsize>(samples.size()), samples.data());

    jclass klass = env->FindClass(kSegmentClassName);
    if (klass == nullptr) {
        env->DeleteLocalRef(array);
        return nullptr;
    }

    jmethodID init = env->GetMethodID(klass, "<init>", kSegmentConstructorSignature);
    if (init == nullptr) {
        env->DeleteLocalRef(array);
        env->DeleteLocalRef(klass);
        return nullptr;
    }

    jobject segment =
        env->NewObject(klass, init, static_cast<jdouble>(start), static_cast<jdouble>(end), array);

    env->DeleteLocalRef(array);
    env->DeleteLocalRef(klass);
    return segment;
}

}  // namespace

extern "C" JNIEXPORT jlong JNICALL Java_com_eva_transcribe_1native_NativeVAD_createNative(
    JNIEnv* env, jobject /*thiz*/, jstring model_path, jint sample_rate, jfloat threshold,
    jfloat min_silence_seconds, jfloat min_speech_seconds, jfloat max_speech_seconds,
    jint num_threads, jfloat buffer_seconds) {
    if (model_path == nullptr) return sherpa_vad_manager::kInvalidHandle;

    const char* path = env->GetStringUTFChars(model_path, nullptr);
    if (path == nullptr) return sherpa_vad_manager::kInvalidHandle;

    sherpa_vad::Config config;
    config.model_path = path;
    config.sample_rate = sample_rate;
    config.threshold = threshold;
    config.min_silence_seconds = min_silence_seconds;
    config.min_speech_seconds = min_speech_seconds;
    config.max_speech_seconds = max_speech_seconds;
    config.num_threads = num_threads;
    config.buffer_seconds = buffer_seconds;

    env->ReleaseStringUTFChars(model_path, path);

    try {
        return sherpa_vad_manager::instance().create(config);
    } catch (const std::exception& e) {
        LOGE("Failed to create VAD: %s", e.what());
        throw_runtime_exception(env, e.what());
        return sherpa_vad_manager::kInvalidHandle;
    }
}

extern "C" JNIEXPORT jboolean JNICALL Java_com_eva_transcribe_1native_NativeVAD_acceptPcmNative(
    JNIEnv* env, jobject /*thiz*/, jlong handle, jobject direct_buffer, jint sample_count) {
    if (handle == sherpa_vad_manager::kInvalidHandle) return JNI_FALSE;

    auto vad = sherpa_vad_manager::instance().find(handle);
    if (!vad) return JNI_FALSE;

    if (!validate_direct_buffer(env, direct_buffer, sample_count)) {
        LOGE("Invalid direct buffer for %d samples", sample_count);
        return JNI_FALSE;
    }

    auto* samples = static_cast<float*>(env->GetDirectBufferAddress(direct_buffer));
    if (samples == nullptr) return JNI_FALSE;

    try {
        const bool is_speech = vad->accept(samples, static_cast<size_t>(sample_count));
        return is_speech ? JNI_TRUE : JNI_FALSE;
    } catch (const std::exception& e) {
        LOGE("Failed to accept PCM data: %s", e.what());
        throw_runtime_exception(env, e.what());
        return JNI_FALSE;
    }
}

extern "C" JNIEXPORT jobject JNICALL
Java_com_eva_transcribe_1native_NativeVAD_popSpeechSegmentNative(JNIEnv* env, jobject /*thiz*/,
                                                                 jlong handle) {
    if (handle == sherpa_vad_manager::kInvalidHandle) return nullptr;

    auto vad = sherpa_vad_manager::instance().find(handle);
    if (!vad) return nullptr;

    try {
        std::vector<float> samples;
        int64_t start = 0;
        int64_t end = 0;
        if (!vad->pop_segment(samples, start, end)) return nullptr;
        return build_segment(env, samples, start, end);
    } catch (const std::exception& e) {
        LOGE("Failed to pop speech segment: %s", e.what());
        throw_runtime_exception(env, e.what());
        return nullptr;
    }
}

extern "C" JNIEXPORT void JNICALL Java_com_eva_transcribe_1native_NativeVAD_flushNative(
    JNIEnv* /*env*/, jobject /*thiz*/, jlong handle) {
    if (handle == sherpa_vad_manager::kInvalidHandle) return;
    auto vad = sherpa_vad_manager::instance().find(handle);
    if (vad) vad->flush();
}

extern "C" JNIEXPORT void JNICALL Java_com_eva_transcribe_1native_NativeVAD_resetNative(
    JNIEnv* /*env*/, jobject /*thiz*/, jlong handle) {
    if (handle == sherpa_vad_manager::kInvalidHandle) return;
    auto vad = sherpa_vad_manager::instance().find(handle);
    if (vad) vad->reset();
}

extern "C" JNIEXPORT void JNICALL Java_com_eva_transcribe_1native_NativeVAD_destroyNative(
    JNIEnv* /*env*/, jobject /*thiz*/, jlong handle) {
    if (handle == sherpa_vad_manager::kInvalidHandle) return;
    sherpa_vad_manager::instance().destroy(handle);
}
