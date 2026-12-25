package com.panamamatrix.cli;

import com.panamamatrix.hpc.memory.MemoryStatistics;
import com.panamamatrix.hpc.memory.OffHeapMemoryManager;
import com.panamamatrix.hpc.memory.OffHeapPortfolio;
import com.panamamatrix.hpc.scalar.PortfolioDataset;
import com.panamamatrix.hpc.scalar.PortfolioGenerator;
import com.panamamatrix.hpc.scalar.PortfolioRiskSummary;
import com.panamamatrix.hpc.scalar.ScalarPortfolioEngine;
import com.panamamatrix.hpc.simd.VectorBlackScholesEngine;
import com.panamamatrix.hpc.simd.VectorCapabilities;
import com.panamamatrix.hpc.simd.VectorGreeksEngine;
import com.panamamatrix.hpc.simd.VectorMonteCarloEngine;
import com.panamamatrix.marketdata.MarketDataPipeline;
import com.panamamatrix.marketdata.MarketDataStatistics;
import com.panamamatrix.nativeinterop.NativeMathLibrary;
import com.panamamatrix.pricing.engine.BlackScholesEngine;
import com.panamamatrix.pricing.engine.GreeksEngine;
import com.panamamatrix.pricing.engine.MonteCarloEngine;
import com.panamamatrix.pricing.model.OptionInput;
import com.panamamatrix.pricing.model.OptionType;

import java.lang.management.GarbageCollectorMXBean;
import java.lang.management.ManagementFactory;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Locale;

/**
 * Command-line interface for PanamaMatrix V3.0 HPC assessment demonstration.
 */
public final class PanamaMatrixCli {

    public static void main(String[] args) throws Exception {
        if (args.length == 0 || "--help".equals(args[0]) || "-h".equals(args[0])) {
            printHelp();
            return;
        }

        String cmd = args[0].toLowerCase(Locale.ROOT);
        switch (cmd) {
            case "info" -> cmdInfo();
            case "price" -> cmdPrice();
            case "greeks" -> cmdGreeks();
            case "monte-carlo" -> cmdMonteCarlo();
            case "portfolio" -> cmdPortfolio(parseIntFlag(args, "--size", 100_000));
            case "benchmark" -> cmdBenchmark(parseIntFlag(args, "--size", 100_000));
            case "memory-test" -> cmdMemoryTest(parseSizeFlag(args, "--size", "64M"));
            case "vector-test" -> cmdVectorTest();
            case "native-test" -> cmdNativeTest();
            case "market-stream" -> cmdMarketStream(parseIntFlag(args, "--events", 1_000_000));
            case "gc-test" -> cmdGcTest();
            case "report" -> cmdReport();
            case "demo" -> cmdDemo();
            default -> {
                System.err.println("Unknown command: " + cmd);
                printHelp();
                System.exit(1);
            }
        }
    }

    private static void cmdInfo() {
        var vec = VectorCapabilities.inspect();
        var nat = NativeMathLibrary.status();
        var mem = MemoryStatistics.capture();
        System.out.println("=== PANAMAMATRIX V3.0 SYSTEM INFO ===");
        System.out.printf("Java Version   : %s (%s)%n", vec.javaVersion(), System.getProperty("java.vm.name"));
        System.out.printf("OS / Arch      : %s / %s%n", System.getProperty("os.name"), vec.osArch());
        System.out.printf("CPU Cores      : %d%n", Runtime.getRuntime().availableProcessors());
        System.out.printf("Vector Species : %s (%d lanes, %d bits)%n", vec.float256Name(), vec.float256Lanes(), vec.float256BitSize());
        System.out.printf("Native C Lib   : %s (%s)%n", nat.available() ? "LOADED" : "UNAVAILABLE", nat.reason());
        System.out.printf("JVM Heap Max   : %.2f MB%n", mem.jvmHeapMaxBytes() / (1024.0 * 1024.0));
        System.out.print("Active GCs     : ");
        for (GarbageCollectorMXBean gc : ManagementFactory.getGarbageCollectorMXBeans()) {
            System.out.print(gc.getName() + " ");
        }
        System.out.println();
    }

    private static void cmdPrice() {
        OptionInput in = new OptionInput(100, 100, 0.05, 0.20, 1.0, 0.0);
        var res = new BlackScholesEngine().price(in);
        System.out.printf(Locale.US, "Black-Scholes (S=100, K=100, r=5%%, vol=20%%, T=1y): Call=$%.4f, Put=$%.4f (%.3f ms)%n",
                res.getCallPrice(), res.getPutPrice(), res.getExecutionTimeNanos() / 1e6);
    }

