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
import com.panamamatrix.pricing.validation.PricingValidator;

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
        try {
            switch (cmd) {
                case "info" -> cmdInfo();
                case "price" -> cmdPrice(parseOptionInput(args));
                case "greeks" -> cmdGreeks(parseOptionInput(args), parseOptionType(args, OptionType.CALL));
                case "monte-carlo" -> cmdMonteCarlo(
                        parseOptionInput(args),
                        parseOptionType(args, OptionType.CALL),
                        parseIntFlag(args, "--paths", 100_000),
                        parseLongFlag(args, "--seed", 42L));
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
        } catch (IllegalArgumentException ex) {
            System.err.println("Invalid input: " + ex.getMessage());
            System.exit(1);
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

    private static void cmdPrice(OptionInput in) {
        PricingValidator.validateOptionInput(in);
        var res = new BlackScholesEngine().price(in);
        System.out.printf(Locale.US,
                "Black-Scholes (S=%.2f, K=%.2f, r=%.2f%%, vol=%.2f%%, T=%.2fy, q=%.2f%%): Call=$%.4f, Put=$%.4f (%.3f ms)%n",
                in.getStockPrice(), in.getStrikePrice(), in.getRiskFreeRate() * 100.0,
                in.getVolatility() * 100.0, in.getTimeToExpiration(), in.getDividendYield() * 100.0,
                res.getCallPrice(), res.getPutPrice(), res.getExecutionTimeNanos() / 1e6);
    }

    private static void cmdGreeks(OptionInput in, OptionType optionType) {
        PricingValidator.validateOptionInput(in);
        var g = new GreeksEngine().calculate(in, optionType);
        System.out.printf(Locale.US,
                "%s Greeks (S=%.2f, K=%.2f, r=%.2f%%, vol=%.2f%%, T=%.2fy, q=%.2f%%): Delta=%.4f, Gamma=%.4f, Theta/d=%.4f, Vega1%%=%.4f, Rho1%%=%.4f%n",
                optionType, in.getStockPrice(), in.getStrikePrice(), in.getRiskFreeRate() * 100.0,
                in.getVolatility() * 100.0, in.getTimeToExpiration(), in.getDividendYield() * 100.0,
                g.getDelta(), g.getGamma(), g.getThetaDaily(), g.getVegaPerPercent(), g.getRhoPerPercent());
    }

    private static void cmdMonteCarlo(OptionInput in, OptionType optionType, int paths, long seed) {
        PricingValidator.validateMonteCarloParams(in, optionType, paths);
        var mc = new MonteCarloEngine().simulate(in, optionType, paths, seed);
        System.out.printf(Locale.US,
                "Monte Carlo (%s, %,d paths, seed=%d): Price=$%.4f +/- %.4f (%.2f ms)%n",
                optionType, paths, seed, mc.getEstimatedPrice(), mc.getStandardError(), mc.getExecutionTimeNanos() / 1e6);
    }

    private static void cmdPortfolio(int size) {
        PortfolioDataset ds = PortfolioGenerator.generate(size, 42L);
        ds.validate();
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
        ds.validate();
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
        if (events <= 0) {
            throw new IllegalArgumentException("Flag --events must be positive, got: " + events);
        }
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
        OptionInput sample = new OptionInput(100.0, 100.0, 0.05, 0.20, 1.0, 0.0);
        cmdInfo();
        System.out.println();
        cmdPrice(sample);
        cmdGreeks(sample, OptionType.CALL);
        cmdMonteCarlo(sample, OptionType.CALL, 100_000, 42L);
        System.out.println();
        cmdMemoryTest(OffHeapMemoryManager.SIZE_16_MB);
        System.out.println();
        cmdPortfolio(100_000);
        System.out.println();
        cmdMarketStream(100_000);
    }

    static OptionInput parseOptionInput(String[] args) {
        double spot = parseDoubleFlag(args, "--spot", 100.0);
        double strike = parseDoubleFlag(args, "--strike", 100.0);
        double rate = parseDoubleFlag(args, "--rate", 0.05);
        double vol = parseDoubleFlag(args, "--vol", 0.20);
        double time = parseDoubleFlag(args, "--time", 1.0);
        double dividend = parseDoubleFlag(args, "--dividend", 0.0);
        OptionInput input = new OptionInput(spot, strike, rate, vol, time, dividend);
        PricingValidator.validateOptionInput(input);
        return input;
    }

    static OptionType parseOptionType(String[] args, OptionType def) {
        String raw = findFlagValue(args, "--type");
        if (raw == null) {
            return def;
        }
        String normalized = raw.trim().toUpperCase(Locale.ROOT);
        try {
            return OptionType.valueOf(normalized);
        } catch (IllegalArgumentException ex) {
            throw new IllegalArgumentException("Option type (--type) must be CALL or PUT, got: " + raw);
        }
    }

    private static String findFlagValue(String[] args, String flag) {
        for (int i = 0; i < args.length; i++) {
            if (flag.equals(args[i])) {
                if (i + 1 >= args.length) {
                    throw new IllegalArgumentException("Missing value for flag " + flag);
                }
                return args[i + 1];
            }
        }
        return null;
    }

    static double parseDoubleFlag(String[] args, String flag, double def) {
        String raw = findFlagValue(args, flag);
        if (raw == null) {
            return def;
        }
        try {
            return Double.parseDouble(raw);
        } catch (NumberFormatException ex) {
            throw new IllegalArgumentException("Flag " + flag + " must be a valid number, got: " + raw);
        }
    }

    static long parseLongFlag(String[] args, String flag, long def) {
        String raw = findFlagValue(args, flag);
        if (raw == null) {
            return def;
        }
        try {
            return Long.parseLong(raw);
        } catch (NumberFormatException ex) {
            throw new IllegalArgumentException("Flag " + flag + " must be a valid integer, got: " + raw);
        }
    }

    static int parseIntFlag(String[] args, String flag, int def) {
        String raw = findFlagValue(args, flag);
        if (raw == null) {
            return def;
        }
        try {
            return Integer.parseInt(raw);
        } catch (NumberFormatException ex) {
            throw new IllegalArgumentException("Flag " + flag + " must be a valid integer, got: " + raw);
        }
    }

    static long parseSizeFlag(String[] args, String flag, String def) {
        String raw = findFlagValue(args, flag);
        String val = (raw == null ? def : raw).trim().toUpperCase(Locale.ROOT);
        try {
            long bytes;
            if (val.endsWith("G")) {
                bytes = Long.parseLong(val.substring(0, val.length() - 1)) * 1024L * 1024L * 1024L;
            } else if (val.endsWith("M")) {
                bytes = Long.parseLong(val.substring(0, val.length() - 1)) * 1024L * 1024L;
            } else {
                bytes = Long.parseLong(val);
            }
            if (bytes <= 0) {
                throw new IllegalArgumentException("Flag " + flag + " must be positive, got: " + val);
            }
            return bytes;
        } catch (NumberFormatException ex) {
            throw new IllegalArgumentException("Flag " + flag + " must be a byte count or end with M/G, got: " + val);
        }
    }

    private static void printHelp() {
        System.out.println("PanamaMatrix V3.0 CLI");
        System.out.println("Commands: info | price | greeks | monte-carlo | portfolio --size N | benchmark --size N | memory-test --size 16M..2G | vector-test | native-test | market-stream --events N | gc-test | report | demo");
        System.out.println("Option flags (for price, greeks, monte-carlo): --spot S --strike K --rate r --vol sigma --time T --dividend q");
        System.out.println("Additional flags: --type CALL|PUT (greeks, monte-carlo) | --paths N --seed L (monte-carlo)");
    }
}
