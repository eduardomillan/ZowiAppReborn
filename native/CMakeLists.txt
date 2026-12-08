# Núcleo C++ de ZowiDesktop (submódulo native/ZowiDesktop) para Android.
# Compila solo src/core y src/firmware (nada de Qt, GUI ni CLI) y la capa JNI.
#
#   Gradle:        lo llama app/build.gradle (externalNativeBuild)
#   Tests en PC:   cmake -S native -B build/native-host -DZOWI_NATIVE_TESTS=ON
#   Tests en móvil: scripts/native-tests.sh (compila con el NDK y los ejecuta por adb)
cmake_minimum_required(VERSION 3.16)
project(zowi_native LANGUAGES CXX)

set(CMAKE_CXX_STANDARD 20)
set(CMAKE_CXX_STANDARD_REQUIRED ON)
set(CMAKE_POSITION_INDEPENDENT_CODE ON)

set(ZOWI_DESKTOP_DIR "${CMAKE_CURRENT_SOURCE_DIR}/ZowiDesktop" CACHE PATH "Raíz del submódulo ZowiDesktop")
option(ZOWI_NATIVE_TESTS "Compila los tests del núcleo de Desktop" OFF)
option(ZOWI_NATIVE_JNI "Compila la biblioteca JNI para la app" ON)

if(NOT EXISTS "${ZOWI_DESKTOP_DIR}/src/core/CMakeLists.txt")
    message(FATAL_ERROR "Falta el submódulo: git submodule update --init")
endif()

# nlohmann_json 3.11.3, copia fija (la misma versión que Desktop descarga) para no necesitar red.
add_library(nlohmann_json INTERFACE)
add_library(nlohmann_json::nlohmann_json ALIAS nlohmann_json)
target_include_directories(nlohmann_json INTERFACE "${CMAKE_CURRENT_SOURCE_DIR}/third_party/nlohmann_json/include")

add_subdirectory("${ZOWI_DESKTOP_DIR}/src/core" core)
add_subdirectory("${ZOWI_DESKTOP_DIR}/src/firmware" firmware)

if(ZOWI_NATIVE_TESTS)
    enable_testing()
    add_subdirectory("${ZOWI_DESKTOP_DIR}/src/core/tests" core_tests)

    if(ANDROID)
        # tmpnam() devuelve "/tmp/..." en Android: se redirige a $TMPDIR (ver tests/android_tmpnam.cpp).
        get_directory_property(zowi_test_targets DIRECTORY "${ZOWI_DESKTOP_DIR}/src/core/tests" BUILDSYSTEM_TARGETS)
        foreach(t IN LISTS zowi_test_targets)
            target_sources(${t} PRIVATE "${CMAKE_CURRENT_SOURCE_DIR}/tests/android_tmpnam.cpp")
            target_link_options(${t} PRIVATE "-Wl,--wrap=tmpnam")
        endforeach()
    endif()
endif()

if(ZOWI_NATIVE_JNI)
    add_library(zowi_jni SHARED
        jni/zowi_jni.cpp jni/core_loop.cpp jni/jni_transport.cpp
        jni/robot_link_jni.cpp jni/connection_jni.cpp jni/commands_jni.cpp)
    target_link_libraries(zowi_jni PRIVATE Zowi::core Zowi::firmware log)
endif()
