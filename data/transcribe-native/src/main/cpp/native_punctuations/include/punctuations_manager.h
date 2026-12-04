#pragma once

#include <cstdint>
#include <memory>
#include <mutex>
#include <unordered_map>

#include "onnx_punctuations.h"

class punctuation_manager {
   public:
    static punctuation_manager& instance();

    [[nodiscard]] int64_t create(const onnx_punctuation_provider::punctuation_config& config);

    [[nodiscard]] std::shared_ptr<onnx_punctuation_provider> find(int64_t handle);

    void destroy(int64_t handle);

    static constexpr int64_t kInvalidHandle = -1;

    punctuation_manager(const punctuation_manager&) = delete;
    punctuation_manager& operator=(const punctuation_manager&) = delete;

   private:
    punctuation_manager() = default;
    ~punctuation_manager() = default;

    std::mutex _lock;
    int64_t _next_handle = 1;
    std::unordered_map<int64_t, std::shared_ptr<onnx_punctuation_provider>> _instances;
};
