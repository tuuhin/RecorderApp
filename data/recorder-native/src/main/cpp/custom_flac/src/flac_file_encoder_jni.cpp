#include <jni.h>

#include "flac_file_writer.h"
#include "jni_utils.h"

#include <unistd.h>
#include <cstdint>
#include <limits>
#include <memory>
#include <span>
#include <stdexcept>

extern "C" JNIEXPORT jlong JNICALL
Java_com_eva_recorder_1native_encoders_FlacFileEncoder_nativeOpen(JNIEnv* env, jobject, jint fd,
                                                                  jint sample_rate, jint channels) {
    std::unique_ptr<flac_file_writer> writer;

    try {
        if (fd < 0) throw std::invalid_argument("Output file descriptor must be valid");

        auto ifChannelValid = channels <= 0 || channels > std::numeric_limits<std::uint16_t>::max();
        if (sample_rate <= 0 || ifChannelValid)
            throw std::invalid_argument("Sample rate and channel count must be positive and valid");

        recorder_config config{};
        config.sampleRate = static_cast<std::uint32_t>(sample_rate);
        config.channelCount = static_cast<std::uint16_t>(channels);
        config.bitsPerSample = 16;
        config.validate();

        writer = std::make_unique<flac_file_writer>();

        const int owned_fd = ::dup(fd);
        if (owned_fd < 0) throw std::runtime_error("Failed to duplicate file descriptor");

        writer->open(owned_fd, config);

        return static_cast<jlong>(reinterpret_cast<std::uintptr_t>(writer.release()));
    } catch (...) {
        recorder_jni::translateCurrentException(env);
        return 0;
    }
}

extern "C" JNIEXPORT void JNICALL
Java_com_eva_recorder_1native_encoders_FlacFileEncoder_nativeWrite(JNIEnv* env, jobject,
                                                                   jlong handle, jobject samples,
                                                                   jint length) {
    try {
        if (samples == nullptr) throw std::invalid_argument("PCM byte buffer must not be null");
        if (length < 0) throw std::out_of_range("PCM sample length must not be negative");

        const auto* pcm = static_cast<const std::int16_t*>(env->GetDirectBufferAddress(samples));
        if (pcm == nullptr) throw std::invalid_argument("PCM byte buffer must be direct");

        const auto capacity = env->GetDirectBufferCapacity(samples);
        if (capacity < 0 || static_cast<jlong>(length) * 2 > capacity)
            throw std::out_of_range("PCM byte buffer is smaller than the sample length");

        auto* writer = recorder_jni::get_recorder<flac_file_writer>(handle);
        writer->write(std::span<const std::int16_t>(pcm, static_cast<std::size_t>(length)));
    } catch (...) {
        recorder_jni::translateCurrentException(env);
    }
}

extern "C" JNIEXPORT void JNICALL
Java_com_eva_recorder_1native_encoders_FlacFileEncoder_nativeFinish(JNIEnv* env, jobject,
                                                                    jlong handle) {
    try {
        recorder_jni::get_recorder<flac_file_writer>(handle)->finalize();
    } catch (...) {
        recorder_jni::translateCurrentException(env);
    }
}

extern "C" JNIEXPORT void JNICALL
Java_com_eva_recorder_1native_encoders_FlacFileEncoder_nativeAbort(JNIEnv* env, jobject,
                                                                   jlong handle) {
    try {
        recorder_jni::get_recorder<flac_file_writer>(handle)->abort();
    } catch (...) {
        recorder_jni::translateCurrentException(env);
    }
}

extern "C" JNIEXPORT void JNICALL
Java_com_eva_recorder_1native_encoders_FlacFileEncoder_nativeClose(JNIEnv* env, jobject,
                                                                   jlong handle) {
    if (handle == 0) return;
    try {
        std::unique_ptr<flac_file_writer> writer(
            recorder_jni::get_recorder<flac_file_writer>(handle));
    } catch (...) {
        recorder_jni::translateCurrentException(env);
    }
}
