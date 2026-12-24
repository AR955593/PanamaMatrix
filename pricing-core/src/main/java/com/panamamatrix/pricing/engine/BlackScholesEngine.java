package com.panamamatrix.pricing.engine;

import com.panamamatrix.pricing.math.NormalDistribution;
import com.panamamatrix.pricing.model.BlackScholesResult;
import com.panamamatrix.pricing.model.OptionInput;
import com.panamamatrix.pricing.validation.PricingValidator;

/**
 * Pure Java Black-Scholes-Merton European option pricing engine.
 */
public final class BlackScholesEngine {

    public BlackScholesResult price(OptionInput input) {
        PricingValidator.validateOptionInput(input);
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

        double discS = s * Math.exp(-q * t);
        double discK = k * Math.exp(-r * t);

        double callPrice = discS * NormalDistribution.cdf(d1) - discK * NormalDistribution.cdf(d2);
        double putPrice = discK * NormalDistribution.cdf(-d2) - discS * NormalDistribution.cdf(-d1);

        // Put-call parity: C - P = S*e^(-qT) - K*e^(-rT)
        double parityResidual = Math.abs((callPrice - putPrice) - (discS - discK));
        long elapsedNanos = System.nanoTime() - startNanos;

        return new BlackScholesResult(callPrice, putPrice, d1, d2, parityResidual, elapsedNanos);
    }
}
