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
        if (size <= 0) {
            throw new IllegalArgumentException("Portfolio size must be > 0, got: " + size);
        }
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

    /**
     * Validates structural integrity and financial bounds across all Structure-of-Arrays (SoA)
     * columns before passing the portfolio to scalar or SIMD pricing engines.
     *
     * @throws IllegalArgumentException if any array length mismatches {@link #size} or any entry is invalid
     */
    public void validate() {
        checkLength("spotsF", spotsF.length);
        checkLength("strikesF", strikesF.length);
        checkLength("ratesF", ratesF.length);
        checkLength("volsF", volsF.length);
        checkLength("timesF", timesF.length);
        checkLength("dividendsF", dividendsF.length);
        checkLength("isPut", isPut.length);
        checkLength("quantitiesF", quantitiesF.length);
        checkLength("multipliersF", multipliersF.length);

        checkLength("spotsD", spotsD.length);
        checkLength("strikesD", strikesD.length);
        checkLength("ratesD", ratesD.length);
        checkLength("volsD", volsD.length);
        checkLength("timesD", timesD.length);
        checkLength("dividendsD", dividendsD.length);
        checkLength("quantitiesD", quantitiesD.length);
        checkLength("multipliersD", multipliersD.length);

        for (int i = 0; i < size; i++) {
            requirePositiveFinite("spotsF", i, spotsF[i]);
            requirePositiveFinite("strikesF", i, strikesF[i]);
            requireFinite("ratesF", i, ratesF[i]);
            requirePositiveFinite("volsF", i, volsF[i]);
            requirePositiveFinite("timesF", i, timesF[i]);
            requireNonNegativeFinite("dividendsF", i, dividendsF[i]);
            requireFinite("quantitiesF", i, quantitiesF[i]);
            requireFinite("multipliersF", i, multipliersF[i]);

            requirePositiveFinite("spotsD", i, spotsD[i]);
            requirePositiveFinite("strikesD", i, strikesD[i]);
            requireFinite("ratesD", i, ratesD[i]);
            requirePositiveFinite("volsD", i, volsD[i]);
            requirePositiveFinite("timesD", i, timesD[i]);
            requireNonNegativeFinite("dividendsD", i, dividendsD[i]);
            requireFinite("quantitiesD", i, quantitiesD[i]);
            requireFinite("multipliersD", i, multipliersD[i]);

            if (isPut[i] != 0 && isPut[i] != 1) {
                throw new IllegalArgumentException(
                        "isPut[" + i + "] must be 0 (CALL) or 1 (PUT), got: " + isPut[i]);
            }
        }
    }

    private void checkLength(String field, int actual) {
        if (actual != size) {
            throw new IllegalArgumentException(
                    field + " length (" + actual + ") does not match portfolio size (" + size + ").");
        }
    }

    private static void requirePositiveFinite(String field, int index, double value) {
        if (!Double.isFinite(value) || value <= 0.0) {
            throw new IllegalArgumentException(
                    field + "[" + index + "] must be a finite positive number, got: " + value);
        }
    }

    private static void requireNonNegativeFinite(String field, int index, double value) {
        if (!Double.isFinite(value) || value < 0.0) {
            throw new IllegalArgumentException(
                    field + "[" + index + "] must be a finite non-negative number, got: " + value);
        }
    }

    private static void requireFinite(String field, int index, double value) {
        if (!Double.isFinite(value)) {
            throw new IllegalArgumentException(
                    field + "[" + index + "] must be a finite number, got: " + value);
        }
    }
}
