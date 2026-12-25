package com.panamamatrix.backend.controller;

import com.panamamatrix.backend.service.HpcService;
import com.panamamatrix.hpc.memory.MemoryStatistics;
import com.panamamatrix.hpc.scalar.PortfolioRiskSummary;
import com.panamamatrix.hpc.simd.VectorCapabilities;
import com.panamamatrix.marketdata.MarketDataStatistics;
import com.panamamatrix.nativeinterop.NativeMathLibrary;
import com.panamamatrix.pricing.model.OptionType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/v1/hpc")
@CrossOrigin(origins = "*")
public class HpcController {

    public static class PortfolioRequest {
        public int size = 10_000;
        public long seed = 42L;
        public boolean useOffHeap = true;
    }

    public static class HpcMonteCarloRequest {
        public int paths = 100_000;
        public long seed = 42L;
        public OptionType optionType = OptionType.CALL;
    }

    public static class BenchmarkRunRequest {
        public int size = 100_000;
    }

    private final HpcService hpcService;

    public HpcController(HpcService hpcService) {
        this.hpcService = hpcService;
    }

    @GetMapping("/status")
    public Map<String, Object> status() {
        return hpcService.getStatus();
    }

    @GetMapping("/capabilities")
    public Map<String, Object> capabilities() {
        return Map.of(
                "vector", VectorCapabilities.inspect(),
                "native", NativeMathLibrary.status(),
                "gc", hpcService.getGcInfo()
        );
    }

    @GetMapping("/memory")
    public MemoryStatistics.Snapshot memory() {
        return hpcService.getMemoryStats();
    }

    @GetMapping("/vector")
    public VectorCapabilities.Report vector() {
        return VectorCapabilities.inspect();
    }

    @GetMapping("/native")
    public NativeMathLibrary.Status nativeStatus() {
        return NativeMathLibrary.status();
    }

    @GetMapping("/gc")
    public Map<String, Object> gc() {
        return hpcService.getGcInfo();
    }

    @GetMapping("/benchmark/results")
    public Map<String, Object> benchmarkResults() {
        return hpcService.getBenchmarkResults();
    }

    @PostMapping("/portfolio/price")
    public Map<String, Object> pricePortfolio(@RequestBody(required = false) PortfolioRequest req) throws Exception {
        PortfolioRequest r = req != null ? req : new PortfolioRequest();
        return hpcService.runPortfolioPricing(r.size, r.seed);
    }

    @PostMapping("/portfolio/greeks")
    public PortfolioRiskSummary portfolioGreeks(@RequestBody(required = false) PortfolioRequest req) throws Exception {
        PortfolioRequest r = req != null ? req : new PortfolioRequest();
        return hpcService.runPortfolioGreeks(r.size, r.seed, r.useOffHeap);
    }

    @PostMapping("/monte-carlo")
    public Map<String, Object> monteCarlo(@RequestBody(required = false) HpcMonteCarloRequest req) throws Exception {
        HpcMonteCarloRequest r = req != null ? req : new HpcMonteCarloRequest();
        return hpcService.runVectorMonteCarlo(r.paths, r.seed, r.optionType);
    }

    @PostMapping("/market-stream/run")
    public MarketDataStatistics marketStream(@RequestParam(defaultValue = "50000") int events) throws Exception {
        return hpcService.runMarketStream(events);
    }

    @PostMapping("/benchmark/run")
    public Map<String, Object> runBenchmark(@RequestBody(required = false) BenchmarkRunRequest req) {
        BenchmarkRunRequest r = req != null ? req : new BenchmarkRunRequest();
        return hpcService.runBoundedBenchmark(r.size);
    }

    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<Map<String, String>> handleBadArg(IllegalArgumentException ex) {
        return ResponseEntity.badRequest().body(Map.of("error", ex.getMessage()));
    }
}
