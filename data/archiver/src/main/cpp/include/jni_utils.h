#pragma once

#include <jni.h>
#include <exception>
#include <functional>
#include <string>

namespace jni_utils {

class scoped_jni_string {
   private:
    JNIEnv* _env;
    jstring _jString;
    const char* _chars;

   public:
    scoped_jni_string(JNIEnv* env, jstring jstr) : _env(env), _jString(jstr), _chars(nullptr) {
        if (jstr == nullptr) return;
        _chars = _env->GetStringUTFChars(jstr, nullptr);
    }

    ~scoped_jni_string() {
        if (_chars == nullptr || _jString == nullptr) return;
        _env->ReleaseStringUTFChars(_jString, _chars);
    }

    scoped_jni_string(const scoped_jni_string&) = delete;

    scoped_jni_string& operator=(const scoped_jni_string&) = delete;

    [[nodiscard]] const char* get() const { return _chars; }
    operator bool() const { return _chars != nullptr; }
};

inline void throwArchiveException(JNIEnv* env, const std::string& message) {
    jclass exceptionClass = env->FindClass("com/eva/archiver/exceptions/NativeArchiveException");
    if (exceptionClass == nullptr) return;  // ClassNotFoundException is already pending.
    env->ThrowNew(exceptionClass, message.c_str());
    env->DeleteLocalRef(exceptionClass);
}

class progress_bridge {
   public:
    progress_bridge(JNIEnv* env, jobject listener) : _env(env) {
        if (listener == nullptr) return;

        _listener = env->NewGlobalRef(listener);
        if (_listener == nullptr) {
            if (env->ExceptionCheck()) env->ExceptionClear();
            return;
        }

        jclass klass = env->GetObjectClass(_listener);
        if (klass == nullptr || env->ExceptionCheck()) {
            if (klass != nullptr) env->DeleteLocalRef(klass);
            if (env->ExceptionCheck()) env->ExceptionClear();
            return;
        }

        _onProgress = env->GetMethodID(klass, "onProgress", "(F)V");
        env->DeleteLocalRef(klass);

        if (env->ExceptionCheck()) {
            env->ExceptionClear();
            _onProgress = nullptr;
        }
    }

    progress_bridge(const progress_bridge&) = delete;
    progress_bridge& operator=(const progress_bridge&) = delete;

    ~progress_bridge() {
        if (_listener != nullptr) _env->DeleteGlobalRef(_listener);
    }

    void report(float progress) const {
        if (_listener == nullptr || _onProgress == nullptr) return;

        _env->CallVoidMethod(_listener, _onProgress, progress);

        // A throwing Kotlin callback must not abort or stall the native work.
        if (_env->ExceptionCheck()) _env->ExceptionClear();
    }

   private:
    JNIEnv* _env;
    jobject _listener = nullptr;
    jmethodID _onProgress = nullptr;
};

template <typename Operation>
jboolean runArchiveOperation(JNIEnv* env, jstring input_path, jstring output_path,
                             jobject progress_listener, Operation&& operation) {
    if (input_path == nullptr || output_path == nullptr) {
        throwArchiveException(env, "Input path and output path must not be null");
        return JNI_FALSE;
    }

    try {
        scoped_jni_string input(env, input_path);
        scoped_jni_string output(env, output_path);

        if (!input || !output) {
            throwArchiveException(env, "Failed to access native file paths");
            return JNI_FALSE;
        }

        progress_bridge progress(env, progress_listener);
        std::function<void(float)> progressCallback = [&progress](float percentage) {
            progress.report(percentage);
        };

        operation(input.get(), output.get(), progressCallback);
        return JNI_TRUE;
    } catch (const std::exception& error) {
        throwArchiveException(env, error.what());
        return JNI_FALSE;
    } catch (...) {
        throwArchiveException(env, "Unknown native archive error");
        return JNI_FALSE;
    }
}

}  // namespace jni_utils
