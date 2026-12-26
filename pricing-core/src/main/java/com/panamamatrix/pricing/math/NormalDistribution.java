package com.panamamatrix.pricing.math;

/**
 * High-precision Standard Normal Distribution N(0, 1) PDF and CDF.
 * Uses W. J. Cody's rational Chebyshev approximation for erfc(x) (relative error ~1e-15).
 */
public final class NormalDistribution {
    private static final double INV_SQRT_2PI = 1.0 / Math.sqrt(2.0 * Math.PI);
    private static final double INV_SQRT_2 = 1.0 / Math.sqrt(2.0);

    private NormalDistribution() {}

    /**
     * Standard normal probability density function phi(x).
     */
    public static double pdf(double x) {
        return INV_SQRT_2PI * Math.exp(-0.5 * x * x);
    }

    /**
     * Standard normal cumulative distribution function Phi(x).
     */
    public static double cdf(double x) {
        if (Double.isNaN(x)) {
            return Double.NaN;
        }
        if (x < -38.0) {
            return 0.0;
        }
        if (x > 38.0) {
            return 1.0;
        }
        return 0.5 * erfc(-x * INV_SQRT_2);
    }

    /**
     * Complementary error function erfc(x) using Cody's algorithm (1969).
     */
    public static double erfc(double x) {
        double absX = Math.abs(x);
        double result;

        if (absX <= 0.46875) {
            double ysq = absX * absX;
            double xnum = 1.85777706184603153e-1 * ysq;
            double xden = ysq;
            xnum = (xnum + 3.16112374387056560e0) * ysq;
            xden = (xden + 2.36012909523441209e1) * ysq;
            xnum = (xnum + 1.13864154151050156e2) * ysq;
            xden = (xden + 2.44024637934444173e2) * ysq;
            xnum = (xnum + 3.77485237685302021e2) * ysq;
            xden = (xden + 1.28261652607737228e3) * ysq;
            double erfVal = absX * (xnum + 3.20937758913846947e3) / (xden + 2.84423683343917062e3);
            if (x < 0) {
                erfVal = -erfVal;
            }
            return 1.0 - erfVal;
        } else if (absX <= 4.0) {
            double xnum = 2.15311535474403846e-8 * absX;
            double xden = absX;
            xnum = (xnum + 5.64188496988670089e-1) * absX;
            xden = (xden + 1.57449261107098347e1) * absX;
            xnum = (xnum + 8.88314979438837594e0) * absX;
            xden = (xden + 1.17693950891312499e2) * absX;
            xnum = (xnum + 6.61191906371416295e1) * absX;
            xden = (xden + 5.37181101862009858e2) * absX;
            xnum = (xnum + 2.98635138197400131e2) * absX;
            xden = (xden + 1.62138957456669019e3) * absX;
            xnum = (xnum + 8.81952221241769090e2) * absX;
            xden = (xden + 3.29079923573345963e3) * absX;
            xnum = (xnum + 1.71204761263407058e3) * absX;
            xden = (xden + 4.36261909014324716e3) * absX;
            xnum = (xnum + 2.05107837782607147e3) * absX;
            xden = (xden + 3.43936767414372164e3) * absX;
            result = Math.exp(-absX * absX) * (xnum + 1.23033935479799725e3) / (xden + 1.23033935480374942e3);
        } else {
            double z = 1.0 / (absX * absX);
            double num = (((1.63153871373020978e-2 * z + 3.05326634961232344e-1) * z
                    + 3.60344899949804439e-1) * z + 1.25781726111229246e-1) * z
                    + 1.60837851487422766e-2;
            num = num * z + 6.58749161529837803e-4;
            double den = (((2.56852019228982231e-2 * z + 1.87295284992346047e0) * z
                    + 5.27905102951428412e0) * z + 6.05183413124413191e0) * z
                    + 2.33520497626869185e0;
            den = den * z + 1.0;
            result = (Math.exp(-absX * absX) / absX) * (INV_SQRT_2PI * Math.sqrt(2.0) / 2.0 * 2.0 * 0.56418958354775628695 / 0.56418958354775628695 * (0.56418958354775628695 - z * num / den));
            // Simplified exact form: (exp(-x^2)/x) * (1/sqrt(pi) - z * num / den)
            double invSqrtPi = 0.56418958354775628695;
            result = (Math.exp(-absX * absX) / absX) * (invSqrtPi - z * num / den);
        }

        return x < 0.0 ? 2.0 - result : result;
    }
}
