#ifndef FILE_OFFSET_BITS
#define FILE_OFFSET_BITS 64
#endif

#include <fcntl.h>
#include <unistd.h>
#include <array>
#include <cerrno>
#include <cstdint>
#include <limits>
#include <stdexcept>
#include <string>

#include "recorder_config.h"
#include "wav_file_writer.h"

namespace {

constexpr std::uint32_t RIFF_HEADER_SIZE = 36;
constexpr std::uint32_t WAV_HEADER_SIZE = 44;

// RIFF stores its chunk size in a 32-bit unsigned field.
constexpr std::uint64_t MAX_RIFF_DATA_SIZE =
    std::numeric_limits<std::uint32_t>::max() - RIFF_HEADER_SIZE;

void write_all(int fd, const std::uint8_t* data, std::size_t bytes) {
    while (bytes > 0) {
        const ssize_t written = ::write(fd, data, bytes);
        if (written < 0) {
            if (errno == EINTR) continue;
            throw std::runtime_error("Failed to write PCM data to the WAV file");
        }
        data += written;
        bytes -= static_cast<std::size_t>(written);
    }
}

void put_u16_le(std::uint8_t* dst, std::uint16_t value) {
    dst[0] = static_cast<std::uint8_t>(value & 0xFF);
    dst[1] = static_cast<std::uint8_t>((value >> 8) & 0xFF);
}

void put_u32_le(std::uint8_t* dst, std::uint32_t value) {
    dst[0] = static_cast<std::uint8_t>(value & 0xFF);
    dst[1] = static_cast<std::uint8_t>((value >> 8) & 0xFF);
    dst[2] = static_cast<std::uint8_t>((value >> 16) & 0xFF);
    dst[3] = static_cast<std::uint8_t>((value >> 24) & 0xFF);
}

}  // namespace

wave_file_writer::~wave_file_writer() noexcept {
    abort();
}

void wave_file_writer::open(const std::filesystem::path& outputPath,
                            const recorder_config& config) {
    if (is_open()) throw std::logic_error("WAV writer is already open");
    if (outputPath.empty()) throw std::invalid_argument("Output path must not be empty");

    const int fd = ::open(outputPath.c_str(), O_WRONLY | O_CREAT | O_TRUNC, 0666);
    if (fd < 0) throw std::runtime_error("Failed to open WAV output file: " + outputPath.string());

    // open_descriptor takes ownership and closes the descriptor on failure.
    open_descriptor(fd, config);
}

void wave_file_writer::open(int fd, const recorder_config& config) {
    if (is_open()) throw std::logic_error("WAV writer is already open");
    if (fd < 0) throw std::invalid_argument("Output file descriptor must be valid");

    open_descriptor(fd, config);
}

void wave_file_writer::open_descriptor(int fd, const recorder_config& config) {
    // Owns the descriptor from here on; every failure path closes it.
    _fd = fd;
    _config = config;
    _blockSize = 0;
    _finalized = false;

    try {
        config.validate();

        if (config.bitsPerSample != 16)
            throw std::invalid_argument("WavFileWriter currently supports only 16-bit PCM");

        write_header();
    } catch (...) {
        ::close(_fd);
        _fd = -1;
        throw;
    }
}

std::size_t wave_file_writer::write(std::span<const std::int16_t> samples) {
    if (!is_open()) throw std::logic_error("WAV output file is not open");
    if (_finalized) throw std::logic_error("Cannot write to a finalized WAV file");

    if (samples.empty()) return 0;

    // Do not allow an incomplete interleaved audio frame.
    if (samples.size() % _config.channelCount != 0)
        throw std::invalid_argument("Sample count must contain complete audio frames");

    const auto bytesToWrite = static_cast<std::uint64_t>(samples.size()) * sizeof(std::int16_t);

    if (bytesToWrite > MAX_RIFF_DATA_SIZE - _blockSize)
        throw std::length_error("WAV file exceeds the standard RIFF size limit");

    write_all(_fd,
              reinterpret_cast<const std::uint8_t*>(samples.data()),
              static_cast<std::size_t>(bytesToWrite));

    _blockSize += bytesToWrite;
    return samples.size();
}

void wave_file_writer::finalize() {
    if (_finalized) return;
    if (!is_open()) throw std::logic_error("WAV output file is not open");

    update_header();

    if (::close(_fd) != 0) {
        _fd = -1;
        throw std::runtime_error("Failed to close the WAV output file");
    }
    _fd = -1;
    _finalized = true;
}

void wave_file_writer::abort() {
    if (_fd >= 0) {
        ::close(_fd);
        _fd = -1;
    }
    _finalized = true;
}

void wave_file_writer::write_header() {
    std::array<std::uint8_t, WAV_HEADER_SIZE> header{};

    header[0] = 'R';
    header[1] = 'I';
    header[2] = 'F';
    header[3] = 'F';
    put_u32_le(&header[4], RIFF_HEADER_SIZE);
    header[8] = 'W';
    header[9] = 'A';
    header[10] = 'V';
    header[11] = 'E';

    header[12] = 'f';
    header[13] = 'm';
    header[14] = 't';
    header[15] = ' ';
    put_u32_le(&header[16], 16);  // PCM format chunk size.
    put_u16_le(&header[20], 1);   // Audio format 1 = integer PCM.
    put_u16_le(&header[22], _config.channelCount);
    put_u32_le(&header[24], _config.sampleRate);
    put_u32_le(&header[28], _config.byteRate());
    put_u16_le(&header[32], _config.block_align());
    put_u16_le(&header[34], _config.bitsPerSample);

    header[36] = 'd';
    header[37] = 'a';
    header[38] = 't';
    header[39] = 'a';
    put_u32_le(&header[40], 0);

    write_all(_fd, header.data(), WAV_HEADER_SIZE);
}

void wave_file_writer::update_header() {
    if (_blockSize > MAX_RIFF_DATA_SIZE)
        throw std::length_error("WAV data exceeds the RIFF size limit");

    const auto updateField = [this](std::uint32_t value, off_t offset) {
        std::array<std::uint8_t, 4> field{};
        put_u32_le(field.data(), value);

        const ssize_t written = ::pwrite(_fd, field.data(), field.size(), offset);
        if (written < 0 || static_cast<std::size_t>(written) != field.size())
            throw std::runtime_error("Failed to finalize the WAV header");
    };

    updateField(RIFF_HEADER_SIZE + static_cast<std::uint32_t>(_blockSize), 4);
    updateField(static_cast<std::uint32_t>(_blockSize), 40);
}