    private static void cmdGreeks() {
        OptionInput in = new OptionInput(100, 100, 0.05, 0.20, 1.0, 0.0);
        var g = new GreeksEngine().calculate(in, OptionType.CALL);
        System.out.printf(Locale.US, "Call Greeks: Delta=%.4f, Gamma=%.4f, Theta/d=%.4f, Vega1%%=%.4f, Rho1%%=%.4f%n",
                g.getDelta(), g.getGamma(), g.getThetaDaily(), g.getVegaPerPercent(), g.getRhoPerPercent());
    }

    private static void cmdMonteCarlo() {
        OptionInput in = new OptionInput(100, 100, 0.05, 0.20, 1.0, 0.0);
        var mc = new MonteCarloEngine().simulate(in, OptionType.CALL, 100_000, 42L);
        System.out.printf(Locale.US, "Monte Carlo (100k paths, seed=42): Price=$%.4f +/- %.4f (%.2f ms)%n",
                mc.getEstimatedPrice(), mc.getStandardError(), mc.getExecutionTimeNanos() / 1e6);
    }

    private static void cmdPortfolio(int size) {
        PortfolioDataset ds = PortfolioGenerator.generate(size, 42L);
        float[] p = new float[size], d = new float[size], g = new float[size], v = new float[size], t = new float[size], r = new float[size];
        PortfolioRiskSummary sum = VectorGreeksEngine.calculateGreeksHeap256(ds, p, d, g, v, t, r);
        System.out.printf(Locale.US, "Portfolio Risk (%s, %,d derivatives):%n", sum.engineMode(), sum.portfolioSize());
        System.out.printf(Locale.US, "  Market Value: $%,.2f | Delta: %,.2f | Gamma: %,.2f | Vega1%%: %,.2f | Theta/d: %,.2f | Rho1%%: %,.2f%n",
                sum.totalMarketValue(), sum.totalDelta(), sum.totalGamma(), sum.totalVegaPerPercent(), sum.totalThetaDaily(), sum.totalRhoPerPercent());
        System.out.printf(Locale.US, "  Time: %.2f ms | Throughput: %,.0f deriv/sec%n",
                sum.executionTimeNanos() / 1e6, sum.derivativesPerSecond());
    }

    private static void cmdBenchmark(int size) {
        PortfolioDataset ds = PortfolioGenerator.generate(size, 42L);
        float[] out = new float[size];
        // Warmup
        for (int w = 0; w < 3; w++) {
            ScalarPortfolioEngine.priceHeapFloat(ds, out);
            VectorBlackScholesEngine.priceHeapFloat256(ds, out);
        }
        long t0 = System.nanoTime();
        ScalarPortfolioEngine.priceHeapFloat(ds, out);
        long scalarNs = System.nanoTime() - t0;

        long t1 = System.nanoTime();
        VectorBlackScholesEngine.priceHeapFloat256(ds, out);
        long vecNs = System.nanoTime() - t1;

        long vecOffNs;
        try (OffHeapPortfolio off = new OffHeapPortfolio(size, false)) {
            off.loadFromArrays(ds.spotsF, ds.strikesF, ds.ratesF, ds.volsF, ds.timesF,
                    ds.dividendsF, ds.isPut, ds.quantitiesF, ds.multipliersF);
            VectorBlackScholesEngine.priceOffHeapFloat256(off);
            long t2 = System.nanoTime();
            VectorBlackScholesEngine.priceOffHeapFloat256(off);
            vecOffNs = System.nanoTime() - t2;
        }

        System.out.printf(Locale.US, "Benchmark (N=%,d):%n", size);
        System.out.printf(Locale.US, "  Scalar Heap      : %.2f ms%n", scalarNs / 1e6);
        System.out.printf(Locale.US, "  Vector Heap 256  : %.2f ms (Speedup: %.2fx)%n", vecNs / 1e6, (double) scalarNs / vecNs);
        System.out.printf(Locale.US, "  Vector OffHeap256: %.2f ms (Speedup: %.2fx)%n", vecOffNs / 1e6, (double) scalarNs / vecOffNs);
    }

