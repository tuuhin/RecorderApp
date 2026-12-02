#include "punctuations_manager.h"

#include <android/log.h>

#include <utility>

#define LOG_TAG "PUNCTUATION_MANAGER"
#define LOGE(...) __android_log_print(ANDROID_LOG_ERROR, LOG_TAG, __VA_ARGS__)

punctuation_manager& punctuation_manager::instance() {
    static punctuation_manager mgr;
    return mgr;
}

int64_t punctuation_manager::create(const onnx_punctuation_provider::punctuation_config& config) {
    auto provider = std::make_shared<onnx_punctuation_provider>(config);
    if (!provider->is_valid()) {
        LOGE("Failed to create punctuation provider from model: %s", config.model_path.c_str());
        return kInvalidHandle;
    }

    std::lock_guard<std::mutex> lock(_lock);
    const int64_t handle = _next_handle++;
    _instances.emplace(handle, std::move(provider));
    return handle;
}

std::shared_ptr<onnx_punctuation_provider> punctuation_manager::find(int64_t handle) {
    std::lock_guard<std::mutex> lock(_lock);
    auto it = _instances.find(handle);
    return it == _instances.end() ? nullptr : it->second;
}

void punctuation_manager::destroy(int64_t handle) {
    std::shared_ptr<onnx_punctuation_provider> victim;
    {
        std::lock_guard<std::mutex> lock(_lock);
        auto it = _instances.find(handle);
        if (it == _instances.end()) return;
        victim = std::move(it->second);
        _instances.erase(it);
    }
}
