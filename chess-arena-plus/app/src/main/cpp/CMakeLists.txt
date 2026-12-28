cmake_minimum_required(VERSION 3.22.1)
project(chess_engine CXX)

set(SRC ${CMAKE_CURRENT_SOURCE_DIR}/stockfish/src)
file(GLOB SOURCES CONFIGURE_DEPENDS
    ${SRC}/*.cpp ${SRC}/syzygy/*.cpp ${SRC}/nnue/*.cpp ${SRC}/nnue/features/*.cpp)

add_executable(stockfish ${SOURCES})
target_compile_features(stockfish PRIVATE cxx_std_17)
# Sinir ağı gömülmez; motor "Use NNUE = false" ile çalıştırılır.
target_compile_definitions(stockfish PRIVATE NNUE_EMBEDDING_OFF NDEBUG)
target_compile_options(stockfish PRIVATE -O3 -fno-exceptions -w)

if(CMAKE_SIZEOF_VOID_P EQUAL 8)
    target_compile_definitions(stockfish PRIVATE IS_64BIT USE_POPCNT)
endif()
if(ANDROID_ABI STREQUAL "arm64-v8a")
    target_compile_definitions(stockfish PRIVATE USE_NEON=8)
elseif(ANDROID_ABI STREQUAL "armeabi-v7a")
    target_compile_definitions(stockfish PRIVATE USE_NEON=7)
elseif(CMAKE_SYSTEM_PROCESSOR MATCHES "x86_64|AMD64")
    target_compile_definitions(stockfish PRIVATE USE_SSE41 USE_SSSE3 USE_SSE2)
    target_compile_options(stockfish PRIVATE -msse4.1 -mssse3 -mpopcnt)
endif()

if(ANDROID)
    # Android yalnızca "lib*.so" adlı dosyaları kurulum klasörüne çıkarır ve oradan çalıştırılmalarına
    # izin verir. Bu bir kütüphane değil, UCI ile konuşulan ayrı bir programdır.
    set_target_properties(stockfish PROPERTIES
        OUTPUT_NAME "libstockfish.so"
        RUNTIME_OUTPUT_DIRECTORY "${CMAKE_LIBRARY_OUTPUT_DIRECTORY}")
    target_link_options(stockfish PRIVATE -Wl,-z,max-page-size=16384 -s)
else()
    find_package(Threads REQUIRED)
    target_link_libraries(stockfish PRIVATE Threads::Threads)
endif()
