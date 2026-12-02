# Android JNI bridge. This is the only native target that knows about JNI.
if (ANDROID)
    add_library(speech_enhancement SHARED
            src/speech_enhancer_manager.cpp
            src/enhancer_jni_interop.cpp
    )

    target_include_directories(speech_enhancement PUBLIC ${CMAKE_CURRENT_SOURCE_DIR}/include)
    configure_project_target(speech_enhancement)
    target_link_libraries(speech_enhancement
            PRIVATE
            dfn_enhancer_core
            dfn_enhancer_onnx
            dsp
            onnxruntime
    )

    find_library(log-lib log)
    if (log-lib)
        target_link_libraries(speech_enhancement PRIVATE ${log-lib})
    endif ()
endif ()

# Host tests for the manager. `speech_enhancer_manager.cpp` is JNI-free; the tests link a
# fake ONNX backend that delegates to the shared `test::StubRunner`, so the exact
# production streaming path (both resamplers, blend, history trimming, drains) runs
# without Android, ONNX Runtime or model files.
if (DFN_BUILD_TESTS AND NOT ANDROID)
    add_executable(dfn_jni_tests
            src/speech_enhancer_manager.cpp
            test/support/fake_onnx_backend.cpp
            test/test_manager.cpp
    )

    configure_project_target(dfn_jni_tests)
    target_include_directories(dfn_jni_tests PRIVATE
            ${CMAKE_CURRENT_SOURCE_DIR}/include
            ${DFN_TEST_INCLUDE_DIR})
    target_link_libraries(dfn_jni_tests PRIVATE dfn_enhancer_core dsp GTest::gtest_main)

    gtest_discover_tests(dfn_jni_tests)

    # End-to-end regression with the real graphs: the resampled paths must match enhancing
    # at 48 kHz and resampling afterwards. Skips unless the host ONNX Runtime, the manager
    # model directory and a speech clip are provided (see the test file).
    if (TARGET onnxruntime AND TARGET dfn_enhancer_onnx)
        add_executable(dfn_jni_onnx_tests
                src/speech_enhancer_manager.cpp
                test/test_resampled_rates.cpp
        )

        configure_project_target(dfn_jni_onnx_tests)
        target_include_directories(dfn_jni_onnx_tests PRIVATE
                ${CMAKE_CURRENT_SOURCE_DIR}/include
                ${DFN_TEST_INCLUDE_DIR})
        target_compile_definitions(dfn_jni_onnx_tests PRIVATE
                DFN_TEST_MANAGER_MODEL_DIR="${DFN_TEST_MANAGER_MODEL_DIR}"
                DFN_TEST_ENHANCER_DATA="${DFN_TEST_ENHANCER_DATA}")
        target_link_libraries(dfn_jni_onnx_tests PRIVATE
                dfn_enhancer_onnx
                dfn_enhancer_core
                dsp
                GTest::gtest_main)

        gtest_discover_tests(dfn_jni_onnx_tests)
    endif ()
endif ()
