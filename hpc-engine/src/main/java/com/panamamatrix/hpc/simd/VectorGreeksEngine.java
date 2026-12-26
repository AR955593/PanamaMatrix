package com.panamamatrix.hpc.simd;

import com.panamamatrix.hpc.memory.OffHeapPortfolio;
import com.panamamatrix.hpc.scalar.PortfolioDataset;
import com.panamamatrix.hpc.scalar.PortfolioRiskSummary;
import com.panamamatrix.hpc.scalar.ScalarPortfolioEngine;

import jdk.incubator.vector.FloatVector;
import jdk.incubator.vector.IntVector;
import jdk.incubator.vector.VectorMask;
import jdk.incubator.vector.VectorOperators;
import jdk.incubator.vector.VectorSpecies;

import java.lang.foreign.ValueLayout;
import java.nio.ByteOrder;

/**
 * Vectorized Batch Greeks (Delta, Gamma, Vega, Theta, Rho) using FloatVector.SPECIES_256
 * with branchless VectorMask Call/Put selection and portfolio risk aggregation.
 */
public final class VectorGreeksEngine {

    private static final VectorSpecies<Float> F256 = SimdMathEngine.F256;
    private static final ByteOrder NATIVE_ORDER = ByteOrder.nativeOrder();
    private static final float INV_365 = 1.0f / 365.0f;

    private VectorGreeksEngine() {}

    public static PortfolioRiskSummary calculateGreeksHeap256(
            PortfolioDataset ds,
            float[] prices, float[] deltas, float[] gammas,
            float[] vegas, float[] thetas, float[] rhos) {
        long t0 = System.nanoTime();
        int n = ds.size;
        int upperBound = F256.loopBound(n);
        int i = 0;

        double sumVal = 0.0, sumDelta = 0.0, sumGamma = 0.0, sumVega = 0.0, sumTheta = 0.0, sumRho = 0.0;

        for (; i < upperBound; i += F256.length()) {
            FloatVector s = FloatVector.fromArray(F256, ds.spotsF, i);
            FloatVector k = FloatVector.fromArray(F256, ds.strikesF, i);
            FloatVector r = FloatVector.fromArray(F256, ds.ratesF, i);
            FloatVector vol = FloatVector.fromArray(F256, ds.volsF, i);
            FloatVector t = FloatVector.fromArray(F256, ds.timesF, i);
            FloatVector q = FloatVector.fromArray(F256, ds.dividendsF, i);
            FloatVector qty = FloatVector.fromArray(F256, ds.quantitiesF, i);
            FloatVector mult = FloatVector.fromArray(F256, ds.multipliersF, i);

            IntVector putInt = IntVector.fromArray(IntVector.SPECIES_256, ds.isPut, i);
            VectorMask<Float> putMask = VectorMask.fromLong(F256, putInt.compare(VectorOperators.EQ, 1).toLong());

            FloatVector sqrtT = t.lanewise(VectorOperators.SQRT);
            FloatVector volSqrtT = vol.mul(sqrtT);
            FloatVector d1 = s.div(k).lanewise(VectorOperators.LOG)
                    .add(r.sub(q).add(vol.mul(vol).mul(0.5f)).mul(t))
                    .div(volSqrtT);
            FloatVector d2 = d1.sub(volSqrtT);

            FloatVector expQT = q.neg().mul(t).lanewise(VectorOperators.EXP);
            FloatVector expRT = r.neg().mul(t).lanewise(VectorOperators.EXP);
            FloatVector pdfD1 = SimdMathEngine.normPdf256(d1);
            FloatVector cdfD1 = SimdMathEngine.normCdf256(d1);
            FloatVector cdfD2 = SimdMathEngine.normCdf256(d2);
            FloatVector cdfNegD1 = FloatVector.broadcast(F256, 1.0f).sub(cdfD1);
            FloatVector cdfNegD2 = FloatVector.broadcast(F256, 1.0f).sub(cdfD2);

            FloatVector gamma = expQT.mul(pdfD1).div(s.mul(volSqrtT));
            FloatVector vegaPct = s.mul(expQT).mul(pdfD1).mul(sqrtT).mul(0.01f);
            FloatVector thetaCommon = s.mul(expQT).mul(pdfD1).mul(vol).neg().div(sqrtT.mul(2.0f));

            FloatVector callPrice = s.mul(expQT).mul(cdfD1).sub(k.mul(expRT).mul(cdfD2));
            FloatVector putPrice = k.mul(expRT).mul(cdfNegD2).sub(s.mul(expQT).mul(cdfNegD1));
            FloatVector price = callPrice.blend(putPrice, putMask);

            FloatVector callDelta = expQT.mul(cdfD1);
            FloatVector putDelta = expQT.mul(cdfD1.sub(1.0f));
            FloatVector delta = callDelta.blend(putDelta, putMask);

            FloatVector callTheta = thetaCommon.sub(r.mul(k).mul(expRT).mul(cdfD2)).add(q.mul(s).mul(expQT).mul(cdfD1));
            FloatVector putTheta = thetaCommon.add(r.mul(k).mul(expRT).mul(cdfNegD2)).sub(q.mul(s).mul(expQT).mul(cdfNegD1));
            FloatVector thetaDaily = callTheta.blend(putTheta, putMask).mul(INV_365);

            FloatVector callRho = k.mul(t).mul(expRT).mul(cdfD2).mul(0.01f);
            FloatVector putRho = k.neg().mul(t).mul(expRT).mul(cdfNegD2).mul(0.01f);
            FloatVector rhoPct = callRho.blend(putRho, putMask);

            price.intoArray(prices, i);
            delta.intoArray(deltas, i);
            gamma.intoArray(gammas, i);
            vegaPct.intoArray(vegas, i);
            thetaDaily.intoArray(thetas, i);
            rhoPct.intoArray(rhos, i);

            FloatVector w = qty.mul(mult);
            sumVal += price.mul(w).reduceLanes(VectorOperators.ADD);
            sumDelta += delta.mul(w).reduceLanes(VectorOperators.ADD);
            sumGamma += gamma.mul(w).reduceLanes(VectorOperators.ADD);
            sumVega += vegaPct.mul(w).reduceLanes(VectorOperators.ADD);
            sumTheta += thetaDaily.mul(w).reduceLanes(VectorOperators.ADD);
            sumRho += rhoPct.mul(w).reduceLanes(VectorOperators.ADD);
        }

        // Tail elements
        if (i < n) {
            float[] pTail = new float[n], dTail = new float[n], gTail = new float[n];
            float[] vTail = new float[n], thTail = new float[n], rTail = new float[n];
            ScalarPortfolioEngine.calculateGreeksHeapFloat(ds, pTail, dTail, gTail, vTail, thTail, rTail);
            for (int j = i; j < n; j++) {
                prices[j] = pTail[j];
                deltas[j] = dTail[j];
                gammas[j] = gTail[j];
                vegas[j] = vTail[j];
                thetas[j] = thTail[j];
                rhos[j] = rTail[j];
                double w = (double) ds.quantitiesF[j] * ds.multipliersF[j];
                sumVal += prices[j] * w;
                sumDelta += deltas[j] * w;
                sumGamma += gammas[j] * w;
                sumVega += vegas[j] * w;
                sumTheta += thetas[j] * w;
                sumRho += rhos[j] * w;
            }
        }

        return new PortfolioRiskSummary(
                n, "VECTOR_HEAP_SPECIES_256",
                sumVal, sumDelta, sumGamma, sumVega, sumTheta, sumRho,
                System.nanoTime() - t0);
    }

