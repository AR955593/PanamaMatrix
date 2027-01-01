package com.panamamatrix.hpc.scalar;

import java.util.Random;

/**
 * Deterministic derivative portfolio generator supporting 1k, 10k, 100k, or any size N.
 */
public final class PortfolioGenerator {

    private PortfolioGenerator() {}

    public static PortfolioDataset generate(int size, long seed) {
        if (size <= 0) {
            throw new IllegalArgumentException("Portfolio size must be > 0");
        }
        PortfolioDataset ds = new PortfolioDataset(size, seed);
        Random rng = new Random(seed);

        for (int i = 0; i < size; i++) {
            float s = 50.0f + rng.nextFloat() * 150.0f;           // 50 .. 200
            float k = s * (0.75f + rng.nextFloat() * 0.50f);       // 0.75S .. 1.25S
            float r = 0.01f + rng.nextFloat() * 0.07f;             // 1% .. 8%
            float vol = 0.10f + rng.nextFloat() * 0.45f;           // 10% .. 55%
            float t = 0.10f + rng.nextFloat() * 2.90f;             // 0.1 .. 3.0 yrs
            float q = rng.nextFloat() * 0.03f;                     // 0% .. 3%
            int put = rng.nextBoolean() ? 1 : 0;
            float qty = (rng.nextBoolean() ? 1.0f : -1.0f) * (1 + rng.nextInt(20));
            float mult = 100.0f;

            ds.spotsF[i] = s;
            ds.strikesF[i] = k;
            ds.ratesF[i] = r;
            ds.volsF[i] = vol;
            ds.timesF[i] = t;
            ds.dividendsF[i] = q;
            ds.isPut[i] = put;
            ds.quantitiesF[i] = qty;
            ds.multipliersF[i] = mult;

            ds.spotsD[i] = s;
            ds.strikesD[i] = k;
            ds.ratesD[i] = r;
            ds.volsD[i] = vol;
            ds.timesD[i] = t;
            ds.dividendsD[i] = q;
            ds.quantitiesD[i] = qty;
            ds.multipliersD[i] = mult;
        }
        return ds;
    }

    /**
     * Generates a deterministic portfolio and runs {@link PortfolioDataset#validate()}
     * before returning it, guaranteeing structural and financial validity.
     */
    public static PortfolioDataset generateValidated(int size, long seed) {
        PortfolioDataset ds = generate(size, seed);
        ds.validate();
        return ds;
    }
}
