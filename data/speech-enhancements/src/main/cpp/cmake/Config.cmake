include_guard(GLOBAL)

include(FetchContent)

if (POLICY CMP0135)
    cmake_policy(SET CMP0135 NEW)
endif ()

function(configure_project_target target_name)
    target_compile_features(${target_name} PRIVATE cxx_std_20)
    set_target_properties(${target_name} PROPERTIES CXX_EXTENSIONS OFF)

    # Section garbage collection and identical code folding are only meaningful for the
    # Android/ELF toolchain; the host linker (ld64) rejects these flags. `--icf=safe` only
    # folds functions whose address is never taken, so it cannot change observable behavior.
    if (ANDROID)
        target_link_options(${target_name} PRIVATE
                -Wl,--gc-sections
                -Wl,--exclude-libs,ALL
                -Wl,--icf=safe
        )
    endif ()

    # Thin LTO for this target only; the global CMAKE_INTERPROCEDURAL_OPTIMIZATION
    # variables are left alone so FetchContent'd third-party projects (pffft,
    # onnxruntime) keep their own build behavior.
    set_target_properties(${target_name} PROPERTIES
            INTERPROCEDURAL_OPTIMIZATION_RELEASE ON
            INTERPROCEDURAL_OPTIMIZATION_RELWITHDEBINFO ON
    )

    if (CMAKE_CXX_COMPILER_ID MATCHES "Clang|GNU")
        target_compile_options(${target_name} PRIVATE -Wall -Wextra -Wpedantic)
    endif ()
endfunction()


set(PFFFT_BUILD_TESTS OFF CACHE BOOL "Disable PFFFT tests" FORCE)
set(PFFFT_BUILD_BENCHMARKS OFF CACHE BOOL "Disable PFFFT benchmarks" FORCE)
set(PFFFT_BUILD_EXAMPLES OFF CACHE BOOL "Disable PFFFT examples" FORCE)
set(PFFFT_USE_TYPE_FLOAT ON CACHE BOOL "Build PFFFT single precision" FORCE)
set(PFFFT_USE_TYPE_DOUBLE OFF CACHE BOOL "Disable PFFFT double precision" FORCE)
set(INSTALL_PFFFT OFF CACHE BOOL "Disable PFFFT installation rules" FORCE)
set(PFFFT_VERSION "1.3.1" CACHE STRING "PFFFT version to fetch")

if (NOT TARGET PFFFT::PFFFT)
    FetchContent_Declare(
            pffft
            GIT_REPOSITORY https://github.com/marton78/pffft.git
            GIT_TAG "v${PFFFT_VERSION}"
            GIT_SHALLOW TRUE
    )
    FetchContent_MakeAvailable(pffft)
endif ()

if (ANDROID AND NOT TARGET onnxruntime)
    set(ONNXRUNTIME_ANDROID_VERSION "1.28.2" CACHE STRING "ONNX Runtime Android version to fetch" FORCE)
    set(_onnxruntime_url "https://github.com/csukuangfj/onnxruntime-libs/releases/download/v${ONNXRUNTIME_ANDROID_VERSION}/onnxruntime-android-${ONNXRUNTIME_ANDROID_VERSION}.zip")
    set(_onnxruntime_sha256 "01518867f78241138b6aa25925802e843a4fa9085af8d303d49e35bbb52aff4d")

    FetchContent_Declare(
            onnxruntime_android
            URL "${_onnxruntime_url}"
            URL_HASH "SHA256=${_onnxruntime_sha256}"
    )
    FetchContent_MakeAvailable(onnxruntime_android)

    set(ONNXRUNTIME_INCLUDE_DIR "${onnxruntime_android_SOURCE_DIR}/headers")

    if (NOT ANDROID_ABI)
        message(FATAL_ERROR "ANDROID_ABI is not set. Configure this project through Android Gradle.")
    endif ()

    set(ONNXRUNTIME_LIBRARY "${onnxruntime_android_SOURCE_DIR}/jni/${ANDROID_ABI}/libonnxruntime.so")

    if (NOT EXISTS "${ONNXRUNTIME_INCLUDE_DIR}/onnxruntime_c_api.h")
        message(FATAL_ERROR "ONNX Runtime Android package did not contain headers/onnxruntime_c_api.h.")
    endif ()
    if (NOT EXISTS "${ONNXRUNTIME_LIBRARY}")
        message(FATAL_ERROR
                "ONNX Runtime Android package does not contain 'jni/${ANDROID_ABI}/libonnxruntime.so'. "
                "The native configuration requires an ABI supported by the package.")
    endif ()

    add_library(onnxruntime SHARED IMPORTED GLOBAL)
    set_target_properties(onnxruntime PROPERTIES
            IMPORTED_LOCATION "${ONNXRUNTIME_LIBRARY}"
            INTERFACE_INCLUDE_DIRECTORIES "${ONNXRUNTIME_INCLUDE_DIR}"
    )
