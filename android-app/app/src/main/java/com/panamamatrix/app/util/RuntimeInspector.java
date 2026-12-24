package com.panamamatrix.app.util;

import android.os.Build;
import android.os.Debug;

import java.util.Arrays;

/**
 * Inspects real Android ART runtime, memory, CPU architecture, and desktop optimization availability.
 * Never fabricates benchmarks or claims unsupported desktop APIs work on Android.
 */
public final class RuntimeInspector {

    public static final class RuntimeSnapshot {
        public final String vmName;
        public final String vmVersion;
        public final String androidVersion;
        public final int sdkInt;
        public final String supportedAbis;
        public final int cpuCores;
        public final long heapUsedBytes;
        public final long heapMaxBytes;
        public final long nativeHeapAllocatedBytes;
        public final boolean vectorApiSupported;
        public final boolean panamaFfmSupported;
        public final String vectorApiReason;
        public final String panamaFfmReason;

        public RuntimeSnapshot(
                String vmName, String vmVersion, String androidVersion, int sdkInt,
                String supportedAbis, int cpuCores, long heapUsedBytes, long heapMaxBytes,
                long nativeHeapAllocatedBytes, boolean vectorApiSupported, boolean panamaFfmSupported,
                String vectorApiReason, String panamaFfmReason) {
            this.vmName = vmName;
            this.vmVersion = vmVersion;
            this.androidVersion = androidVersion;
            this.sdkInt = sdkInt;
            this.supportedAbis = supportedAbis;
            this.cpuCores = cpuCores;
            this.heapUsedBytes = heapUsedBytes;
            this.heapMaxBytes = heapMaxBytes;
            this.nativeHeapAllocatedBytes = nativeHeapAllocatedBytes;
            this.vectorApiSupported = vectorApiSupported;
            this.panamaFfmSupported = panamaFfmSupported;
            this.vectorApiReason = vectorApiReason;
            this.panamaFfmReason = panamaFfmReason;
        }
    }

    private RuntimeInspector() {}

    public static RuntimeSnapshot capture() {
        Runtime rt = Runtime.getRuntime();
        long heapUsed = rt.totalMemory() - rt.freeMemory();
        long heapMax = rt.maxMemory();
        long nativeAllocated = Debug.getNativeHeapAllocatedSize();

        boolean vectorSupported = isClassPresent("jdk.incubator.vector.DoubleVector");
        boolean panamaSupported = isClassPresent("java.lang.foreign.Arena");

        String vectorReason = vectorSupported
                ? "Supported on current JVM."
                : "Unsupported on Android ART: jdk.incubator.vector is a HotSpot JVM SIMD module not included in the Android Runtime (ART) bootclasspath. Safe scalar Java pricing-core fallback is active.";

        String panamaReason = panamaSupported
                ? "Supported on current JVM."
                : "Unsupported on Android ART: java.lang.foreign (Project Panama FFM) requires desktop OpenJDK 22+ and is not available in Android SDK/ART. Direct off-heap execution is available on the Spring Boot desktop backend.";

        return new RuntimeSnapshot(
                System.getProperty("java.vm.name", "Android ART"),
                System.getProperty("java.vm.version", "unknown"),
                Build.VERSION.RELEASE,
                Build.VERSION.SDK_INT,
                Arrays.toString(Build.SUPPORTED_ABIS),
                rt.availableProcessors(),
                heapUsed,
                heapMax,
                nativeAllocated,
                vectorSupported,
                panamaSupported,
                vectorReason,
                panamaReason
        );
    }

    private static boolean isClassPresent(String className) {
        try {
            Class.forName(className);
            return true;
        } catch (ClassNotFoundException | LinkageError e) {
            return false;
        }
    }
}
