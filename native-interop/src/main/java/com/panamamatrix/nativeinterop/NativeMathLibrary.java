package com.panamamatrix.nativeinterop;

import java.lang.foreign.Arena;
import java.lang.foreign.FunctionDescriptor;
import java.lang.foreign.Linker;
import java.lang.foreign.MemorySegment;
import java.lang.foreign.SymbolLookup;
import java.lang.foreign.ValueLayout;
import java.lang.invoke.MethodHandle;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

/**
 * Project Panama Foreign Function & Memory API (Linker + SymbolLookup + MethodHandle)
 * bindings for panamamatrix_math C library. Zero JNI used.
 */
public final class NativeMathLibrary {

    public record Status(boolean available, String libraryPath, String reason) {}

    private static final Status STATUS;
    private static final Arena LIBRARY_ARENA = Arena.ofShared();
    private static MethodHandle mhVecMul;
    private static MethodHandle mhVecSum;
    private static MethodHandle mhDotProduct;
    private static MethodHandle mhPortfolioPayoff;
    private static MethodHandle mhBlackScholesBatch;

    static {
        Status resolved;
        try {
            Path libPath = findLibraryPath();
            if (libPath == null) {
                resolved = new Status(false, "none",
                        "Shared library not built for current 64-bit platform (" + expectedFileName() + "). "
                        + "Note: MinGW.org GCC 6.3.0 (mingw32) is 32-bit; a 64-bit compiler (mingw-w64 x86_64, Clang x64, or MSVC x64) is required on Windows.");
            } else {
                SymbolLookup lookup = SymbolLookup.libraryLookup(libPath, LIBRARY_ARENA);
                Linker linker = Linker.nativeLinker();

                mhVecMul = linker.downcallHandle(
                        lookup.find("pm_vec_mul").orElseThrow(),
                        FunctionDescriptor.ofVoid(ValueLayout.ADDRESS, ValueLayout.ADDRESS, ValueLayout.ADDRESS, ValueLayout.JAVA_INT));

                mhVecSum = linker.downcallHandle(
                        lookup.find("pm_vec_sum").orElseThrow(),
                        FunctionDescriptor.of(ValueLayout.JAVA_DOUBLE, ValueLayout.ADDRESS, ValueLayout.JAVA_INT));

                mhDotProduct = linker.downcallHandle(
                        lookup.find("pm_dot_product").orElseThrow(),
                        FunctionDescriptor.of(ValueLayout.JAVA_DOUBLE, ValueLayout.ADDRESS, ValueLayout.ADDRESS, ValueLayout.JAVA_INT));

                mhPortfolioPayoff = linker.downcallHandle(
                        lookup.find("pm_portfolio_payoff").orElseThrow(),
                        FunctionDescriptor.ofVoid(ValueLayout.ADDRESS, ValueLayout.ADDRESS, ValueLayout.ADDRESS, ValueLayout.ADDRESS, ValueLayout.JAVA_INT));

                mhBlackScholesBatch = linker.downcallHandle(
                        lookup.find("pm_black_scholes_batch").orElseThrow(),
                        FunctionDescriptor.ofVoid(
                                ValueLayout.ADDRESS, ValueLayout.ADDRESS, ValueLayout.ADDRESS,
                                ValueLayout.ADDRESS, ValueLayout.ADDRESS, ValueLayout.ADDRESS,
                                ValueLayout.ADDRESS, ValueLayout.ADDRESS, ValueLayout.JAVA_INT));

                resolved = new Status(true, libPath.toAbsolutePath().toString(), "Loaded via Panama Linker.nativeLinker()");
            }
        } catch (Throwable t) {
            resolved = new Status(false, "none", "Failed to load native library: " + t.getMessage());
        }
        STATUS = resolved;
    }

    private NativeMathLibrary() {}

    public static Status status() { return STATUS; }
    public static boolean isAvailable() { return STATUS.available(); }

    public static void vecMul(MemorySegment a, MemorySegment b, MemorySegment out, int len) {
        ensureLoaded();
        try {
            mhVecMul.invokeExact(a, b, out, len);
        } catch (Throwable t) {
            throw new RuntimeException("pm_vec_mul failed", t);
        }
    }

    public static double vecSum(MemorySegment a, int len) {
        ensureLoaded();
        try {
            return (double) mhVecSum.invokeExact(a, len);
        } catch (Throwable t) {
            throw new RuntimeException("pm_vec_sum failed", t);
        }
    }

    public static double dotProduct(MemorySegment a, MemorySegment b, int len) {
        ensureLoaded();
        try {
            return (double) mhDotProduct.invokeExact(a, b, len);
        } catch (Throwable t) {
            throw new RuntimeException("pm_dot_product failed", t);
        }
    }

    public static void portfolioPayoff(MemorySegment spots, MemorySegment strikes, MemorySegment isPut, MemorySegment out, int len) {
        ensureLoaded();
        try {
            mhPortfolioPayoff.invokeExact(spots, strikes, isPut, out, len);
        } catch (Throwable t) {
            throw new RuntimeException("pm_portfolio_payoff failed", t);
        }
    }

    public static void blackScholesBatch(
            MemorySegment spots, MemorySegment strikes, MemorySegment rates,
            MemorySegment vols, MemorySegment times, MemorySegment divs,
            MemorySegment isPut, MemorySegment outPrices, int len) {
        ensureLoaded();
        try {
            mhBlackScholesBatch.invokeExact(spots, strikes, rates, vols, times, divs, isPut, outPrices, len);
        } catch (Throwable t) {
            throw new RuntimeException("pm_black_scholes_batch failed", t);
        }
    }

    private static void ensureLoaded() {
        if (!STATUS.available()) {
            throw new IllegalStateException("Native C library unavailable: " + STATUS.reason());
        }
    }

    private static String expectedFileName() {
        String os = System.getProperty("os.name", "").toLowerCase();
        if (os.contains("win")) return "panamamatrix_math.dll";
        if (os.contains("mac")) return "libpanamamatrix_math.dylib";
        return "libpanamamatrix_math.so";
    }

    private static Path findLibraryPath() {
        String name = expectedFileName();
        List<Path> candidates = List.of(
                Path.of("native", name),
                Path.of("..", "native", name),
                Path.of("native", "build", name),
                Path.of("..", "native", "build", name)
        );
        for (Path p : candidates) {
            if (Files.exists(p)) return p;
        }
        return null;
    }
}
