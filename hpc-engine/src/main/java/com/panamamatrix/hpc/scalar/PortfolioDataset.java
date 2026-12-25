package com.panamamatrix.hpc.scalar;

/**
 * Deterministic Structure-of-Arrays (SoA) derivative portfolio dataset.
 * Provides both float32 (for FloatVector.SPECIES_256) and float64 (reference precision) arrays.
 */
public final class PortfolioDataset {
    public final int size;
    public final long seed;

    public final float[] spotsF;
    public final float[] strikesF;
    public final float[] ratesF;
    public final float[] volsF;
    public final float[] timesF;
    public final float[] dividendsF;
    public final int[] isPut;
    public final float[] quantitiesF;
    public final float[] multipliersF;

    public final double[] spotsD;
    public final double[] strikesD;
    public final double[] ratesD;
    public final double[] volsD;
    public final double[] timesD;
    public final double[] dividendsD;
    public final double[] quantitiesD;
    public final double[] multipliersD;

    public PortfolioDataset(int size, long seed) {
        this.size = size;
        this.seed = seed;
        this.spotsF = new float[size];
        this.strikesF = new float[size];
        this.ratesF = new float[size];
        this.volsF = new float[size];
        this.timesF = new float[size];
        this.dividendsF = new float[size];
        this.isPut = new int[size];
        this.quantitiesF = new float[size];
        this.multipliersF = new float[size];

        this.spotsD = new double[size];
        this.strikesD = new double[size];
        this.ratesD = new double[size];
        this.volsD = new double[size];
        this.timesD = new double[size];
        this.dividendsD = new double[size];
        this.quantitiesD = new double[size];
        this.multipliersD = new double[size];
    }
}