    public static PortfolioRiskSummary calculateGreeksOffHeap256(OffHeapPortfolio p) {
        long t0 = System.nanoTime();
        int n = p.size();
        int upperBound = F256.loopBound(n);
        int i = 0;

        double sumVal = 0.0, sumDelta = 0.0, sumGamma = 0.0, sumVega = 0.0, sumTheta = 0.0, sumRho = 0.0;

        for (; i < upperBound; i += F256.length()) {
            long offF = (long) i * Float.BYTES;
            long offI = (long) i * Integer.BYTES;

            FloatVector s = FloatVector.fromMemorySegment(F256, p.spotsF, offF, NATIVE_ORDER);
            FloatVector k = FloatVector.fromMemorySegment(F256, p.strikesF, offF, NATIVE_ORDER);
            FloatVector r = FloatVector.fromMemorySegment(F256, p.ratesF, offF, NATIVE_ORDER);
            FloatVector vol = FloatVector.fromMemorySegment(F256, p.volsF, offF, NATIVE_ORDER);
            FloatVector t = FloatVector.fromMemorySegment(F256, p.timesF, offF, NATIVE_ORDER);
            FloatVector q = FloatVector.fromMemorySegment(F256, p.dividendsF, offF, NATIVE_ORDER);
            FloatVector qty = FloatVector.fromMemorySegment(F256, p.quantitiesF, offF, NATIVE_ORDER);
            FloatVector mult = FloatVector.fromMemorySegment(F256, p.multipliersF, offF, NATIVE_ORDER);

            IntVector putInt = IntVector.fromMemorySegment(IntVector.SPECIES_256, p.isPutMask, offI, NATIVE_ORDER);
            VectorMask<Float> putMask = VectorMask.fromLong(F256, putInt.compare(VectorOperators.EQ, 1).toLong());

            FloatVector sqrtT = t.lanewise(VectorOperators.SQRT);
            FloatVector volSqrtT = vol.mul(sqrtT);
            FloatVector d1 = s.div(k).lanewise(VectorOperators.LOG)
                    .add(r.sub(q).add(vol.mul(vol).mul(0.5f)).mul(t))
                    .div(volSqrtT);
            FloatVector d2 = d1.sub(volSqrtT);

            FloatVector expQT = q.neg().mul(t).lanewise(VectorOperators.EXP);
            FloatVector expRT = r.neg().mul(t).lanewise(VectorOperators.EXP);
            FloatVector pdfD1 = SimdMathEngine.normPdf256(d1);
            FloatVector cdfD1 = SimdMathEngine.normCdf256(d1);
            FloatVector cdfD2 = SimdMathEngine.normCdf256(d2);
            FloatVector cdfNegD1 = FloatVector.broadcast(F256, 1.0f).sub(cdfD1);
            FloatVector cdfNegD2 = FloatVector.broadcast(F256, 1.0f).sub(cdfD2);

            FloatVector gamma = expQT.mul(pdfD1).div(s.mul(volSqrtT));
            FloatVector vegaPct = s.mul(expQT).mul(pdfD1).mul(sqrtT).mul(0.01f);
            FloatVector thetaCommon = s.mul(expQT).mul(pdfD1).mul(vol).neg().div(sqrtT.mul(2.0f));

            FloatVector price = s.mul(expQT).mul(cdfD1).sub(k.mul(expRT).mul(cdfD2))
                    .blend(k.mul(expRT).mul(cdfNegD2).sub(s.mul(expQT).mul(cdfNegD1)), putMask);
            FloatVector delta = expQT.mul(cdfD1).blend(expQT.mul(cdfD1.sub(1.0f)), putMask);
            FloatVector thetaDaily = thetaCommon.sub(r.mul(k).mul(expRT).mul(cdfD2)).add(q.mul(s).mul(expQT).mul(cdfD1))
                    .blend(thetaCommon.add(r.mul(k).mul(expRT).mul(cdfNegD2)).sub(q.mul(s).mul(expQT).mul(cdfNegD1)), putMask)
                    .mul(INV_365);
            FloatVector rhoPct = k.mul(t).mul(expRT).mul(cdfD2).mul(0.01f)
                    .blend(k.neg().mul(t).mul(expRT).mul(cdfNegD2).mul(0.01f), putMask);

            price.intoMemorySegment(p.pricesF, offF, NATIVE_ORDER);
            delta.intoMemorySegment(p.deltasF, offF, NATIVE_ORDER);
            gamma.intoMemorySegment(p.gammasF, offF, NATIVE_ORDER);
            vegaPct.intoMemorySegment(p.vegasF, offF, NATIVE_ORDER);
            thetaDaily.intoMemorySegment(p.thetasF, offF, NATIVE_ORDER);
            rhoPct.intoMemorySegment(p.rhosF, offF, NATIVE_ORDER);

            FloatVector w = qty.mul(mult);
            sumVal += price.mul(w).reduceLanes(VectorOperators.ADD);
            sumDelta += delta.mul(w).reduceLanes(VectorOperators.ADD);
            sumGamma += gamma.mul(w).reduceLanes(VectorOperators.ADD);
            sumVega += vegaPct.mul(w).reduceLanes(VectorOperators.ADD);
            sumTheta += thetaDaily.mul(w).reduceLanes(VectorOperators.ADD);
            sumRho += rhoPct.mul(w).reduceLanes(VectorOperators.ADD);
        }

        for (; i < n; i++) {
            long offF = (long) i * Float.BYTES;
            float price = ScalarPortfolioEngine.priceSingleFloat(
                    p.spotsF.get(ValueLayout.JAVA_FLOAT, offF),
                    p.strikesF.get(ValueLayout.JAVA_FLOAT, offF),
                    p.ratesF.get(ValueLayout.JAVA_FLOAT, offF),
                    p.volsF.get(ValueLayout.JAVA_FLOAT, offF),
                    p.timesF.get(ValueLayout.JAVA_FLOAT, offF),
                    p.dividendsF.get(ValueLayout.JAVA_FLOAT, offF),
                    p.isPutMask.get(ValueLayout.JAVA_INT, (long) i * Integer.BYTES));
            p.pricesF.set(ValueLayout.JAVA_FLOAT, offF, price);
            double w = (double) p.quantitiesF.get(ValueLayout.JAVA_FLOAT, offF)
                    * p.multipliersF.get(ValueLayout.JAVA_FLOAT, offF);
            sumVal += price * w;
        }

        return new PortfolioRiskSummary(
                n, "VECTOR_OFFHEAP_SPECIES_256",
                sumVal, sumDelta, sumGamma, sumVega, sumTheta, sumRho,
                System.nanoTime() - t0);
    }
}
