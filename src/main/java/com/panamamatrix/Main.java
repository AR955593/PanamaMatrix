package com.panamamatrix;

public class Main {

    public static void main(String[] args) {

        double stockPrice = 100;
        double strikePrice = 100;
        double timeToExpiry = 1.0;
        double volatility = 0.20;
        double riskFreeRate = 0.05;

        double callPrice = BlackScholesPricer.calculateCallPrice(
                stockPrice,
                strikePrice,
                timeToExpiry,
                volatility,
                riskFreeRate
        );

        double putPrice = BlackScholesPricer.calculatePutPrice(
                stockPrice,
                strikePrice,
                timeToExpiry,
                volatility,
                riskFreeRate
        );

        System.out.println("Call Option Price: " + callPrice);
        System.out.println("Put Option Price: " + putPrice);

        MonteCarloPricer pricer = new MonteCarloPricer(12345);

        double monteCarloCall = pricer.calculateCallPrice(
                100, 100, 1.0, 0.20, 0.05, 100000
        );

        double monteCarloPut = pricer.calculatePutPrice(
                100, 100, 1.0, 0.20, 0.05, 100000
        );

        System.out.println("Monte Carlo Call: " + monteCarloCall);
        System.out.println("Monte Carlo Put: " + monteCarloPut);


        MonteCarloPricer pricer1 = new MonteCarloPricer(12345);
        MonteCarloPricer pricer2 = new MonteCarloPricer(12345);

        double call1 = pricer1.calculateCallPrice(
                100, 100, 1.0, 0.20, 0.05, 100000
        );

        double call2 = pricer2.calculateCallPrice(
                100, 100, 1.0, 0.20, 0.05, 100000
        );

        System.out.println(call1);
        System.out.println(call2);
        System.out.println(call1 == call2);

    }


}