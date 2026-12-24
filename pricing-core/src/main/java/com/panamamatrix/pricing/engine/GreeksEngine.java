package com.panamamatrix.pricing.engine;

import com.panamamatrix.pricing.math.NormalDistribution;
import com.panamamatrix.pricing.model.GreeksResult;
import com.panamamatrix.pricing.model.OptionInput;
import com.panamamatrix.pricing.model.OptionType;
import com.panamamatrix.pricing.validation.PricingValidator;

/**
 * Analytical Black-Scholes-Merton Greeks calculator.
 * Conventions:
 * - Theta: annual (per year) and daily (annual / 365.0)
 * - Vega: per-unit (100% vol move) and per-1% (0.01 vol move)
 * - Rho: per-unit (100% rate move) and per-1% (0.01 rate move)
 */
public final class GreeksEngine {

    public GreeksResult calculate(OptionInput input, OptionType optionType) {
        PricingValidator.validateOptionInput(input);
        if (optionType == null) {
            throw new IllegalArgumentException("Option type must not be null.");
        }
        long startNanos = System.nanoTime();

        double s = input.getStockPrice();
        double k = input.getStrikePrice();
        double r = input.getRiskFreeRate();
        double sigma = input.getVolatility();
        double t = input.getTimeToExpiration();
        double q = input.getDividendYield();

        double sqrtT = Math.sqrt(t);
        double sigmaSqrtT = sigma * sqrtT;
        double d1 = (Math.log(s / k) + (r - q + 0.5 * sigma * sigma) * t) / sigmaSqrtT;
        double d2 = d1 - sigmaSqrtT;

        double expQT = Math.exp(-q * t);
        double expRT = Math.exp(-r * t);
        double pdfD1 = NormalDistribution.pdf(d1);
        double cdfD1 = NormalDistribution.cdf(d1);
        double cdfD2 = NormalDistribution.cdf(d2);
        double cdfNegD1 = NormalDistribution.cdf(-d1);
        double cdfNegD2 = NormalDistribution.cdf(-d2);

        double gamma = (expQT * pdfD1) / (s * sigmaSqrtT);
        double vegaPerUnit = s * expQT * pdfD1 * sqrtT;
        double vegaPerPercent = vegaPerUnit * 0.01;

        double optionPrice;
        double delta;
        double thetaAnnual;
        double rhoPerUnit;

        double thetaCommon = -(s * expQT * pdfD1 * sigma) / (2.0 * sqrtT);

        if (optionType == OptionType.CALL) {
            optionPrice = s * expQT * cdfD1 - k * expRT * cdfD2;
            delta = expQT * cdfD1;
            thetaAnnual = thetaCommon - r * k * expRT * cdfD2 + q * s * expQT * cdfD1;
            rhoPerUnit = k * t * expRT * cdfD2;
        } else {
            optionPrice = k * expRT * cdfNegD2 - s * expQT * cdfNegD1;
            delta = expQT * (cdfD1 - 1.0);
            thetaAnnual = thetaCommon + r * k * expRT * cdfNegD2 - q * s * expQT * cdfNegD1;
            rhoPerUnit = -k * t * expRT * cdfNegD2;
        }

        double thetaDaily = thetaAnnual / 365.0;
        double rhoPerPercent = rhoPerUnit * 0.01;
        long elapsedNanos = System.nanoTime() - startNanos;

        return new GreeksResult(
                optionType,
                optionPrice,
                delta,
                gamma,
                thetaAnnual,
                thetaDaily,
                vegaPerUnit,
                vegaPerPercent,
                rhoPerUnit,
                rhoPerPercent,
                elapsedNanos
        );
    }
}
