cmake_minimum_required(VERSION 3.22.1)
project(hyper_calendar_bridge C)
add_library(hypercalendar SHARED IMPORTED)
set_target_properties(hypercalendar PROPERTIES IMPORTED_LOCATION
    "${CMAKE_CURRENT_SOURCE_DIR}/../jniLibs/${ANDROID_ABI}/libhypercalendar.so")
add_library(hyperbridge SHARED calendar_jni.c)
target_link_libraries(hyperbridge hypercalendar)

# Explicit alignment for Android devices with 16 KiB memory pages.
if(ANDROID_ABI STREQUAL "arm64-v8a" OR ANDROID_ABI STREQUAL "x86_64")
    target_link_options(hyperbridge PRIVATE "-Wl,-z,max-page-size=16384")
endif()
