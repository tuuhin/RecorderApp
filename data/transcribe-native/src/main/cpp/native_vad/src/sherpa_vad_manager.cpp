#include "sherpa_vad_manager.h"

#include <android/log.h>

#include <utility>

#define LOG_TAG "VAD_SHERPA_MANAGER"
#define LOGE(...) __android_log_print(ANDROID_LOG_ERROR, LOG_TAG, __VA_ARGS__)

sherpa_vad_manager& sherpa_vad_manager::instance() {
    static sherpa_vad_manager mgr;
    return mgr;
}

int64_t sherpa_vad_manager::create(const sherpa_vad::Config& config) {
    auto vad = std::make_shared<sherpa_vad>(config);
    if (!vad->is_valid()) {
        LOGE("Failed to create VAD from model: %s", config.model_path.c_str());
        return kInvalidHandle;
    }

    std::lock_guard<std::mutex> lock(_lock);
    const int64_t handle = _next_handle++;
    _instances.emplace(handle, std::move(vad));
    return handle;
}

std::shared_ptr<sherpa_vad> sherpa_vad_manager::find(int64_t handle) {
    std::lock_guard<std::mutex> lock(_lock);
    auto it = _instances.find(handle);
    return it == _instances.end() ? nullptr : it->second;
}

void sherpa_vad_manager::destroy(int64_t handle) {
    std::shared_ptr<sherpa_vad> victim;
    {
        std::lock_guard<std::mutex> lock(_lock);
        auto it = _instances.find(handle);
        if (it == _instances.end()) return;
        victim = std::move(it->second);
        _instances.erase(it);
    }
}
