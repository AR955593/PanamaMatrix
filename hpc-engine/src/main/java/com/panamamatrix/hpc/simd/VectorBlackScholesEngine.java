package com.panamamatrix.hpc.simd;

import com.panamamatrix.hpc.memory.OffHeapPortfolio;
import com.panamamatrix.hpc.scalar.PortfolioDataset;
import com.panamamatrix.hpc.scalar.ScalarPortfolioEngine;

import jdk.incubator.vector.DoubleVector;
import jdk.incubator.vector.FloatVector;
import jdk.incubator.vector.IntVector;
import jdk.incubator.vector.VectorMask;
import jdk.incubator.vector.VectorOperators;
import jdk.incubator.vector.VectorSpecies;

import java.lang.foreign.ValueLayout;
import java.nio.ByteOrder;

/**
 * Vectorized Black-Scholes-Merton pricing engine using FloatVector.SPECIES_256 (8 floats/op)
 * and DoubleVector.SPECIES_256 (4 doubles/op), supporting both Java heap arrays and Panama MemorySegments.
 */
public final class VectorBlackScholesEngine {

    private static final VectorSpecies<Float> F256 = SimdMathEngine.F256;
    private static final VectorSpecies<Double> D256 = SimdMathEngine.D256;
    private static final ByteOrder NATIVE_ORDER = ByteOrder.nativeOrder();

    private VectorBlackScholesEngine() {}

    public static void priceHeapFloat256(PortfolioDataset ds, float[] outPrices) {
        int n = ds.size;
        int upperBound = F256.loopBound(n);
        int i = 0;

        for (; i < upperBound; i += F256.length()) {
            FloatVector s = FloatVector.fromArray(F256, ds.spotsF, i);
            FloatVector k = FloatVector.fromArray(F256, ds.strikesF, i);
            FloatVector r = FloatVector.fromArray(F256, ds.ratesF, i);
            FloatVector vol = FloatVector.fromArray(F256, ds.volsF, i);
            FloatVector t = FloatVector.fromArray(F256, ds.timesF, i);
            FloatVector q = FloatVector.fromArray(F256, ds.dividendsF, i);
            IntVector putInt = IntVector.fromArray(IntVector.SPECIES_256, ds.isPut, i);
            VectorMask<Float> putMask = VectorMask.fromLong(F256, putInt.compare(VectorOperators.EQ, 1).toLong());

            FloatVector sqrtT = t.lanewise(VectorOperators.SQRT);
            FloatVector volSqrtT = vol.mul(sqrtT);
            FloatVector logSK = s.div(k).lanewise(VectorOperators.LOG);
            FloatVector drift = r.sub(q).add(vol.mul(vol).mul(0.5f)).mul(t);
            FloatVector d1 = logSK.add(drift).div(volSqrtT);
            FloatVector d2 = d1.sub(volSqrtT);

            FloatVector discS = s.mul(q.neg().mul(t).lanewise(VectorOperators.EXP));
            FloatVector discK = k.mul(r.neg().mul(t).lanewise(VectorOperators.EXP));

            FloatVector call = discS.mul(SimdMathEngine.normCdf256(d1))
                    .sub(discK.mul(SimdMathEngine.normCdf256(d2)));
            FloatVector put = call.sub(discS).add(discK);

            call.blend(put, putMask).intoArray(outPrices, i);
        }

        // Scalar tail for non-multiple of 8
        for (; i < n; i++) {
            outPrices[i] = ScalarPortfolioEngine.priceSingleFloat(
                    ds.spotsF[i], ds.strikesF[i], ds.ratesF[i],
                    ds.volsF[i], ds.timesF[i], ds.dividendsF[i], ds.isPut[i]);
        }
    }

