package com.panamamatrix.hpc.scalar;

import com.panamamatrix.hpc.memory.OffHeapPortfolio;
import com.panamamatrix.pricing.math.NormalDistribution;

import java.lang.foreign.ValueLayout;

/**
 * Scalar SoA financial baseline for heap (float[] and double[]) and off-heap (MemorySegment) portfolios.
 * Handles edge cases (zero vol, expired options, invalid inputs) without silently returning zero.
 */
public final class ScalarPortfolioEngine {

    private static final float INV_SQRT_2PI_F = (float) (1.0 / Math.sqrt(2.0 * Math.PI));
    private static final float INV_SQRT_2_F = (float) (1.0 / Math.sqrt(2.0));

    private ScalarPortfolioEngine() {}

    /**
     * Float32 scalar normal CDF (Abramowitz & Stegun 7.1.26) matching FloatVector SIMD math precision.
     */
    public static float normCdfFloat(float x) {
        if (!Float.isFinite(x)) return Float.NaN;
        float absX = Math.abs(x) * INV_SQRT_2_F;
        float t = 1.0f / (1.0f + 0.3275911f * absX);
        float poly = (((((1.061405429f * t - 1.453152027f) * t) + 1.421413741f) * t
                - 0.284496736f) * t + 0.254829592f) * t;
        float y = 1.0f - poly * (float) Math.exp(-absX * absX);
        return x >= 0.0f ? 0.5f * (1.0f + y) : 0.5f * (1.0f - y);
    }

    public static void priceHeapFloat(PortfolioDataset ds, float[] outPrices) {
        int n = ds.size;
        for (int i = 0; i < n; i++) {
            outPrices[i] = priceSingleFloat(
                    ds.spotsF[i], ds.strikesF[i], ds.ratesF[i],
                    ds.volsF[i], ds.timesF[i], ds.dividendsF[i], ds.isPut[i]);
        }
    }

    public static void priceOffHeapFloat(OffHeapPortfolio p) {
        int n = p.size();
        for (int i = 0; i < n; i++) {
            long off = (long) i * Float.BYTES;
            float s = p.spotsF.get(ValueLayout.JAVA_FLOAT, off);
            float k = p.strikesF.get(ValueLayout.JAVA_FLOAT, off);
            float r = p.ratesF.get(ValueLayout.JAVA_FLOAT, off);
            float vol = p.volsF.get(ValueLayout.JAVA_FLOAT, off);
            float t = p.timesF.get(ValueLayout.JAVA_FLOAT, off);
            float q = p.dividendsF.get(ValueLayout.JAVA_FLOAT, off);
            int isPut = p.isPutMask.get(ValueLayout.JAVA_INT, (long) i * Integer.BYTES);

            p.pricesF.set(ValueLayout.JAVA_FLOAT, off, priceSingleFloat(s, k, r, vol, t, q, isPut));
        }
    }

    public static void priceHeapDouble(PortfolioDataset ds, double[] outPrices) {
        int n = ds.size;
        for (int i = 0; i < n; i++) {
            double s = ds.spotsD[i];
            double k = ds.strikesD[i];
            double r = ds.ratesD[i];
            double vol = ds.volsD[i];
            double t = ds.timesD[i];
            double q = ds.dividendsD[i];
            if (s <= 0.0 || k <= 0.0 || !Double.isFinite(s) || !Double.isFinite(k)
                    || !Double.isFinite(r) || !Double.isFinite(vol) || !Double.isFinite(t) || !Double.isFinite(q)) {
                outPrices[i] = Double.NaN;
                continue;
            }
            if (t <= 0.0) {
                outPrices[i] = ds.isPut[i] == 1 ? Math.max(k - s, 0.0) : Math.max(s - k, 0.0);
                continue;
            }
            if (vol <= 0.0) {
                double fwd = s * Math.exp(-q * t) - k * Math.exp(-r * t);
                outPrices[i] = ds.isPut[i] == 1 ? Math.max(-fwd, 0.0) : Math.max(fwd, 0.0);
                continue;
            }
            double sqrtT = Math.sqrt(t);
            double volSqrtT = vol * sqrtT;
            double d1 = (Math.log(s / k) + (r - q + 0.5 * vol * vol) * t) / volSqrtT;
            double d2 = d1 - volSqrtT;
            double discS = s * Math.exp(-q * t);
            double discK = k * Math.exp(-r * t);
            outPrices[i] = ds.isPut[i] == 1
                    ? discK * NormalDistribution.cdf(-d2) - discS * NormalDistribution.cdf(-d1)
                    : discS * NormalDistribution.cdf(d1) - discK * NormalDistribution.cdf(d2);
        }
    }

