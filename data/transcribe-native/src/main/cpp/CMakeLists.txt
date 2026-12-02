cmake_minimum_required(VERSION 3.22.1)
project(transcription_native_modules LANGUAGES C CXX)

set(CMAKE_CXX_STANDARD 20)
set(CMAKE_CXX_STANDARD_REQUIRED ON)
set(CMAKE_CXX_EXTENSIONS OFF)

set(CMAKE_POSITION_INDEPENDENT_CODE ON)

# CMake 3.22 + NDK: thin LTO must also be the IPO *link* option. CMake's
# Clang module defaults it to -fuse-ld=gold, which the NDK dropped in r22.
# (check_ipo_supported cannot be used: its try_compile re-runs the Clang module
# and always links with gold.)
set(CMAKE_C_LINK_OPTIONS_IPO "-flto=thin")
set(CMAKE_CXX_LINK_OPTIONS_IPO "-flto=thin")

# Shared per-target setup, mirroring data/recorder-native's configure_native_target
function(transcribe_configure_target target_name)
    target_compile_features(${target_name} PRIVATE cxx_std_20)
    set_target_properties(${target_name} PROPERTIES CXX_EXTENSIONS OFF)

    # --gc-sections removes unused code; --exclude-libs hides linked-in libraries
    # so only the JNI entry points stay exported.
    target_link_options(${target_name} PRIVATE -Wl,--gc-sections -Wl,--exclude-libs,ALL)

    # High-performance and size-reduction compile options
    target_compile_options(${target_name} PRIVATE
            -O3
            -fvisibility=hidden
            -fvisibility-inlines-hidden
            -fomit-frame-pointer
            -funroll-loops
    )

    # ABI-specific architecture tuning
    if (${ANDROID_ABI} STREQUAL "arm64-v8a")
        target_compile_options(${target_name} PRIVATE -march=armv8-a+fp16+dotprod)
    elseif (${ANDROID_ABI} STREQUAL "armeabi-v7a")
        target_compile_options(${target_name} PRIVATE -mfpu=neon-vfpv4 -mfloat-abi=softfp)
    endif ()

    # Per-target ThinLTO; global CMAKE_INTERPROCEDURAL_OPTIMIZATION is left alone
    # so FetchContent'd projects keep their own build behavior.
    set_target_properties(${target_name} PROPERTIES
            INTERPROCEDURAL_OPTIMIZATION_RELEASE ON
            INTERPROCEDURAL_OPTIMIZATION_RELWITHDEBINFO ON
    )

    if (CMAKE_CXX_COMPILER_ID MATCHES "Clang|GNU")
        target_compile_options(${target_name} PRIVATE -Wall -Wextra -Wpedantic)
    endif ()
endfunction()

add_subdirectory(native_zip_former)
add_subdirectory(native_vad)
add_subdirectory(native_punctuations)
