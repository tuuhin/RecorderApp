# Host-only benchmark for the real graph pipeline (`dfn_benchmark`).
#
# It drives `speech_enhancer_manager` end to end through Google Benchmark, so it needs the ONNX
# Runtime backend and a desktop ONNX Runtime distribution. The root CMakeLists only enters this
# directory when DFN_BUILD_TESTS is on and the `onnxruntime` target exists; the guard below
# repeats that so the directory is never usable on its own from an Android build.
if (ANDROID OR NOT TARGET onnxruntime OR NOT TARGET dfn_enhancer_onnx)
    message(STATUS "dfn: dfn_benchmark disabled (host ONNX Runtime backend not configured)")
    return()
endif ()

if (NOT TARGET benchmark::benchmark)
    message(STATUS "dfn: dfn_benchmark disabled (Google Benchmark not available)")
    return()
endif ()

add_executable(dfn_benchmark
        src/args.cpp
        src/main.cpp
        src/pipeline.cpp
        src/wav.cpp
        # The manager is JNI-free; the benchmark links its translation unit directly, exactly
        # like dfn_jni_tests does, so the measured path is the production one.
        ../enhancer_jni/src/speech_enhancer_manager.cpp
)

configure_project_target(dfn_benchmark)
target_include_directories(dfn_benchmark PRIVATE
        ${CMAKE_CURRENT_SOURCE_DIR}/include
        ${CMAKE_CURRENT_SOURCE_DIR}/../enhancer_jni/include
)
target_link_libraries(dfn_benchmark PRIVATE
        dfn_enhancer_core
        dfn_enhancer_onnx
        dsp
        onnxruntime
        benchmark::benchmark
)
