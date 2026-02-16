cmake_minimum_required(VERSION 3.14)

project(whisper.cpp)

set(CMAKE_CXX_STANDARD 17)

# Paths relative to this CMakeLists.txt location
get_filename_component(JNI_DIR ${CMAKE_CURRENT_SOURCE_DIR} DIRECTORY)
get_filename_component(MAIN_DIR ${JNI_DIR} DIRECTORY)
set(CPP_DIR ${MAIN_DIR}/cpp)

set(WHISPER_CPP_DIR ${CPP_DIR}/whisper)
set(GGML_DIR ${CPP_DIR}/ggml)

message(STATUS "JNI_DIR: ${JNI_DIR}")
message(STATUS "CPP_DIR: ${CPP_DIR}")
message(STATUS "WHISPER_CPP_DIR: ${WHISPER_CPP_DIR}")
message(STATUS "GGML_DIR: ${GGML_DIR}")

# Define version macros that ggml and whisper expect
set(GGML_VERSION "0.9.6")
set(GGML_COMMIT "android-build")
set(WHISPER_VERSION "1.0.0")

# ggml core source files (CPU backend only for Android)
set(GGML_SOURCES
    ${GGML_DIR}/src/ggml.c
    ${GGML_DIR}/src/ggml-alloc.c
    ${GGML_DIR}/src/ggml-backend.cpp
    ${GGML_DIR}/src/ggml-backend-reg.cpp
    ${GGML_DIR}/src/ggml-backend-dl.cpp
    ${GGML_DIR}/src/ggml-opt.cpp
    ${GGML_DIR}/src/ggml-quants.c
    ${GGML_DIR}/src/ggml-threading.cpp
    ${GGML_DIR}/src/gguf.cpp
)

# ggml-cpu sources
file(GLOB GGML_CPU_SOURCES ${GGML_DIR}/src/ggml-cpu/*.c ${GGML_DIR}/src/ggml-cpu/*.cpp)

# Architecture-specific ARM sources
file(GLOB GGML_ARM_SOURCES ${GGML_DIR}/src/ggml-cpu/arch/arm/*.c ${GGML_DIR}/src/ggml-cpu/arch/arm/*.cpp)

set(WHISPER_SOURCES
    ${WHISPER_CPP_DIR}/src/whisper.cpp
)

set(JNI_SOURCES
    ${CMAKE_CURRENT_SOURCE_DIR}/jni.c
)

find_library(LOG_LIB log)

function(build_library target_name)
    add_library(
        ${target_name}
        SHARED
        ${GGML_SOURCES}
        ${GGML_CPU_SOURCES}
        ${GGML_ARM_SOURCES}
        ${WHISPER_SOURCES}
        ${JNI_SOURCES}
    )

    # Include directories
    target_include_directories(${target_name} PRIVATE
        ${GGML_DIR}/include
        ${GGML_DIR}/src
        ${GGML_DIR}/src/ggml-cpu
        ${GGML_DIR}/src/ggml-cpu/arch/arm
        ${WHISPER_CPP_DIR}/include
        ${WHISPER_CPP_DIR}/src
    )

    target_compile_definitions(${target_name} PRIVATE 
        GGML_USE_CPU
        GGML_VERSION="${GGML_VERSION}"
        GGML_COMMIT="${GGML_COMMIT}"
        WHISPER_VERSION="${WHISPER_VERSION}"
    )

    if (${target_name} STREQUAL "whisper_v8fp16_va")
        target_compile_options(${target_name} PRIVATE -march=armv8.2-a+fp16)
    elseif (${target_name} STREQUAL "whisper_vfpv4")
        target_compile_options(${target_name} PRIVATE -mfpu=neon-vfpv4)
    endif ()

    if (NOT ${CMAKE_BUILD_TYPE} STREQUAL "Debug")
        target_compile_options(${target_name} PRIVATE -O3)
        target_compile_options(${target_name} PRIVATE -fvisibility=hidden -fvisibility-inlines-hidden)
        target_compile_options(${target_name} PRIVATE -ffunction-sections -fdata-sections)

        target_link_options(${target_name} PRIVATE -Wl,--gc-sections)
        target_link_options(${target_name} PRIVATE -Wl,--exclude-libs,ALL)
        target_link_options(${target_name} PRIVATE -flto)
    endif ()

    target_link_libraries(${target_name} ${LOG_LIB} android)

endfunction()

if (${ANDROID_ABI} STREQUAL "arm64-v8a")
    build_library("whisper_v8fp16_va")
elseif (${ANDROID_ABI} STREQUAL "armeabi-v7a")
    build_library("whisper_vfpv4")
endif ()

build_library("whisper") # Default target
