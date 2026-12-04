#pragma once

#include <functional>
#include <string>

class tar_archive_engine {
   public:
    static void createTar(const std::string& inputPath, const std::string& outputPath,
                          const std::function<void(float)>& progressCallback = nullptr);

    static void extractTar(const std::string& inputPath, const std::string& outputPath,
                           const std::function<void(float)>& progressCallback = nullptr);
};
