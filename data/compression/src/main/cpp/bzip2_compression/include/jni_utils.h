#pragma once

#include <jni.h>

namespace jni_utils {

void throwCompressionException(JNIEnv* env, const std::string& message) {
    jclass exceptionClass =
        env->FindClass("com/eva/compression/exceptions/NativeCompressionException");
    if (exceptionClass == nullptr) return;
    env->ThrowNew(exceptionClass, message.c_str());
    env->DeleteLocalRef(exceptionClass);
}

class scoped_jni_string {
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

   private:
    JNIEnv* _env;
    jstring _jString;
    const char* _chars;
};

template <typename Op>
jboolean runCompressionOperation(JNIEnv* env, jstring input_path, jstring output_path,
                                 Op&& operation) {
    if (input_path == nullptr || output_path == nullptr) {
        throwCompressionException(env, "Input path and output path must not be null");
        return JNI_FALSE;
    }

    try {
        scoped_jni_string input(env, input_path);
        scoped_jni_string output(env, output_path);

        if (!input || !output) {
            throwCompressionException(env, "Failed to access native file paths");
            return JNI_FALSE;
        }

        operation(input.get(), output.get());
        return JNI_TRUE;
    } catch (const std::exception& error) {
        throwCompressionException(env, error.what());
        return JNI_FALSE;
    } catch (...) {
        throwCompressionException(env, "Unknown native compression error");
        return JNI_FALSE;
    }
}

}  // namespace jni_utils
