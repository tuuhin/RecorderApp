#pragma once

#include <cstdint>
#include <memory>
#include <mutex>
#include <string>
#include <unordered_map>

#include "sherpa_vad.h"

class sherpa_vad_manager {
   public:
    static sherpa_vad_manager& instance();

    [[nodiscard]] int64_t create(const sherpa_vad::Config& config);

    [[nodiscard]] std::shared_ptr<sherpa_vad> find(int64_t handle);

    void destroy(int64_t handle);

    static constexpr int64_t kInvalidHandle = -1;

    sherpa_vad_manager(const sherpa_vad_manager&) = delete;
    sherpa_vad_manager& operator=(const sherpa_vad_manager&) = delete;

   private:
    sherpa_vad_manager() = default;
    ~sherpa_vad_manager() = default;

    std::mutex _lock;
    int64_t _next_handle = 1;
    std::unordered_map<int64_t, std::shared_ptr<sherpa_vad>> _instances;
};
