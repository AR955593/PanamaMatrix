package com.panamamatrix.hpc.simd;

import jdk.incubator.vector.DoubleVector;
import jdk.incubator.vector.FloatVector;
import jdk.incubator.vector.VectorMask;
import jdk.incubator.vector.VectorOperators;
import jdk.incubator.vector.VectorSpecies;

/**
 * Real Java Vector API SIMD math kernels using FloatVector.SPECIES_256 (8 lanes)
 * and DoubleVector.SPECIES_256 (4 lanes).
 */
public final class SimdMathEngine {

    public static final VectorSpecies<Float> F256 = FloatVector.SPECIES_256;
    public static final VectorSpecies<Double> D256 = DoubleVector.SPECIES_256;

    private static final float INV_SQRT_2_F = (float) (1.0 / Math.sqrt(2.0));
    private static final float INV_SQRT_2PI_F = (float) (1.0 / Math.sqrt(2.0 * Math.PI));

    private static final double INV_SQRT_2_D = 1.0 / Math.sqrt(2.0);

    private SimdMathEngine() {}

    /**
     * Vectorized Standard Normal PDF phi(x) for 8 float lanes simultaneously.
     */
    public static FloatVector normPdf256(FloatVector x) {
        FloatVector negHalfX2 = x.mul(x).mul(-0.5f);
        return negHalfX2.lanewise(VectorOperators.EXP).mul(INV_SQRT_2PI_F);
    }

    /**
     * Vectorized Standard Normal CDF Phi(x) for 8 float lanes simultaneously
     * using Abramowitz & Stegun 7.1.26 rational approximation + masked sign blend.
     */
    public static FloatVector normCdf256(FloatVector x) {
        FloatVector absX = x.abs().mul(INV_SQRT_2_F);
        FloatVector one = FloatVector.broadcast(F256, 1.0f);
        FloatVector t = one.div(absX.mul(0.3275911f).add(1.0f));

        FloatVector poly = t.mul(1.061405429f).sub(1.453152027f)
                .mul(t).add(1.421413741f)
                .mul(t).sub(0.284496736f)
                .mul(t).add(0.254829592f)
                .mul(t);

        FloatVector expNegX2 = absX.mul(absX).neg().lanewise(VectorOperators.EXP);
        FloatVector y = one.sub(poly.mul(expNegX2));

        FloatVector posCdf = one.add(y).mul(0.5f);
        FloatVector negCdf = one.sub(y).mul(0.5f);

        VectorMask<Float> isNonNeg = x.compare(VectorOperators.GE, 0.0f);
        return negCdf.blend(posCdf, isNonNeg);
    }

    /**
     * Vectorized Standard Normal CDF Phi(x) for 4 double lanes simultaneously.
     */
    public static DoubleVector normCdfDouble256(DoubleVector x) {
        DoubleVector absX = x.abs().mul(INV_SQRT_2_D);
        DoubleVector one = DoubleVector.broadcast(D256, 1.0);
        DoubleVector t = one.div(absX.mul(0.3275911).add(1.0));

        DoubleVector poly = t.mul(1.061405429).sub(1.453152027)
                .mul(t).add(1.421413741)
                .mul(t).sub(0.284496736)
                .mul(t).add(0.254829592)
                .mul(t);

        DoubleVector expNegX2 = absX.mul(absX).neg().lanewise(VectorOperators.EXP);
        DoubleVector y = one.sub(poly.mul(expNegX2));

        DoubleVector posCdf = one.add(y).mul(0.5);
        DoubleVector negCdf = one.sub(y).mul(0.5);

        VectorMask<Double> isNonNeg = x.compare(VectorOperators.GE, 0.0);
        return negCdf.blend(posCdf, isNonNeg);
    }
}
