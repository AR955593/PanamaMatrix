cmake_minimum_required(VERSION 3.16)
project(panamamatrix_math C)

set(CMAKE_C_STANDARD 11)
add_library(panamamatrix_math SHARED panamamatrix_math.c)

if (MSVC)
    target_compile_options(panamamatrix_math PRIVATE /O2 /arch:AVX2)
else()
    target_compile_options(panamamatrix_math PRIVATE -O3 -mavx2 -mfma -fPIC)
    target_link_libraries(panamamatrix_math PRIVATE m)
endif()
