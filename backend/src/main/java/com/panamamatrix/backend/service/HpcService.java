package com.panamamatrix.backend.service;

import com.panamamatrix.hpc.memory.MemoryStatistics;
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
import com.panamamatrix.pricing.model.OptionType;
import org.springframework.stereotype.Service;

import java.lang.management.GarbageCollectorMXBean;
import java.lang.management.ManagementFactory;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.*;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicBoolean;

@Service
public class HpcService {

    public static final int MAX_PORTFOLIO_SIZE = 100_000;
    public static final int MAX_DISRUPTOR_EVENTS = 250_000;

    private final ExecutorService hpcExecutor = Executors.newFixedThreadPool(2);
    private final AtomicBoolean benchmarkRunning = new AtomicBoolean(false);
    private volatile Map<String, Object> lastLiveBenchmark = null;

    public Map<String, Object> getStatus() {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("engine", "PanamaMatrix V3.0 HPC Engine");
        m.put("javaVersion", System.getProperty("java.version"));
        m.put("osArch", System.getProperty("os.arch"));
        m.put("cpuCores", Runtime.getRuntime().availableProcessors());
        m.put("vectorSpecies", VectorCapabilities.inspect().float256Name());
        m.put("nativeLibraryAvailable", NativeMathLibrary.isAvailable());
        m.put("benchmarkRunning", benchmarkRunning.get());
        return m;
    }

    public Map<String, Object> getGcInfo() {
        List<Map<String, Object>> gcs = new ArrayList<>();
        for (GarbageCollectorMXBean gc : ManagementFactory.getGarbageCollectorMXBeans()) {
            gcs.add(Map.of(
                    "name", gc.getName(),
                    "collectionCount", gc.getCollectionCount(),
                    "collectionTimeMs", gc.getCollectionTime()
            ));
        }
        return Map.of("collectors", gcs, "timestampEpochMs", System.currentTimeMillis());
    }

    public PortfolioRiskSummary runPortfolioGreeks(int size, long seed, boolean useOffHeap) throws Exception {
        if (size < 1 || size > MAX_PORTFOLIO_SIZE) {
            throw new IllegalArgumentException("Portfolio size must be between 1 and " + MAX_PORTFOLIO_SIZE);
        }
        Future<PortfolioRiskSummary> future = hpcExecutor.submit(() -> {
            PortfolioDataset ds = PortfolioGenerator.generate(size, seed);
            if (useOffHeap) {
                try (OffHeapPortfolio p = new OffHeapPortfolio(size, false)) {
                    p.loadFromArrays(ds.spotsF, ds.strikesF, ds.ratesF, ds.volsF, ds.timesF,
                            ds.dividendsF, ds.isPut, ds.quantitiesF, ds.multipliersF);
                    return VectorGreeksEngine.calculateGreeksOffHeap256(p);
                }
            }
            float[] pArr = new float[size], dArr = new float[size], gArr = new float[size];
            float[] vArr = new float[size], tArr = new float[size], rArr = new float[size];
            return VectorGreeksEngine.calculateGreeksHeap256(ds, pArr, dArr, gArr, vArr, tArr, rArr);
        });
        return future.get(20, TimeUnit.SECONDS);
    }

    public Map<String, Object> runPortfolioPricing(int size, long seed) throws Exception {
        if (size < 1 || size > MAX_PORTFOLIO_SIZE) {
            throw new IllegalArgumentException("Portfolio size must be between 1 and " + MAX_PORTFOLIO_SIZE);
        }
        return hpcExecutor.submit(() -> {
            PortfolioDataset ds = PortfolioGenerator.generate(size, seed);
            float[] out = new float[size];
            long t0 = System.nanoTime();
            VectorBlackScholesEngine.priceHeapFloat256(ds, out);
            long elapsed = System.nanoTime() - t0;
            double totalVal = 0.0;
            for (int i = 0; i < size; i++) {
                totalVal += out[i] * ds.quantitiesF[i] * ds.multipliersF[i];
            }
            Map<String, Object> res = new LinkedHashMap<>();
            res.put("portfolioSize", size);
            res.put("engineMode", "VECTOR_HEAP_SPECIES_256");
            res.put("totalMarketValue", totalVal);
            res.put("executionTimeNanos", elapsed);
            res.put("derivativesPerSec", elapsed > 0 ? (size * 1e9) / elapsed : 0.0);
            return res;
        }).get(20, TimeUnit.SECONDS);
    }