    public static void priceOffHeapFloat256(OffHeapPortfolio p) {
        int n = p.size();
        int upperBound = F256.loopBound(n);
        int i = 0;

        for (; i < upperBound; i += F256.length()) {
            long offsetF = (long) i * Float.BYTES;
            long offsetI = (long) i * Integer.BYTES;

            FloatVector s = FloatVector.fromMemorySegment(F256, p.spotsF, offsetF, NATIVE_ORDER);
            FloatVector k = FloatVector.fromMemorySegment(F256, p.strikesF, offsetF, NATIVE_ORDER);
            FloatVector r = FloatVector.fromMemorySegment(F256, p.ratesF, offsetF, NATIVE_ORDER);
            FloatVector vol = FloatVector.fromMemorySegment(F256, p.volsF, offsetF, NATIVE_ORDER);
            FloatVector t = FloatVector.fromMemorySegment(F256, p.timesF, offsetF, NATIVE_ORDER);
            FloatVector q = FloatVector.fromMemorySegment(F256, p.dividendsF, offsetF, NATIVE_ORDER);
            IntVector putInt = IntVector.fromMemorySegment(IntVector.SPECIES_256, p.isPutMask, offsetI, NATIVE_ORDER);
            VectorMask<Float> putMask = VectorMask.fromLong(F256, putInt.compare(VectorOperators.EQ, 1).toLong());

            FloatVector sqrtT = t.lanewise(VectorOperators.SQRT);
            FloatVector volSqrtT = vol.mul(sqrtT);
            FloatVector logSK = s.div(k).lanewise(VectorOperators.LOG);
            FloatVector drift = r.sub(q).add(vol.mul(vol).mul(0.5f)).mul(t);
            FloatVector d1 = logSK.add(drift).div(volSqrtT);
            FloatVector d2 = d1.sub(volSqrtT);

            FloatVector discS = s.mul(q.neg().mul(t).lanewise(VectorOperators.EXP));
            FloatVector discK = k.mul(r.neg().mul(t).lanewise(VectorOperators.EXP));

            FloatVector call = discS.mul(SimdMathEngine.normCdf256(d1))
                    .sub(discK.mul(SimdMathEngine.normCdf256(d2)));
            FloatVector put = call.sub(discS).add(discK);

            call.blend(put, putMask).intoMemorySegment(p.pricesF, offsetF, NATIVE_ORDER);
        }

        // Scalar tail
        for (; i < n; i++) {
            long offF = (long) i * Float.BYTES;
            float res = ScalarPortfolioEngine.priceSingleFloat(
                    p.spotsF.get(ValueLayout.JAVA_FLOAT, offF),
                    p.strikesF.get(ValueLayout.JAVA_FLOAT, offF),
                    p.ratesF.get(ValueLayout.JAVA_FLOAT, offF),
                    p.volsF.get(ValueLayout.JAVA_FLOAT, offF),
                    p.timesF.get(ValueLayout.JAVA_FLOAT, offF),
                    p.dividendsF.get(ValueLayout.JAVA_FLOAT, offF),
                    p.isPutMask.get(ValueLayout.JAVA_INT, (long) i * Integer.BYTES));
            p.pricesF.set(ValueLayout.JAVA_FLOAT, offF, res);
        }
    }

    /**
     * Double-precision SIMD Black-Scholes (4 doubles per 256-bit vector) for accuracy-sensitive workloads.
     */
    public static void priceHeapDouble256(PortfolioDataset ds, double[] outPrices) {
        int n = ds.size;
        int upperBound = D256.loopBound(n);
        int i = 0;

        for (; i < upperBound; i += D256.length()) {
            DoubleVector s = DoubleVector.fromArray(D256, ds.spotsD, i);
            DoubleVector k = DoubleVector.fromArray(D256, ds.strikesD, i);
            DoubleVector r = DoubleVector.fromArray(D256, ds.ratesD, i);
            DoubleVector vol = DoubleVector.fromArray(D256, ds.volsD, i);
            DoubleVector t = DoubleVector.fromArray(D256, ds.timesD, i);
            DoubleVector q = DoubleVector.fromArray(D256, ds.dividendsD, i);

            long maskBits = 0L;
            for (int lane = 0; lane < D256.length(); lane++) {
                if (ds.isPut[i + lane] == 1) maskBits |= (1L << lane);
            }
            VectorMask<Double> putMask = VectorMask.fromLong(D256, maskBits);

            DoubleVector sqrtT = t.lanewise(VectorOperators.SQRT);
            DoubleVector volSqrtT = vol.mul(sqrtT);
            DoubleVector logSK = s.div(k).lanewise(VectorOperators.LOG);
            DoubleVector drift = r.sub(q).add(vol.mul(vol).mul(0.5)).mul(t);
            DoubleVector d1 = logSK.add(drift).div(volSqrtT);
            DoubleVector d2 = d1.sub(volSqrtT);

            DoubleVector discS = s.mul(q.neg().mul(t).lanewise(VectorOperators.EXP));
            DoubleVector discK = k.mul(r.neg().mul(t).lanewise(VectorOperators.EXP));

            DoubleVector call = discS.mul(SimdMathEngine.normCdfDouble256(d1))
                    .sub(discK.mul(SimdMathEngine.normCdfDouble256(d2)));
            DoubleVector put = call.sub(discS).add(discK);

            call.blend(put, putMask).intoArray(outPrices, i);
        }

        if (i < n) {
            double[] tail = new double[n];
            ScalarPortfolioEngine.priceHeapDouble(ds, tail);
            System.arraycopy(tail, i, outPrices, i, n - i);
        }
    }
}
