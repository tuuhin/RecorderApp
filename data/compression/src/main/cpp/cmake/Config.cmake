include_guard(GLOBAL)

# Sets up safety rules, modern C++20, and size optimizations for a native target
function(configure_native_target target_name)
    # Force C++20 standard
    target_compile_features(${target_name} PRIVATE cxx_std_20)
    set_target_properties(${target_name} PROPERTIES CXX_EXTENSIONS OFF)

    # -Wl,--gc-sections: Removes unused code to shrink file size
    # --exclude-libs,ALL: Hides internal library code so only JNI functions are exposed
    target_link_options(${target_name} PRIVATE -Wl,--gc-sections -Wl,--exclude-libs,ALL)

    # Thin link-time-optimization for this target only; the global
    # CMAKE_INTERPROCEDURAL_OPTIMIZATION variables are left alone so
    # FetchContent'd third-party projects keep their own build behavior
    set_target_properties(${target_name} PROPERTIES
            INTERPROCEDURAL_OPTIMIZATION_RELEASE ON
            INTERPROCEDURAL_OPTIMIZATION_RELWITHDEBINFO ON
    )

    # Turn on standard compiler warnings to catch bugs early
    if (CMAKE_CXX_COMPILER_ID MATCHES "Clang|GNU")
        target_compile_options(${target_name} PRIVATE -Wall -Wextra -Wpedantic)
    endif ()
endfunction()


include(FetchContent)

if (NOT TARGET lz4_static)
    # Only the lz4 compression library is needed: no command line tools,
    # everything built from source and linked statically through the
    # unified `lz4` interface target.
    #
    # lz4's CMakeLists (cmake_minimum_required 3.5) reads its option() calls
    # with the OLD CMP0077 behavior, so plain set() overrides are silently
    # cleared; they have to be forced into the cache to stick.
    set(LZ4_BUILD_CLI OFF CACHE BOOL "" FORCE)
    set(LZ4_POSITION_INDEPENDENT_LIB ON CACHE BOOL "" FORCE)

    set(BUILD_SHARED_LIBS OFF CACHE BOOL "" FORCE)
    set(BUILD_STATIC_LIBS ON CACHE BOOL "" FORCE)

    FetchContent_Declare(
            lz4
            GIT_REPOSITORY https://github.com/lz4/lz4.git
            GIT_TAG v1.12.0
            GIT_SHALLOW TRUE
            SOURCE_SUBDIR build/cmake
    )
    FetchContent_MakeAvailable(lz4)
    # we dont use this for any latency-critical path; -Os shrinks
    # liblz4_compression.so by ~6-11 % per ABI for a few percent of compression speed.
    # which is oke
    target_compile_options(lz4_static PRIVATE $<$<CONFIG:Release,RelWithDebInfo>:-Os>)
endif ()

if (NOT TARGET archive_static)
    # BZip2 compression runs through libarchive's raw-format + bzip2 filter
    # pipeline, so both libraries are built from source. They are forced to
    # build statically and are linked into libbzip2_compression.so, keeping
    # the module to a single packaged .so (same approach as lz4 above).
    set(BUILD_SHARED_LIBS OFF CACHE BOOL "" FORCE)
    set(ENABLE_SHARED_LIB OFF CACHE BOOL "" FORCE)
    set(ENABLE_STATIC_LIB ON CACHE BOOL "" FORCE)
    set(ENABLE_APP OFF CACHE BOOL "" FORCE)
    set(ENABLE_EXAMPLES OFF CACHE BOOL "" FORCE)
    set(ENABLE_DOCS OFF CACHE BOOL "" FORCE)

    set(ENABLE_TEST OFF CACHE BOOL "" FORCE)
    set(ENABLE_INSTALL OFF CACHE BOOL "" FORCE)
    set(ENABLE_WERROR OFF CACHE BOOL "" FORCE)
    set(ENABLE_TAR OFF CACHE BOOL "" FORCE)
    set(ENABLE_CPIO OFF CACHE BOOL "" FORCE)
    set(ENABLE_CAT OFF CACHE BOOL "" FORCE)
    set(ENABLE_UNZIP OFF CACHE BOOL "" FORCE)
    set(ENABLE_ZLIB ON CACHE BOOL "" FORCE)
    set(ENABLE_BZip2 ON CACHE BOOL "" FORCE)
    set(ENABLE_LZ4 OFF CACHE BOOL "" FORCE)
    set(ENABLE_LZMA OFF CACHE BOOL "" FORCE)
    set(ENABLE_LZO OFF CACHE BOOL "" FORCE)
    set(ENABLE_ZSTD OFF CACHE BOOL "" FORCE)
    set(ENABLE_OPENSSL OFF CACHE BOOL "" FORCE)
    set(ENABLE_LIBXML2 OFF CACHE BOOL "" FORCE)
    set(ENABLE_EXPAT OFF CACHE BOOL "" FORCE)
    set(ENABLE_ICONV OFF CACHE BOOL "" FORCE)
    set(ENABLE_ACL OFF CACHE BOOL "" FORCE)
    set(ENABLE_XATTR OFF CACHE BOOL "" FORCE)

    FetchContent_Declare(
            bzip2
            GIT_REPOSITORY https://github.com/libarchive/bzip2.git
            GIT_TAG bzip2-1.0.8
            GIT_SHALLOW TRUE
    )
    FetchContent_MakeAvailable(bzip2)

    set(BZIP2_INCLUDE_DIR ${bzip2_SOURCE_DIR})
    if (NOT TARGET bz2_static)
        add_library(bz2_static STATIC
                ${bzip2_SOURCE_DIR}/blocksort.c
                ${bzip2_SOURCE_DIR}/bzlib.c
                ${bzip2_SOURCE_DIR}/compress.c
                ${bzip2_SOURCE_DIR}/crctable.c
                ${bzip2_SOURCE_DIR}/decompress.c
                ${bzip2_SOURCE_DIR}/huffman.c
                ${bzip2_SOURCE_DIR}/randtable.c
        )
        target_include_directories(bz2_static PUBLIC ${bzip2_SOURCE_DIR})
        set_target_properties(bz2_static PROPERTIES POSITION_INDEPENDENT_CODE ON)
    endif ()
    set(BZIP2_LIBRARIES bz2_static)
    set(BZIP2_FOUND TRUE)

    FetchContent_Declare(
            libarchive
            GIT_REPOSITORY https://github.com/libarchive/libarchive.git
            GIT_TAG v3.8.12
            GIT_SHALLOW TRUE
    )
    FetchContent_MakeAvailable(libarchive)

    # bzip2 is not on any latency-critical path; -Os trims the packaged .so.
    target_compile_options(bz2_static PRIVATE $<$<CONFIG:Release,RelWithDebInfo>:-Os>)
    target_compile_options(archive_static PRIVATE $<$<CONFIG:Release,RelWithDebInfo>:-Os>)
endif ()
