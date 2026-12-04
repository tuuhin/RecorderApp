#pragma once

#include <string>

class compression_engine {
   public:
    static void compressBzip2(const std::string& inputPath, const std::string& outputPath);
    static void decompressBzip2(const std::string& inputPath, const std::string& outputPath);
};
