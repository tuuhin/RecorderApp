#pragma once

#include "recorder_config.h"

#include <cstddef>
#include <cstdint>
#include <cstdio>
#include <filesystem>
#include <span>

class wave_file_writer final {
   public:
    wave_file_writer() = default;
    ~wave_file_writer() noexcept;

    wave_file_writer(const wave_file_writer&) = delete;
    wave_file_writer& operator=(const wave_file_writer&) = delete;

    wave_file_writer(wave_file_writer&&) = delete;
    wave_file_writer& operator=(wave_file_writer&&) = delete;

    // Satisfies the audio_file_writer concept: opens (and truncates) the file
    // for writing and takes ownership of the descriptor.
    void open(const std::filesystem::path& outputPath, const recorder_config& config);

    // Use the already-open descriptor; the caller keeps ownership
    // of any descriptor it borrowed. Every failure path closes the descriptor.
    void open(int fd, const recorder_config& config);

    std::size_t write(std::span<const std::int16_t> samples);

    void finalize();
    void abort();

    [[nodiscard]] bool is_open() const noexcept { return _fd >= 0; };
    [[nodiscard]] std::uint64_t data_size() const noexcept { return _blockSize; };

   private:
    // Owns the descriptor from here on; every failure path closes it.
    void open_descriptor(int fd, const recorder_config& config);

    void write_header();
    void update_header();

    int _fd = -1;
    recorder_config _config{};
    std::uint64_t _blockSize = 0;
    bool _finalized = false;
};
