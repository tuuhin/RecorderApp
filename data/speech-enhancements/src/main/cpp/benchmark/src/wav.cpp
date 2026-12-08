#include "dfn/benchmark/wav.h"

#include <algorithm>
#include <cstdint>
#include <cstring>
#include <format>
#include <fstream>
#include <string_view>
#include <vector>

namespace dfn::benchmark {
namespace {

constexpr std::uint16_t kFormatPcm = 1;
constexpr std::uint16_t kFormatFloat = 3;
constexpr std::uint16_t kFormatExtensible = 0xFFFE;
constexpr float kPcm16Scale = 32768.0f;

template <typename T>
[[nodiscard]] T read_le(const char* data) {
    T value{};
    std::memcpy(&value, data, sizeof(T));
    return value;
}

[[nodiscard]] bool has_id(const char* chunk, std::string_view id) {
    return std::string_view{chunk, 4} == id;
}

}  // namespace

bool load_wav(const std::filesystem::path& path, wav_audio& out, std::string& error) {
    std::ifstream file(path, std::ios::binary | std::ios::ate);
    if (!file.good()) {
        error = std::format("cannot open '{}'", path.string());
        return false;
    }

    const auto size = static_cast<std::size_t>(file.tellg());
    file.seekg(0, std::ios::beg);
    std::vector<char> bytes(size);
    if (size > 0 && !file.read(bytes.data(), static_cast<std::streamsize>(size))) {
        error = std::format("cannot read '{}'", path.string());
        return false;
    }

    if (bytes.size() < 12 || !has_id(bytes.data(), "RIFF") || !has_id(bytes.data() + 8, "WAVE")) {
        error = "not a RIFF/WAVE file";
        return false;
    }

    std::uint16_t format = 0;
    std::uint16_t channels = 0;
    std::uint16_t bits = 0;
    std::uint32_t sample_rate = 0;
    std::size_t data_offset = 0;
    std::size_t data_size = 0;
    bool have_fmt = false;
    bool have_data = false;

    std::size_t offset = 12;
    while (offset + 8 <= bytes.size()) {
        const char* chunk = bytes.data() + offset;
        const auto chunk_size = static_cast<std::size_t>(read_le<std::uint32_t>(chunk + 4));
        const std::size_t body = offset + 8;
        const std::size_t available = bytes.size() - body;

        if (has_id(chunk, "fmt ") && available >= 16) {
            format = read_le<std::uint16_t>(chunk + 8);
            channels = read_le<std::uint16_t>(chunk + 10);
            sample_rate = read_le<std::uint32_t>(chunk + 12);
            bits = read_le<std::uint16_t>(chunk + 22);
            // WAVE_FORMAT_EXTENSIBLE stores the real tag in the SubFormat GUID.
            if (format == kFormatExtensible && chunk_size >= 40 && available >= 40) {
                format = read_le<std::uint16_t>(chunk + 8 + 24);
            }
            have_fmt = true;
        } else if (has_id(chunk, "data")) {
            data_offset = body;
            data_size = std::min(chunk_size, available);
            have_data = true;
        }

        // Every iteration advances by at least the 8 header bytes, so a zero-sized chunk
        // cannot loop forever.
        offset = body + chunk_size + (chunk_size & 1u);
    }

    if (!have_fmt) {
        error = "missing fmt chunk";
        return false;
    }
    if (!have_data) {
        error = "missing data chunk";
        return false;
    }
    if (channels != 1) {
        error = std::format("expected mono, found {} channel(s)", channels);
        return false;
    }
    if (sample_rate == 0) {
        error = "invalid sample rate";
        return false;
    }

    const bool is_float = format == kFormatFloat;
    if (!is_float && format != kFormatPcm) {
        error = std::format("unsupported format tag {:#06x} (need PCM16 or float32)", format);
        return false;
    }
    if (is_float && bits != 32) {
        error = std::format("float WAV must be 32-bit, found {}", bits);
        return false;
    }
    if (!is_float && bits != 16) {
        error = std::format("PCM WAV must be 16-bit, found {}", bits);
        return false;
    }

    const std::size_t bytes_per_sample = static_cast<std::size_t>(bits) / 8;
    const std::size_t frames = bytes_per_sample == 0 ? 0 : data_size / bytes_per_sample;
    if (frames == 0) {
        error = "the data chunk is empty";
        return false;
    }

    out.sample_rate = static_cast<int>(sample_rate);
    out.bits_per_sample = static_cast<int>(bits);
    out.is_float = is_float;
    out.samples.resize(frames);
    for (std::size_t i = 0; i < frames; ++i) {
        const char* sample = bytes.data() + data_offset + i * bytes_per_sample;
        out.samples[i] = is_float ? read_le<float>(sample)
                                  : static_cast<float>(read_le<std::int16_t>(sample)) / kPcm16Scale;
    }
    error.clear();
    return true;
}

}  // namespace dfn::benchmark