endif ()

# Host: point DFN_ONNXRUNTIME_ROOT at an ONNX Runtime distribution (include/ + lib/).
if (NOT ANDROID AND NOT TARGET onnxruntime AND DFN_ONNXRUNTIME_ROOT)
    find_library(DFN_ONNXRUNTIME_LIBRARY
            NAMES onnxruntime
            PATHS "${DFN_ONNXRUNTIME_ROOT}/lib"
            NO_DEFAULT_PATH)
    if (NOT DFN_ONNXRUNTIME_LIBRARY)
        message(FATAL_ERROR "DFN_ONNXRUNTIME_ROOT is set but no libonnxruntime was found")
    endif ()
    add_library(onnxruntime SHARED IMPORTED GLOBAL)
    set_target_properties(onnxruntime PROPERTIES
            IMPORTED_LOCATION "${DFN_ONNXRUNTIME_LIBRARY}"
            INTERFACE_INCLUDE_DIRECTORIES "${DFN_ONNXRUNTIME_ROOT}/include")
endif ()


# Shared, module-independent test fixtures: reference loaders, stub runners and the
# generated numerical vectors. Test cases themselves live in each module's `test/`.
if (DFN_BUILD_TESTS)
    set(DFN_TEST_INCLUDE_DIR "${CMAKE_CURRENT_LIST_DIR}/../test" CACHE PATH "Shared test fixtures and helpers")
    set(DFN_TEST_MODEL_DIR "" CACHE PATH "Directory with the prepared streaming ONNX graphs")
    set(DFN_TEST_MANAGER_MODEL_DIR "" CACHE PATH "Directory with config.ini + enc.onnx + erb_dec.onnx + df_dec.onnx for the manager tests")
    set(DFN_TEST_ENHANCER_DATA "" CACHE PATH "Directory with the enhancer reference vectors and speech clips")
endif ()

if (DFN_BUILD_TESTS AND NOT TARGET GTest::gtest_main)
    set(INSTALL_GTEST OFF CACHE BOOL "Disable GoogleTest installation" FORCE)
    set(BUILD_GMOCK OFF CACHE BOOL "Disable GoogleMock" FORCE)
    FetchContent_Declare(
            googletest
            GIT_REPOSITORY https://github.com/google/googletest.git
            GIT_TAG v1.15.2
            GIT_SHALLOW TRUE
    )
    FetchContent_MakeAvailable(googletest)
endif ()

# Google Benchmark drives the host benchmark (`benchmark/`). Its own test suite would pull a
# second GoogleTest into the build, so it stays off.
if (DFN_BUILD_TESTS AND NOT ANDROID AND NOT TARGET benchmark::benchmark)
    set(BENCHMARK_ENABLE_TESTING OFF CACHE BOOL "Disable Google Benchmark tests" FORCE)
    set(BENCHMARK_ENABLE_GTEST_TESTS OFF CACHE BOOL "Disable Google Benchmark GTest tests" FORCE)
    set(BENCHMARK_ENABLE_INSTALL OFF CACHE BOOL "Disable Google Benchmark installation" FORCE)
    set(BENCHMARK_ENABLE_DOCTESTS OFF CACHE BOOL "Disable Google Benchmark doc tests" FORCE)
    FetchContent_Declare(
            googlebenchmark
            GIT_REPOSITORY https://github.com/google/benchmark.git
            GIT_TAG v1.10.0
            GIT_SHALLOW TRUE
    )
    FetchContent_MakeAvailable(googlebenchmark)
endif ()