    public Map<String, Object> runVectorMonteCarlo(int paths, long seed, OptionType type) throws Exception {
        if (paths < 1 || paths > 1_000_000) {
            throw new IllegalArgumentException("Paths must be between 1 and 1,000,000");
        }
        return hpcExecutor.submit(() -> {
            long t0 = System.nanoTime();
            float[] normals = VectorMonteCarloEngine.generateNormals(paths, seed);
            double price = VectorMonteCarloEngine.simulateWithNormals(
                    100f, 100f, 0.05f, 0.20f, 1.0f, 0.0f, type, normals);
            long elapsed = System.nanoTime() - t0;
            return Map.<String, Object>of(
                    "engineMode", "VECTOR_MC_SPECIES_256",
                    "optionType", type.name(),
                    "paths", paths,
                    "estimatedPrice", price,
                    "executionTimeNanos", elapsed
            );
        }).get(20, TimeUnit.SECONDS);
    }

    public MarketDataStatistics runMarketStream(int events) throws Exception {
        if (events < 100 || events > MAX_DISRUPTOR_EVENTS) {
            throw new IllegalArgumentException("Events must be between 100 and " + MAX_DISRUPTOR_EVENTS);
        }
        return hpcExecutor.submit(() -> {
            try (MarketDataPipeline pipeline = new MarketDataPipeline(2048, 128, true)) {
                return pipeline.runSimulation(events, true);
            }
        }).get(20, TimeUnit.SECONDS);
    }

    public Map<String, Object> runBoundedBenchmark(int size) {
        if (size < 1000 || size > MAX_PORTFOLIO_SIZE) {
            throw new IllegalArgumentException("Benchmark size must be between 1,000 and " + MAX_PORTFOLIO_SIZE);
        }
        if (!benchmarkRunning.compareAndSet(false, true)) {
            return Map.of("status", "ALREADY_RUNNING", "message", "A benchmark job is already in progress.");
        }
        hpcExecutor.submit(() -> {
            try {
                PortfolioDataset ds = PortfolioGenerator.generate(size, 42L);
                float[] out = new float[size];
                for (int w = 0; w < 2; w++) {
                    ScalarPortfolioEngine.priceHeapFloat(ds, out);
                    VectorBlackScholesEngine.priceHeapFloat256(ds, out);
                }
                long t0 = System.nanoTime();
                ScalarPortfolioEngine.priceHeapFloat(ds, out);
                long scalarHeapNs = System.nanoTime() - t0;

                long t1 = System.nanoTime();
                VectorBlackScholesEngine.priceHeapFloat256(ds, out);
                long vectorHeapNs = System.nanoTime() - t1;

                long scalarOffNs, vectorOffNs;
                try (OffHeapPortfolio off = new OffHeapPortfolio(size, false)) {
                    off.loadFromArrays(ds.spotsF, ds.strikesF, ds.ratesF, ds.volsF, ds.timesF,
                            ds.dividendsF, ds.isPut, ds.quantitiesF, ds.multipliersF);
                    long t2 = System.nanoTime();
                    ScalarPortfolioEngine.priceOffHeapFloat(off);
                    scalarOffNs = System.nanoTime() - t2;

                    long t3 = System.nanoTime();
                    VectorBlackScholesEngine.priceOffHeapFloat256(off);
                    vectorOffNs = System.nanoTime() - t3;
                }

                Map<String, Object> report = new LinkedHashMap<>();
                report.put("source", "LIVE_BOUNDED_BENCHMARK");
                report.put("portfolioSize", size);
                report.put("scalarHeapMs", scalarHeapNs / 1e6);
                report.put("scalarOffHeapMs", scalarOffNs / 1e6);
                report.put("vectorHeapMs", vectorHeapNs / 1e6);
                report.put("vectorOffHeapMs", vectorOffNs / 1e6);
                report.put("speedupVectorHeap", vectorHeapNs > 0 ? (double) scalarHeapNs / vectorHeapNs : 0.0);
                report.put("speedupVectorOffHeap", vectorOffNs > 0 ? (double) scalarHeapNs / vectorOffNs : 0.0);
                report.put("timestampEpochMs", System.currentTimeMillis());
                lastLiveBenchmark = report;
            } finally {
                benchmarkRunning.set(false);
            }
        });
        return Map.of("status", "STARTED", "portfolioSize", size);
    }

    public Map<String, Object> getBenchmarkResults() {
        Map<String, Object> resp = new LinkedHashMap<>();
        resp.put("benchmarkRunning", benchmarkRunning.get());
        resp.put("liveResult", lastLiveBenchmark);
        try {
            Path p = Path.of("reports", "benchmark-results.json");
            if (!Files.exists(p)) p = Path.of("..", "reports", "benchmark-results.json");
            if (Files.exists(p)) {
                resp.put("recordedJmhReportJson", Files.readString(p));
            }
        } catch (Exception ignored) {}
        return resp;
    }

    public MemoryStatistics.Snapshot getMemoryStats() {
        return MemoryStatistics.capture();
    }
}
