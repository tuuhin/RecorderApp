#ifndef DFN_BENCHMARK_ARGS_H_
#define DFN_BENCHMARK_ARGS_H_

// Parses the dfn flags and leaves everything else for Google Benchmark.

#include <iosfwd>
#include <string>
#include <vector>

namespace dfn::benchmark {

struct arguments {
    std::string model_dir;
    std::string wav;
    std::string json;
    int passes = 3;
    int frames = 1;
    bool profile = false;
    bool help = false;
};

// Removes the flags listed in `print_usage` from `argv`; throws std::invalid_argument on a
// malformed value or a missing required flag.
[[nodiscard]] arguments parse_arguments(std::vector<std::string>& argv);

// Rewrites `--json` into Google Benchmark's `--benchmark_out`.
void apply_json_flag(const arguments& parsed, std::vector<std::string>& argv);

void print_usage(std::ostream& out);

}  // namespace dfn::benchmark

#endif  // DFN_BENCHMARK_ARGS_H_
