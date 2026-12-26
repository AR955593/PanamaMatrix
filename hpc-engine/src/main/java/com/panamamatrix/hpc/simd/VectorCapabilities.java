package com.panamamatrix.hpc.simd;

import jdk.incubator.vector.DoubleVector;
import jdk.incubator.vector.FloatVector;
import jdk.incubator.vector.VectorSpecies;

/**
 * Inspects Java Vector API species and documents hardware vs software vector shape semantics.
 */
public final class VectorCapabilities {

    public static final VectorSpecies<Float> FLOAT_256 = FloatVector.SPECIES_256;
    public static final VectorSpecies<Double> DOUBLE_256 = DoubleVector.SPECIES_256;

    public record Report(
            String float256Name,
            int float256Lanes,
            int float256BitSize,
            String floatPreferredName,
            int floatPreferredLanes,
            String double256Name,
            int double256Lanes,
            String osArch,
            String javaVersion,
            String note
    ) {}

    private VectorCapabilities() {}

    public static Report inspect() {
        return new Report(
                FLOAT_256.toString(),
                FLOAT_256.length(),
                FLOAT_256.vectorBitSize(),
                FloatVector.SPECIES_PREFERRED.toString(),
                FloatVector.SPECIES_PREFERRED.length(),
                DOUBLE_256.toString(),
                DOUBLE_256.length(),
                System.getProperty("os.arch", "unknown"),
                System.getProperty("java.version", "unknown"),
                "FloatVector.SPECIES_256 (8 x float32 lanes) is explicitly selected for assessment. Selecting SPECIES_256 defines the software vector shape; hardware AVX2/NEON lowering is performed by the C2 JIT compiler."
        );
    }
}
