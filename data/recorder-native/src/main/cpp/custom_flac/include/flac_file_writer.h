#pragma once

#include "recorder_config.h"

#include <cstddef>
#include <cstdint>
#include <filesystem>
#include <span>
#include <vector>

#include "FLAC/stream_encoder.h"

class flac_file_writer final {
   public:
    flac_file_writer() = default;
    ~flac_file_writer() noexcept;

    flac_file_writer(const flac_file_writer&) = delete;
    flac_file_writer& operator=(const flac_file_writer&) = delete;

    flac_file_writer(flac_file_writer&&) = delete;
    flac_file_writer& operator=(flac_file_writer&&) = delete;

    // Satisfies the audio_file_writer concept: opens (and truncates) the file
    // for writing and takes ownership of the descriptor.
    void open(const std::filesystem::path& outputPath, const recorder_config& config);

    // Use the already-open descriptor; the caller keeps ownership
    // of any descriptor it borrowed. Every failure path closes the descriptor.
    void open(int fd, const recorder_config& config);

    std::size_t write(std::span<const std::int16_t> samples);

    void finalize();
    void abort();

    [[nodiscard]]
    std::uint64_t frames_written() const noexcept {
        return _frames_written;
    };

    [[nodiscard]] bool is_open() const noexcept { return _encoder != nullptr; };

   private:
    // Owns the descriptor from here on; every failure path closes it.
    void open_descriptor(int fd, const recorder_config& config);

    static FLAC__StreamEncoderWriteStatus write_callback(const FLAC__StreamEncoder*,
                                                         const FLAC__byte data[], std::size_t bytes,
                                                         unsigned, unsigned, void* client);

    static FLAC__StreamEncoderSeekStatus seek_callback(const FLAC__StreamEncoder*,
                                                       FLAC__uint64 absolute_byte_offset,
                                                       void* client);

    static FLAC__StreamEncoderTellStatus tell_callback(const FLAC__StreamEncoder*,
                                                       FLAC__uint64* absolute_byte_offset,
                                                       void* client);

    FLAC__StreamEncoderWriteStatus write_data(const FLAC__byte* data, std::size_t bytes) const;
    [[nodiscard]] FLAC__StreamEncoderSeekStatus seek_data(FLAC__uint64 offset) const;
    FLAC__StreamEncoderTellStatus tell_data(FLAC__uint64* offset) const;

    FLAC__StreamEncoder* _encoder = nullptr;
    int _fd = -1;
    recorder_config config_{};
    std::vector<FLAC__int32> _sample_buffer;
    std::uint64_t _frames_written = 0;
    bool _finalized = false;
};