    private static void cmdMemoryTest(long bytes) {
        System.out.printf("Allocating %,d bytes (%.2f MB) via Panama Arena...%n", bytes, bytes / (1024.0 * 1024.0));
        var before = MemoryStatistics.capture();
        try (OffHeapMemoryManager mgr = OffHeapMemoryManager.allocateConfined(bytes)) {
            mgr.setFloat(0, 100.5f);
            mgr.setFloat((bytes / Float.BYTES) - 1L, 200.5f);
            var during = MemoryStatistics.capture();
            System.out.printf("  Before Active: %,d B | During Active: %,d B | Verified endpoints: %.1f, %.1f%n",
                    before.activeOffHeapBytes(), during.activeOffHeapBytes(),
                    mgr.getFloat(0), mgr.getFloat((bytes / Float.BYTES) - 1L));
        }
        var after = MemoryStatistics.capture();
        System.out.printf("  After Arena.close() Active: %,d B (Released cleanly)%n", after.activeOffHeapBytes());
    }

    private static void cmdVectorTest() {
        var cap = VectorCapabilities.inspect();
        System.out.println("Vector API: " + cap.float256Name() + " (" + cap.float256Lanes() + " lanes)");
        cmdBenchmark(10_000);
    }

    private static void cmdNativeTest() {
        var status = NativeMathLibrary.status();
        System.out.println("Native Interop Available: " + status.available());
        System.out.println("Details: " + status.reason());
    }

    private static void cmdMarketStream(int events) {
        try (MarketDataPipeline pipeline = new MarketDataPipeline(4096, 256, true)) {
            MarketDataStatistics st = pipeline.runSimulation(events, true);
            System.out.printf(Locale.US,
                    "Disruptor Stream (SIMULATED): Produced=%,d, Consumed=%,d, Dropped=%,d, Throughput=%,.0f/s, AvgLat=%.2f us, P99Lat=%.2f us%n",
                    st.producedCount(), st.consumedCount(), st.droppedCount(),
                    st.throughputEventsPerSec(), st.avgLatencyMicros(), st.p99LatencyMicros());
        }
    }

    private static void cmdGcTest() {
        long t0 = System.nanoTime();
        for (int i = 0; i < 20; i++) {
            PortfolioDataset ds = PortfolioGenerator.generate(25_000, i);
            float[] out = new float[25_000];
            VectorBlackScholesEngine.priceHeapFloat256(ds, out);
        }
        long elapsedMs = (System.nanoTime() - t0) / 1_000_000L;
        System.out.println("GC Workload completed in " + elapsedMs + " ms. Active GCs:");
        for (GarbageCollectorMXBean gc : ManagementFactory.getGarbageCollectorMXBeans()) {
            System.out.printf("  %s: count=%d, time=%d ms%n", gc.getName(), gc.getCollectionCount(), gc.getCollectionTime());
        }
    }

    private static void cmdReport() throws Exception {
        Path p = Path.of("reports", "performance-report.md");
        if (!Files.exists(p)) p = Path.of("..", "reports", "performance-report.md");
        if (Files.exists(p)) {
            System.out.println(Files.readString(p));
        } else {
            System.out.println("No performance-report.md found yet. Run benchmarks first.");
        }
    }

    private static void cmdDemo() {
        cmdInfo();
        System.out.println();
        cmdPrice();
        cmdGreeks();
        cmdMonteCarlo();
        System.out.println();
        cmdMemoryTest(OffHeapMemoryManager.SIZE_16_MB);
        System.out.println();
        cmdPortfolio(100_000);
        System.out.println();
        cmdMarketStream(100_000);
    }

    private static int parseIntFlag(String[] args, String flag, int def) {
        for (int i = 0; i < args.length - 1; i++) {
            if (flag.equals(args[i])) return Integer.parseInt(args[i + 1]);
        }
        return def;
    }

    private static long parseSizeFlag(String[] args, String flag, String def) {
        String val = def;
        for (int i = 0; i < args.length - 1; i++) {
            if (flag.equals(args[i])) val = args[i + 1];
        }
        val = val.trim().toUpperCase(Locale.ROOT);
        if (val.endsWith("G")) return Long.parseLong(val.substring(0, val.length() - 1)) * 1024L * 1024L * 1024L;
        if (val.endsWith("M")) return Long.parseLong(val.substring(0, val.length() - 1)) * 1024L * 1024L;
        return Long.parseLong(val);
    }

    private static void printHelp() {
        System.out.println("PanamaMatrix V3.0 CLI");
        System.out.println("Commands: info | price | greeks | monte-carlo | portfolio --size N | benchmark --size N | memory-test --size 16M..2G | vector-test | native-test | market-stream --events N | gc-test | report | demo");
    }
}
