package com.panamamatrix.benchmarks;

import org.openjdk.jmh.results.RunResult;
import org.openjdk.jmh.runner.Runner;
import org.openjdk.jmh.runner.options.Options;
import org.openjdk.jmh.runner.options.OptionsBuilder;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.util.*;

/**
 * Executes OpenJDK JMH benchmarks and exports real measured results to JSON, CSV, and Markdown.
 */
public final class BenchmarkRunner {

    public static void main(String[] args) throws Exception {
        int warmup = 2;
        int measure = 3;
        int forks = 1;
        String portfolioSize = "100000";

        for (String arg : args) {
            if ("--quick".equals(arg)) {
                warmup = 1;
                measure = 2;
            } else if (arg.startsWith("--size=")) {
                portfolioSize = arg.substring("--size=".length());
            }
        }

        Options opt = new OptionsBuilder()
                .include(PricingBenchmarks.class.getSimpleName())
                .param("portfolioSize", portfolioSize)
                .warmupIterations(warmup)
                .measurementIterations(measure)
                .forks(forks)
                .jvmArgs("--add-modules", "jdk.incubator.vector", "--enable-native-access=ALL-UNNAMED")
                .build();

        Collection<RunResult> results = new Runner(opt).run();
        exportReports(results, portfolioSize, warmup, measure, forks);
    }

    private static void exportReports(
            Collection<RunResult> results,
            String portfolioSize,
            int warmup, int measure, int forks) throws IOException {
        Path reportsDir = Path.of("reports");
        if (!Files.exists(reportsDir) && Files.exists(Path.of("..", "reports"))) {
            reportsDir = Path.of("..", "reports");
        }
        Files.createDirectories(reportsDir);

        Map<String, Double> scoresMs = new LinkedHashMap<>();
        StringBuilder csv = new StringBuilder("Benchmark,PortfolioSize,ScoreMs,ErrorMs,DerivativesPerSec\n");
        StringBuilder jsonItems = new StringBuilder();
        int sizeInt = Integer.parseInt(portfolioSize);

        for (RunResult rr : results) {
            String name = rr.getPrimaryResult().getLabel();
            double scoreMs = rr.getPrimaryResult().getScore();
            double errMs = rr.getPrimaryResult().getScoreError();
            double derivPerSec = scoreMs > 0 ? (sizeInt * 1000.0) / scoreMs : 0.0;
            scoresMs.put(name, scoreMs);

            csv.append(String.format(Locale.US, "%s,%s,%.4f,%.4f,%.2f\n",
                    name, portfolioSize, scoreMs, errMs, derivPerSec));

            if (!jsonItems.isEmpty()) jsonItems.append(",\n");
            jsonItems.append(String.format(Locale.US,
                    "    {\"benchmark\":\"%s\",\"scoreMs\":%.4f,\"errorMs\":%.4f,\"derivativesPerSec\":%.2f}",
                    name, scoreMs, errMs, derivPerSec));
        }

        double scalarBs = scoresMs.getOrDefault("scalarHeapBlackScholes", 0.0);
        double vecBs = scoresMs.getOrDefault("vectorHeapBlackScholes256", 0.0);
        double vecOffBs = scoresMs.getOrDefault("vectorOffHeapBlackScholes256", 0.0);
        double scalarGreeks = scoresMs.getOrDefault("scalarHeapGreeks", 0.0);
        double vecGreeks = scoresMs.getOrDefault("vectorHeapGreeks256", 0.0);

        double bsSpeedup = vecBs > 0 ? scalarBs / vecBs : 0.0;
        double bsOffSpeedup = vecOffBs > 0 ? scalarBs / vecOffBs : 0.0;
        double greeksSpeedup = vecGreeks > 0 ? scalarGreeks / vecGreeks : 0.0;

        String json = String.format(Locale.US,
                "{\n  \"timestamp\":\"%s\",\n  \"javaVersion\":\"%s\",\n  \"os\":\"%s\",\n  \"portfolioSize\":%s,\n  \"warmup\":%d,\n  \"measurement\":%d,\n  \"forks\":%d,\n  \"speedups\":{\"vectorHeapBs\":%.2f,\"vectorOffHeapBs\":%.2f,\"vectorGreeks\":%.2f},\n  \"results\":[\n%s\n  ]\n}\n",
                Instant.now().toString(),
                System.getProperty("java.version"),
                System.getProperty("os.name"),
                portfolioSize, warmup, measure, forks,
                bsSpeedup, bsOffSpeedup, greeksSpeedup, jsonItems);

        Files.writeString(reportsDir.resolve("benchmark-results.csv"), csv.toString());
        Files.writeString(reportsDir.resolve("benchmark-results.json"), json);

        StringBuilder md = new StringBuilder();
        md.append("# PanamaMatrix JMH Performance Report\n\n");
        md.append("- **Timestamp:** ").append(Instant.now()).append("\n");
        md.append("- **JDK Version:** ").append(System.getProperty("java.version")).append("\n");
        md.append("- **OS / Arch:** ").append(System.getProperty("os.name")).append(" / ").append(System.getProperty("os.arch")).append("\n");
        md.append("- **Portfolio Size:** ").append(portfolioSize).append(" derivatives (float32 vs float32 fair comparison)\n");
        md.append("- **JMH Config:** warmup=").append(warmup).append(", measurement=").append(measure).append(", forks=").append(forks).append("\n\n");
        md.append("| Benchmark | Avg Latency (ms) | Error (± ms) | Throughput (deriv/sec) |\n");
        md.append("| :--- | ---: | ---: | ---: |\n");
        for (RunResult rr : results) {
            double s = rr.getPrimaryResult().getScore();
            double e = rr.getPrimaryResult().getScoreError();
            double tput = s > 0 ? (sizeInt * 1000.0) / s : 0.0;
            md.append(String.format(Locale.US, "| `%s` | %.4f | %.4f | %,.0f |\n",
                    rr.getPrimaryResult().getLabel(), s, e, tput));
        }
        md.append(String.format(Locale.US, "\n## Measured Speedups (Scalar / Optimized)\n- **Vector Heap BS:** %.2fx\n- **Vector Off-Heap BS:** %.2fx\n- **Vector Greeks:** %.2fx\n",
                bsSpeedup, bsOffSpeedup, greeksSpeedup));
        Files.writeString(reportsDir.resolve("performance-report.md"), md.toString());
    }
}
