cmake_minimum_required(VERSION 3.22.1)

project(enhancer_core LANGUAGES C CXX)

set(CMAKE_CXX_STANDARD 20)
set(CMAKE_CXX_STANDARD_REQUIRED ON)
set(CMAKE_CXX_EXTENSIONS OFF)
set(CMAKE_POSITION_INDEPENDENT_CODE ON)
set(BUILD_SHARED_LIBS OFF)

set(CMAKE_C_VISIBILITY_PRESET hidden)
set(CMAKE_CXX_VISIBILITY_PRESET hidden)
set(CMAKE_VISIBILITY_INLINES_HIDDEN ON)

# Thin link-time optimization, enabled per-target in configure_project_target.
# The explicit link option avoids CMake 3.22's IPO default injecting -fuse-ld=gold,
# which the NDK dropped in r22.
set(CMAKE_C_LINK_OPTIONS_IPO "-flto=thin")
set(CMAKE_CXX_LINK_OPTIONS_IPO "-flto=thin")

include(cmake/Config.cmake)

# Tests are built from this same project: every module owns a `test/` directory and
# registers its own suites there. The Android build leaves DFN_BUILD_TESTS off.
if (DFN_BUILD_TESTS)
    enable_testing()
    include(GoogleTest)
endif ()

add_subdirectory(dsp)
add_subdirectory(enhancer_core)

# The JNI bridge only exists inside the Android package: it needs the NDK and the
# ONNX Runtime Android AAR. The manager itself is JNI-free, so host builds still
# include the directory to run its resampling/blend tests with a stub backend.
if (ANDROID OR DFN_BUILD_TESTS)
    add_subdirectory(enhancer_jni)
endif ()

# Host-only benchmark. Gated like `dfn_onnx_tests`: it needs a host ONNX Runtime backend, and
# the extra NOT ANDROID keeps it out of the Android/NDK build unconditionally.
if (DFN_BUILD_TESTS AND NOT ANDROID AND TARGET onnxruntime)
    add_subdirectory(benchmark)
endif ()

