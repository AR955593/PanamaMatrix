package com.panamamatrix.hpc.simd;

import com.panamamatrix.pricing.model.OptionType;

import jdk.incubator.vector.FloatVector;
import jdk.incubator.vector.VectorOperators;
import jdk.incubator.vector.VectorSpecies;

import java.util.Random;

/**
 * Vectorized Geometric Brownian Motion (GBM) Monte Carlo engine using FloatVector.SPECIES_256 (8 paths/op).
 */
public final class VectorMonteCarloEngine {

    private static final VectorSpecies<Float> F256 = SimdMathEngine.F256;

    private VectorMonteCarloEngine() {}

    public static float[] generateNormals(int count, long seed) {
        Random rng = new Random(seed);
        float[] z = new float[count];
        for (int i = 0; i < count; i++) {
            z[i] = (float) rng.nextGaussian();
        }
        return z;
    }

    public static double simulateWithNormals(
            float s, float k, float r, float vol, float t, float q,
            OptionType type, float[] normalVariates) {
        int n = normalVariates.length;
        float drift = (r - q - 0.5f * vol * vol) * t;
        float volSqrtT = vol * (float) Math.sqrt(t);
        float discount = (float) Math.exp(-r * t);

        FloatVector vS = FloatVector.broadcast(F256, s);
        FloatVector vK = FloatVector.broadcast(F256, k);
        FloatVector vDrift = FloatVector.broadcast(F256, drift);
        FloatVector vVolSqrtT = FloatVector.broadcast(F256, volSqrtT);
        FloatVector vZero = FloatVector.zero(F256);

        double sumPayoff = 0.0;
        int upper = F256.loopBound(n);
        int i = 0;

        for (; i < upper; i += F256.length()) {
            FloatVector z = FloatVector.fromArray(F256, normalVariates, i);
            FloatVector st = vS.mul(vDrift.add(vVolSqrtT.mul(z)).lanewise(VectorOperators.EXP));
            FloatVector payoff = (type == OptionType.CALL)
                    ? st.sub(vK).max(vZero)
                    : vK.sub(st).max(vZero);
            sumPayoff += payoff.reduceLanes(VectorOperators.ADD);
        }

        for (; i < n; i++) {
            double st = s * Math.exp(drift + volSqrtT * normalVariates[i]);
            double payoff = (type == OptionType.CALL) ? Math.max(st - k, 0.0) : Math.max(k - st, 0.0);
            sumPayoff += payoff;
        }

        return discount * (sumPayoff / n);
    }
}
