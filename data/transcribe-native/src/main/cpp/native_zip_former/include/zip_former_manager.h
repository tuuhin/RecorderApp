#pragma once

#include <cstdint>
#include <memory>
#include <mutex>
#include <string>
#include <unordered_map>

#include "onnx_zipformer.h"

class zip_former_manager {
   public:
    static zip_former_manager& instance();

    // Creates and registers a new instance. Initialization happens outside the
    // registry lock because loading the ONNX models can take a while.
    [[nodiscard]] int64_t create(const std::string& encoder_path, const std::string& decoder_path,
                                 const std::string& joiner_path, const std::string& tokens_path);

    [[nodiscard]] std::shared_ptr<zip_former> find(int64_t handle);

    void destroy(int64_t handle);

    static constexpr int64_t kInvalidHandle = -1;

    zip_former_manager(const zip_former_manager&) = delete;
    zip_former_manager& operator=(const zip_former_manager&) = delete;

   private:
    zip_former_manager() = default;
    ~zip_former_manager() = default;

    std::mutex _lock;
    int64_t _next_handle = 1;
    std::unordered_map<int64_t, std::shared_ptr<zip_former>> _instances;
};
