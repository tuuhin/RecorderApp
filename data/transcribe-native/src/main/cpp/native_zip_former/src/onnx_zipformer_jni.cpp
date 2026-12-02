#include <android/log.h>
#include <jni.h>

#include <exception>
#include <string>

#include "zip_former_manager.h"

#define LOG_TAG "ZIP_FORMER_JNI"
#define LOGE(...) __android_log_print(ANDROID_LOG_ERROR, LOG_TAG, __VA_ARGS__)

namespace {

constexpr const char* kSegmentClassName = "com/eva/transcribe_native/models/JniZipFormerSegment";
constexpr const char* kSegmentConstructorSignature = "(JLjava/lang/String;JJ)V";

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

jobject build_segment(JNIEnv* env, const transcription_result& result) {
    if (result.is_empty()) return nullptr;

    jclass klass = env->FindClass(kSegmentClassName);
    if (klass == nullptr) return nullptr;

    jmethodID init = env->GetMethodID(klass, "<init>", kSegmentConstructorSignature);
    if (init == nullptr) {
        env->DeleteLocalRef(klass);
        return nullptr;
    }

    jstring text = env->NewStringUTF(result.text.c_str());
    if (text == nullptr) {
        env->DeleteLocalRef(klass);
        return nullptr;
    }

    jobject segment = env->NewObject(klass,
                                     init,
                                     static_cast<jlong>(result.segment_id),
                                     text,
                                     static_cast<jlong>(result.start_time_millis),
                                     static_cast<jlong>(result.end_time_millis));

    env->DeleteLocalRef(text);
    env->DeleteLocalRef(klass);
    return segment;
}

bool read_model_paths(JNIEnv* env, jstring encoder, jstring decoder, jstring joiner, jstring tokens,
                      std::string& out_encoder, std::string& out_decoder, std::string& out_joiner,
                      std::string& out_tokens) {
    const jstring paths[4] = {encoder, decoder, joiner, tokens};
    std::string* outputs[4] = {&out_encoder, &out_decoder, &out_joiner, &out_tokens};

    // Acquire and release one string at a time so no string stays pinned when a
    // later GetStringUTFChars fails (which leaves a pending OutOfMemoryError).
    for (int i = 0; i < 4; ++i) {
        if (paths[i] == nullptr) return false;

        const char* chars = env->GetStringUTFChars(paths[i], nullptr);
        if (chars == nullptr) return false;

        *outputs[i] = chars;
        env->ReleaseStringUTFChars(paths[i], chars);
    }
    return true;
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

}  // namespace

extern "C" JNIEXPORT jlong JNICALL Java_com_eva_transcribe_1native_NativeZipFormer_initializeNative(
    JNIEnv* env, jobject /*thiz*/, jstring encoder, jstring decoder, jstring joiner,
    jstring tokens) {
    std::string encoder_path, decoder_path, joiner_path, tokens_path;
    if (!read_model_paths(env,
                          encoder,
                          decoder,
                          joiner,
                          tokens,
                          encoder_path,
                          decoder_path,
                          joiner_path,
                          tokens_path)) {
        return zip_former_manager::kInvalidHandle;
    }

    try {
        return zip_former_manager::instance().create(
            encoder_path, decoder_path, joiner_path, tokens_path);
    } catch (const std::exception& e) {
        LOGE("Failed to initialize zip former: %s", e.what());
        throw_runtime_exception(env, e.what());
        return zip_former_manager::kInvalidHandle;
    }
}

extern "C" JNIEXPORT jobject JNICALL
Java_com_eva_transcribe_1native_NativeZipFormer_processNativeDirectBuffer(
    JNIEnv* env, jobject /*thiz*/, jlong handle, jobject direct_buffer, jint length) {
    if (handle == zip_former_manager::kInvalidHandle) return nullptr;

    auto instance = zip_former_manager::instance().find(handle);
    if (!instance) return nullptr;

    if (!validate_direct_buffer(env, direct_buffer, length)) {
        LOGE("Invalid direct buffer for %d samples", length);
        return nullptr;
    }
    auto* samples = static_cast<float*>(env->GetDirectBufferAddress(direct_buffer));
    if (samples == nullptr) return nullptr;

    try {
        transcription_result result = instance->ProcessPCM(samples, length);
        return build_segment(env, result);
    } catch (const std::exception& e) {
        LOGE("Failed to process PCM data: %s", e.what());
        throw_runtime_exception(env, e.what());
        return nullptr;
    }
}

extern "C" JNIEXPORT jobject JNICALL Java_com_eva_transcribe_1native_NativeZipFormer_resetNative(
    JNIEnv* env, jobject /*thiz*/, jlong handle) {
    if (handle == zip_former_manager::kInvalidHandle) return nullptr;

    auto instance = zip_former_manager::instance().find(handle);
    if (!instance) return nullptr;

    try {
        transcription_result result = instance->Reset();
        return build_segment(env, result);
    } catch (const std::exception& e) {
        LOGE("Failed to reset zip former: %s", e.what());
        throw_runtime_exception(env, e.what());
        return nullptr;
    }
}

extern "C" JNIEXPORT void JNICALL Java_com_eva_transcribe_1native_NativeZipFormer_destroyNative(
    JNIEnv* /*env*/, jobject /*thiz*/, jlong handle) {
    if (handle == zip_former_manager::kInvalidHandle) return;
    zip_former_manager::instance().destroy(handle);
}
