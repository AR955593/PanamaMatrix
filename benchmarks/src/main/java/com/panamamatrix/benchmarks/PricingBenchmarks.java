package com.panamamatrix.benchmarks;

import com.panamamatrix.hpc.memory.OffHeapPortfolio;
import com.panamamatrix.hpc.scalar.PortfolioDataset;
import com.panamamatrix.hpc.scalar.PortfolioGenerator;
import com.panamamatrix.hpc.scalar.PortfolioRiskSummary;
import com.panamamatrix.hpc.scalar.ScalarPortfolioEngine;
import com.panamamatrix.hpc.simd.VectorBlackScholesEngine;
import com.panamamatrix.hpc.simd.VectorGreeksEngine;
import com.panamamatrix.hpc.simd.VectorMonteCarloEngine;
import com.panamamatrix.pricing.model.OptionType;
import org.openjdk.jmh.annotations.*;
import org.openjdk.jmh.infra.Blackhole;

import java.util.concurrent.TimeUnit;

@BenchmarkMode(Mode.AverageTime)
@OutputTimeUnit(TimeUnit.MILLISECONDS)
@State(Scope.Benchmark)
@Warmup(iterations = 2, time = 1)
@Measurement(iterations = 3, time = 1)
@Fork(1)
public class PricingBenchmarks {

    @Param({"100000"})
    public int portfolioSize;

    private PortfolioDataset dataset;
    private OffHeapPortfolio offHeapPortfolio;
    private float[] outPrices;
    private float[] gPrices, gDeltas, gGammas, gVegas, gThetas, gRhos;
    private float[] mcNormals;

    @Setup(Level.Trial)
    public void setup() {
        dataset = PortfolioGenerator.generate(portfolioSize, 42L);
        offHeapPortfolio = new OffHeapPortfolio(portfolioSize, false);
        offHeapPortfolio.loadFromArrays(
                dataset.spotsF, dataset.strikesF, dataset.ratesF, dataset.volsF,
                dataset.timesF, dataset.dividendsF, dataset.isPut,
                dataset.quantitiesF, dataset.multipliersF);

        outPrices = new float[portfolioSize];
        gPrices = new float[portfolioSize];
        gDeltas = new float[portfolioSize];
        gGammas = new float[portfolioSize];
        gVegas = new float[portfolioSize];
        gThetas = new float[portfolioSize];
        gRhos = new float[portfolioSize];

        mcNormals = VectorMonteCarloEngine.generateNormals(portfolioSize, 42L);
    }

    @TearDown(Level.Trial)
    public void tearDown() {
        if (offHeapPortfolio != null) {
            offHeapPortfolio.close();
        }
    }

    @Benchmark
    public void scalarHeapBlackScholes(Blackhole bh) {
        ScalarPortfolioEngine.priceHeapFloat(dataset, outPrices);
        bh.consume(outPrices);
    }

    @Benchmark
    public void scalarOffHeapBlackScholes(Blackhole bh) {
        ScalarPortfolioEngine.priceOffHeapFloat(offHeapPortfolio);
        bh.consume(offHeapPortfolio.pricesF);
    }

    @Benchmark
    public void vectorHeapBlackScholes256(Blackhole bh) {
        VectorBlackScholesEngine.priceHeapFloat256(dataset, outPrices);
        bh.consume(outPrices);
    }

    @Benchmark
    public void vectorOffHeapBlackScholes256(Blackhole bh) {
        VectorBlackScholesEngine.priceOffHeapFloat256(offHeapPortfolio);
        bh.consume(offHeapPortfolio.pricesF);
    }

    @Benchmark
    public void scalarHeapGreeks(Blackhole bh) {
        PortfolioRiskSummary sum = ScalarPortfolioEngine.calculateGreeksHeapFloat(
                dataset, gPrices, gDeltas, gGammas, gVegas, gThetas, gRhos);
        bh.consume(sum);
    }

    @Benchmark
    public void vectorHeapGreeks256(Blackhole bh) {
        PortfolioRiskSummary sum = VectorGreeksEngine.calculateGreeksHeap256(
                dataset, gPrices, gDeltas, gGammas, gVegas, gThetas, gRhos);
        bh.consume(sum);
    }

    @Benchmark
    public void scalarMonteCarlo(Blackhole bh) {
        double drift = (0.05 - 0.5 * 0.20 * 0.20) * 1.0;
        double volSqrtT = 0.20;
        double sum = 0.0;
        for (float z : mcNormals) {
            double st = 100.0 * Math.exp(drift + volSqrtT * z);
            sum += Math.max(st - 100.0, 0.0);
        }
        bh.consume(Math.exp(-0.05) * (sum / mcNormals.length));
    }

    @Benchmark
    public void vectorMonteCarlo256(Blackhole bh) {
        double price = VectorMonteCarloEngine.simulateWithNormals(
                100f, 100f, 0.05f, 0.20f, 1.0f, 0.0f, OptionType.CALL, mcNormals);
        bh.consume(price);
    }
}
