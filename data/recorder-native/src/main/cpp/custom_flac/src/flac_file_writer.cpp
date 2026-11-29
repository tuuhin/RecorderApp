#ifndef FILE_OFFSET_BITS
#define FILE_OFFSET_BITS 64
#endif

#include <fcntl.h>
#include <unistd.h>
#include <cerrno>
#include <limits>
#include <stdexcept>
#include <string>

#include "flac_file_writer.h"

namespace {

// realtime microphone recording on mobile hardware.
constexpr std::uint32_t FLAC_COMPRESSION_LEVEL = 5;

}  // namespace

flac_file_writer::~flac_file_writer() noexcept {
    abort();
}

void flac_file_writer::open(const std::filesystem::path& outputPath,
                            const recorder_config& config) {
    if (is_open()) throw std::logic_error("FLAC writer is already open");
    if (outputPath.empty()) throw std::invalid_argument("Output path must not be empty");

    const int fd = ::open(outputPath.c_str(), O_WRONLY | O_CREAT | O_TRUNC, 0666);
    if (fd < 0)
        throw std::runtime_error("Failed to open FLAC output file '" + outputPath.string() + "'");

    // open_descriptor takes ownership and closes the descriptor on failure.
    open_descriptor(fd, config);
}

void flac_file_writer::open(int fd, const recorder_config& config) {
    if (is_open()) throw std::logic_error("FLAC writer is already open");
    if (fd < 0) throw std::invalid_argument("Output file descriptor must be valid");

    open_descriptor(fd, config);
}

void flac_file_writer::open_descriptor(int fd, const recorder_config& config) {
    // Owns the descriptor from here on; every failure path below closes it.
    _fd = fd;
    config_ = config;
    _frames_written = 0;
    _finalized = false;

    try {
        config.validate();

        if (config.bitsPerSample != 16)
            throw std::invalid_argument("FlacFileWriter currently supports only 16-bit PCM");

        _encoder = FLAC__stream_encoder_new();

        if (_encoder == nullptr) throw std::runtime_error("Failed to allocate FLAC encoder");

        if (!FLAC__stream_encoder_set_channels(_encoder, config_.channelCount))
            throw std::runtime_error("Failed to configure FLAC encoder channels");

        if (!FLAC__stream_encoder_set_bits_per_sample(_encoder, config_.bitsPerSample))
            throw std::runtime_error("Failed to configure FLAC encoder sample width");

        if (!FLAC__stream_encoder_set_sample_rate(_encoder, config_.sampleRate))
            throw std::runtime_error("Failed to configure FLAC encoder sample rate");

        if (!FLAC__stream_encoder_set_compression_level(_encoder, FLAC_COMPRESSION_LEVEL))
            throw std::runtime_error("Failed to configure FLAC encoder compression level");

        // The descriptor is seekable, so finish() can seek back and rewrite the
        // STREAMINFO block with the final stream statistics.
        const auto status = FLAC__stream_encoder_init_stream(
            _encoder, write_callback, seek_callback, tell_callback, nullptr, this);

        if (status != FLAC__STREAM_ENCODER_INIT_STATUS_OK) {
            throw std::runtime_error(std::string("Failed to initialize FLAC encoder: ") +
                                     FLAC__StreamEncoderInitStatusString[status]);
        }
    } catch (...) {
        if (_encoder != nullptr) {
            FLAC__stream_encoder_delete(_encoder);
            _encoder = nullptr;
        }
        ::close(_fd);
        _fd = -1;
        throw;
    }
}

std::size_t flac_file_writer::write(std::span<const std::int16_t> samples) {
    if (!is_open()) throw std::logic_error("FLAC encoder is not open");
    if (_finalized) throw std::logic_error("Cannot write to a finalized FLAC file");

    if (samples.empty()) return 0;

    if (samples.size() % config_.channelCount != 0)
        throw std::invalid_argument("Sample count must contain complete audio frames");

    const auto frames = samples.size() / config_.channelCount;

    if (frames > std::numeric_limits<FLAC__uint32>::max())
        throw std::length_error("Write exceeds the supported FLAC frame count");

    _sample_buffer.assign(samples.begin(), samples.end());

    if (!FLAC__stream_encoder_process_interleaved(
            _encoder, _sample_buffer.data(), static_cast<FLAC__uint32>(frames)))
        throw std::runtime_error(std::string("Failed to encode FLAC frames: ") +
                                 FLAC__stream_encoder_get_resolved_state_string(_encoder));

    _frames_written += frames;
    return samples.size();
}

void flac_file_writer::finalize() {
    if (_finalized) return;
    if (!is_open()) throw std::logic_error("FLAC encoder is not open");

    if (!FLAC__stream_encoder_finish(_encoder))
        throw std::runtime_error(std::string("Failed to finalize FLAC stream: ") +
                                 FLAC__stream_encoder_get_resolved_state_string(_encoder));

    FLAC__stream_encoder_delete(_encoder);
    _encoder = nullptr;
    ::close(_fd);
    _fd = -1;
    _finalized = true;
}

void flac_file_writer::abort() {
    if (_encoder != nullptr) {
        FLAC__stream_encoder_delete(_encoder);
        _encoder = nullptr;
    }
    if (_fd >= 0) {
        ::close(_fd);
        _fd = -1;
    }
    _finalized = true;
}

FLAC__StreamEncoderWriteStatus flac_file_writer::write_callback(const FLAC__StreamEncoder*,
                                                                const FLAC__byte data[],
                                                                std::size_t bytes, unsigned,
                                                                unsigned, void* client) {
    return static_cast<flac_file_writer*>(client)->write_data(data, bytes);
}

FLAC__StreamEncoderSeekStatus flac_file_writer::seek_callback(const FLAC__StreamEncoder*,
                                                              FLAC__uint64 absolute_byte_offset,
                                                              void* client) {
    return static_cast<flac_file_writer*>(client)->seek_data(absolute_byte_offset);
}

FLAC__StreamEncoderTellStatus flac_file_writer::tell_callback(const FLAC__StreamEncoder*,
                                                              FLAC__uint64* absolute_byte_offset,
                                                              void* client) {
    return static_cast<flac_file_writer*>(client)->tell_data(absolute_byte_offset);
}

FLAC__StreamEncoderWriteStatus flac_file_writer::write_data(const FLAC__byte* data,
                                                            std::size_t bytes) const {
    while (bytes > 0) {
        const ssize_t written = ::write(_fd, data, bytes);
        if (written < 0) {
            if (errno == EINTR) continue;
            return FLAC__STREAM_ENCODER_WRITE_STATUS_FATAL_ERROR;
        }
        data += written;
        bytes -= static_cast<std::size_t>(written);
    }
    return FLAC__STREAM_ENCODER_WRITE_STATUS_OK;
}

FLAC__StreamEncoderSeekStatus flac_file_writer::seek_data(FLAC__uint64 offset) const {
    if (::lseek(_fd, static_cast<off_t>(offset), SEEK_SET) == static_cast<off_t>(-1))
        return FLAC__STREAM_ENCODER_SEEK_STATUS_ERROR;
    return FLAC__STREAM_ENCODER_SEEK_STATUS_OK;
}

FLAC__StreamEncoderTellStatus flac_file_writer::tell_data(FLAC__uint64* offset) const {
    const off_t position = ::lseek(_fd, 0, SEEK_CUR);
    if (position == static_cast<off_t>(-1)) return FLAC__STREAM_ENCODER_TELL_STATUS_ERROR;

    *offset = static_cast<FLAC__uint64>(position);
    return FLAC__STREAM_ENCODER_TELL_STATUS_OK;
}
