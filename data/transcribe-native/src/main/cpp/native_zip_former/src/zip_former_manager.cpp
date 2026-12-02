#include "zip_former_manager.h"

#include <android/log.h>

#include <utility>

#define LOG_TAG "ZIP_FORMER_MANAGER"
#define LOGE(...) __android_log_print(ANDROID_LOG_ERROR, LOG_TAG, __VA_ARGS__)

zip_former_manager& zip_former_manager::instance() {
    static zip_former_manager mgr;
    return mgr;
}

int64_t zip_former_manager::create(const std::string& encoder_path, const std::string& decoder_path,
                                   const std::string& joiner_path, const std::string& tokens_path) {
    auto instance = std::make_shared<zip_former>();
    if (!instance->Initialize(encoder_path, decoder_path, joiner_path, tokens_path)) {
        LOGE("Failed to initialize zip former");
        return kInvalidHandle;
    }

    std::lock_guard<std::mutex> lock(_lock);
    const int64_t handle = _next_handle++;
    _instances.emplace(handle, std::move(instance));
    return handle;
}

std::shared_ptr<zip_former> zip_former_manager::find(int64_t handle) {
    std::lock_guard<std::mutex> lock(_lock);
    auto it = _instances.find(handle);
    return it == _instances.end() ? nullptr : it->second;
}

void zip_former_manager::destroy(int64_t handle) {
    std::shared_ptr<zip_former> victim;
    {
        std::lock_guard<std::mutex> lock(_lock);
        auto it = _instances.find(handle);
        if (it == _instances.end()) return;
        victim = std::move(it->second);
        _instances.erase(it);
    }
}
