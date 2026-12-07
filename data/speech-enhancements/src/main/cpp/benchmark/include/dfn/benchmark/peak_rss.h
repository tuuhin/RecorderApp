#ifndef DFN_BENCHMARK_PEAK_RSS_H_
#define DFN_BENCHMARK_PEAK_RSS_H_

// Process measurements Google Benchmark does not provide.

#include <sys/resource.h>

#include <string_view>

namespace dfn::benchmark {

// getrusage reports bytes on macOS and KiB on Linux; both are normalised to MB.
[[nodiscard]] inline double peak_rss_mb() {
    rusage usage{};
    if (::getrusage(RUSAGE_SELF, &usage) != 0) return 0.0;
#if defined(__APPLE__)
    return static_cast<double>(usage.ru_maxrss) / (1024.0 * 1024.0);
#else
    return static_cast<double>(usage.ru_maxrss) / 1024.0;
#endif
}

[[nodiscard]] constexpr std::string_view peak_rss_unit() noexcept {
#if defined(__APPLE__)
    return "bytes (macOS)";
#else
    return "KiB (Linux)";
#endif
}

}  // namespace dfn::benchmark

#endif  // DFN_BENCHMARK_PEAK_RSS_H_
