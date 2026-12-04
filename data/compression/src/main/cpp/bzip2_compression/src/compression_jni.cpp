#include "compression_engine.h"
#include "jni_utils.h"

#include <jni.h>
#include <exception>
#include <string>

extern "C" JNIEXPORT jboolean JNICALL Java_com_eva_compression_NativeBzip2Compressor_compressBzip2(
    JNIEnv* env, jobject, jstring input_path, jstring output_path) {
    return jni_utils::runCompressionOperation(
        env, input_path, output_path, [](const char* input, const char* output) {
            compression_engine::compressBzip2(input, output);
        });
}

extern "C" JNIEXPORT jboolean JNICALL
Java_com_eva_compression_NativeBzip2Compressor_decompressBzip2(JNIEnv* env, jobject,
                                                               jstring input_path,
                                                               jstring output_path) {
    return jni_utils::runCompressionOperation(
        env, input_path, output_path, [](const char* input, const char* output) {
            compression_engine::decompressBzip2(input, output);
        });
}
