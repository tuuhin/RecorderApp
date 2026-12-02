#include <android/log.h>
#include <jni.h>

#include <exception>
#include <optional>
#include <string>
#include <utility>

#include "punctuations_manager.h"

#define LOG_TAG "PUNCTUATION_JNI"
#define LOGE(...) __android_log_print(ANDROID_LOG_ERROR, LOG_TAG, __VA_ARGS__)

namespace {

constexpr const char* kResultClassName =
    "com/eva/transcribe_native/punctuation/JniTextPunctuationResult";
constexpr const char* kResultConstructorSignature = "(Ljava/lang/String;Z)V";

void throw_exception(JNIEnv* env, const char* class_name, const char* message) {
    jclass klass = env->FindClass(class_name);
    if (klass == nullptr) return;
    env->ThrowNew(klass, message);
    env->DeleteLocalRef(klass);
}

void throw_runtime_exception(JNIEnv* env, const char* message) {
    throw_exception(env, "java/lang/RuntimeException", message);
}

jobject build_result(JNIEnv* env, const punctuation_based_result& result) {
    jclass klass = env->FindClass(kResultClassName);
    if (klass == nullptr) return nullptr;

    jmethodID init = env->GetMethodID(klass, "<init>", kResultConstructorSignature);
    if (init == nullptr) {
        env->DeleteLocalRef(klass);
        return nullptr;
    }

    jstring text = env->NewStringUTF(result.result.c_str());
    if (text == nullptr) {
        env->DeleteLocalRef(klass);
        return nullptr;
    }

    jobject instance =
        env->NewObject(klass, init, text, result.is_online_mode ? JNI_TRUE : JNI_FALSE);

    env->DeleteLocalRef(text);
    env->DeleteLocalRef(klass);
    return instance;
}

}  // namespace

extern "C" JNIEXPORT jlong JNICALL
Java_com_eva_transcribe_1native_NativePunctuationWriter_initializeNative(
    JNIEnv* env, jobject /*thiz*/, jstring model_path, jboolean is_online, jstring vocab_path) {
    if (model_path == nullptr) return punctuation_manager::kInvalidHandle;

    const char* path = env->GetStringUTFChars(model_path, nullptr);
    if (path == nullptr) return punctuation_manager::kInvalidHandle;

    onnx_punctuation_provider::punctuation_config config;
    config.model_path = path;
    config.is_online = is_online == JNI_TRUE;

    env->ReleaseStringUTFChars(model_path, path);

    if (vocab_path != nullptr) {
        const char* vocab = env->GetStringUTFChars(vocab_path, nullptr);
        if (vocab != nullptr) {
            config.vocab_path = std::string(vocab);
            env->ReleaseStringUTFChars(vocab_path, vocab);
        }
    }

    try {
        return punctuation_manager::instance().create(config);
    } catch (const std::invalid_argument& e) {
        LOGE("Invalid punctuation configuration: %s", e.what());
        throw_exception(env, "java/lang/IllegalArgumentException", e.what());
        return punctuation_manager::kInvalidHandle;
    } catch (const std::exception& e) {
        LOGE("Failed to initialize punctuation provider: %s", e.what());
        throw_runtime_exception(env, e.what());
        return punctuation_manager::kInvalidHandle;
    }
}

extern "C" JNIEXPORT jobject JNICALL
Java_com_eva_transcribe_1native_NativePunctuationWriter_processTextNative(JNIEnv* env,
                                                                          jobject /*thiz*/,
                                                                          jlong handle,
                                                                          jstring input) {
    if (handle == punctuation_manager::kInvalidHandle || input == nullptr) return nullptr;

    auto provider = punctuation_manager::instance().find(handle);
    if (!provider) return nullptr;

    const char* chars = env->GetStringUTFChars(input, nullptr);
    if (chars == nullptr) return nullptr;

    std::string text(chars);
    env->ReleaseStringUTFChars(input, chars);

    try {
        punctuation_based_result result = provider->process_text(text);
        return build_result(env, result);
    } catch (const std::exception& e) {
        LOGE("Failed to punctuate text: %s", e.what());
        throw_runtime_exception(env, e.what());
        return nullptr;
    }
}

extern "C" JNIEXPORT void JNICALL
Java_com_eva_transcribe_1native_NativePunctuationWriter_destroyNative(JNIEnv* /*env*/,
                                                                      jobject /*thiz*/,
                                                                      jlong handle) {
    if (handle == punctuation_manager::kInvalidHandle) return;
    punctuation_manager::instance().destroy(handle);
}