    public static PortfolioRiskSummary calculateGreeksHeapFloat(
            PortfolioDataset ds,
            float[] prices, float[] deltas, float[] gammas,
            float[] vegas, float[] thetas, float[] rhos) {
        long t0 = System.nanoTime();
        int n = ds.size;
        double sumVal = 0.0, sumDelta = 0.0, sumGamma = 0.0, sumVega = 0.0, sumTheta = 0.0, sumRho = 0.0;

        for (int i = 0; i < n; i++) {
            float s = ds.spotsF[i];
            float k = ds.strikesF[i];
            float r = ds.ratesF[i];
            float vol = ds.volsF[i];
            float t = ds.timesF[i];
            float q = ds.dividendsF[i];
            int isPut = ds.isPut[i];

            if (!Float.isFinite(s) || !Float.isFinite(k) || !Float.isFinite(vol) || !Float.isFinite(t)
                    || s <= 0.0f || k <= 0.0f || vol <= 0.0f || t <= 0.0f) {
                prices[i] = Float.NaN;
                deltas[i] = Float.NaN;
                gammas[i] = Float.NaN;
                vegas[i] = Float.NaN;
                thetas[i] = Float.NaN;
                rhos[i] = Float.NaN;
                continue;
            }

            float sqrtT = (float) Math.sqrt(t);
            float volSqrtT = vol * sqrtT;
            float d1 = ((float) Math.log(s / k) + (r - q + 0.5f * vol * vol) * t) / volSqrtT;
            float d2 = d1 - volSqrtT;

            float expQT = (float) Math.exp(-q * t);
            float expRT = (float) Math.exp(-r * t);
            float pdfD1 = INV_SQRT_2PI_F * (float) Math.exp(-0.5f * d1 * d1);
            float cdfD1 = normCdfFloat(d1);
            float cdfD2 = normCdfFloat(d2);

            float gamma = (expQT * pdfD1) / (s * volSqrtT);
            float vegaPct = s * expQT * pdfD1 * sqrtT * 0.01f;
            float thetaCommon = -(s * expQT * pdfD1 * vol) / (2.0f * sqrtT);

            float price, delta, thetaAnnual, rhoPct;
            if (isPut == 1) {
                float cdfNegD1 = 1.0f - cdfD1;
                float cdfNegD2 = 1.0f - cdfD2;
                price = k * expRT * cdfNegD2 - s * expQT * cdfNegD1;
                delta = expQT * (cdfD1 - 1.0f);
                thetaAnnual = thetaCommon + r * k * expRT * cdfNegD2 - q * s * expQT * cdfNegD1;
                rhoPct = -k * t * expRT * cdfNegD2 * 0.01f;
            } else {
                price = s * expQT * cdfD1 - k * expRT * cdfD2;
                delta = expQT * cdfD1;
                thetaAnnual = thetaCommon - r * k * expRT * cdfD2 + q * s * expQT * cdfD1;
                rhoPct = k * t * expRT * cdfD2 * 0.01f;
            }
            float thetaDaily = thetaAnnual / 365.0f;

            prices[i] = price;
            deltas[i] = delta;
            gammas[i] = gamma;
            vegas[i] = vegaPct;
            thetas[i] = thetaDaily;
            rhos[i] = rhoPct;

            double weight = (double) ds.quantitiesF[i] * ds.multipliersF[i];
            sumVal += price * weight;
            sumDelta += delta * weight;
            sumGamma += gamma * weight;
            sumVega += vegaPct * weight;
            sumTheta += thetaDaily * weight;
            sumRho += rhoPct * weight;
        }

        return new PortfolioRiskSummary(
                n, "SCALAR_HEAP_FLOAT32",
                sumVal, sumDelta, sumGamma, sumVega, sumTheta, sumRho,
                System.nanoTime() - t0);
    }

    public static float priceSingleFloat(
            float s, float k, float r, float vol, float t, float q, int isPut) {
        if (!Float.isFinite(s) || !Float.isFinite(k) || !Float.isFinite(r)
                || !Float.isFinite(vol) || !Float.isFinite(t) || !Float.isFinite(q)
                || s <= 0.0f || k <= 0.0f) {
            return Float.NaN;
        }
        if (t <= 0.0f) {
            return isPut == 1 ? Math.max(k - s, 0.0f) : Math.max(s - k, 0.0f);
        }
        if (vol <= 0.0f) {
            float fwd = s * (float) Math.exp(-q * t) - k * (float) Math.exp(-r * t);
            return isPut == 1 ? Math.max(-fwd, 0.0f) : Math.max(fwd, 0.0f);
        }
        float sqrtT = (float) Math.sqrt(t);
        float volSqrtT = vol * sqrtT;
        float d1 = ((float) Math.log(s / k) + (r - q + 0.5f * vol * vol) * t) / volSqrtT;
        float d2 = d1 - volSqrtT;
        float discS = s * (float) Math.exp(-q * t);
        float discK = k * (float) Math.exp(-r * t);
        float call = discS * normCdfFloat(d1) - discK * normCdfFloat(d2);
        if (isPut == 1) {
            return call - discS + discK;
        }
        return call;
    }
}
