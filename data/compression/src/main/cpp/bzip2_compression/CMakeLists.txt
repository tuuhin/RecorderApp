add_library(bzip2_compression SHARED
        src/compression_jni.cpp
        src/compression_engine.cpp
)

configure_native_target(bzip2_compression)

target_include_directories(
        bzip2_compression
        PUBLIC ${CMAKE_CURRENT_SOURCE_DIR}/include
        PRIVATE ${libarchive_SOURCE_DIR}/libarchive ${BZIP2_INCLUDE_DIR}
)

target_link_libraries(bzip2_compression PRIVATE archive_static bz2_static)
