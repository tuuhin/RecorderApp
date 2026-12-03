#include "jni_utils.h"
#include "tar_achive_engine.h"

#include <jni.h>
#include <functional>

extern "C" JNIEXPORT jboolean JNICALL Java_com_eva_archiver_NativeTarArchiver_createTar(
    JNIEnv* env, jobject, jstring input_path, jstring output_path, jobject progress_listener) {
    return jni_utils::runArchiveOperation(
        env,
        input_path,
        output_path,
        progress_listener,
        [](const char* input, const char* output, const std::function<void(float)>& progress) {
            tar_archive_engine::createTar(input, output, progress);
        });
}

extern "C" JNIEXPORT jboolean JNICALL Java_com_eva_archiver_NativeTarArchiver_extractTar(
    JNIEnv* env, jobject, jstring input_path, jstring output_path, jobject progress_listener) {
    return jni_utils::runArchiveOperation(
        env,
        input_path,
        output_path,
        progress_listener,
        [](const char* input, const char* output, const std::function<void(float)>& progress) {
            tar_archive_engine::extractTar(input, output, progress);
        });
}
