package com.panamamatrix.backend.controller;

import com.panamamatrix.backend.dto.PricingDtos.CapabilitiesResponse;
import com.panamamatrix.backend.dto.PricingDtos.GreeksRequest;
import com.panamamatrix.backend.dto.PricingDtos.HealthResponse;
import com.panamamatrix.backend.dto.PricingDtos.MonteCarloRequest;
import com.panamamatrix.backend.dto.PricingDtos.OptionRequest;
import com.panamamatrix.backend.dto.PricingDtos.ServerMonteCarloResponse;
import com.panamamatrix.backend.service.OffHeapMonteCarloService;
import com.panamamatrix.pricing.engine.BlackScholesEngine;
import com.panamamatrix.pricing.engine.GreeksEngine;
import com.panamamatrix.pricing.engine.MonteCarloEngine;
import com.panamamatrix.pricing.model.BlackScholesResult;
import com.panamamatrix.pricing.model.GreeksResult;
import com.panamamatrix.pricing.model.MonteCarloResult;
import com.panamamatrix.pricing.model.OptionInput;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/v1")
@CrossOrigin(origins = "*")
public class PricingController {

    private final BlackScholesEngine blackScholesEngine = new BlackScholesEngine();
    private final GreeksEngine greeksEngine = new GreeksEngine();
    private final MonteCarloEngine monteCarloEngine = new MonteCarloEngine();
    private final OffHeapMonteCarloService offHeapService;

    public PricingController(OffHeapMonteCarloService offHeapService) {
        this.offHeapService = offHeapService;
    }

    @GetMapping("/system/health")
    public HealthResponse health() {
        return new HealthResponse("UP", "PanamaMatrix Quantitative Pricing Backend", System.currentTimeMillis());
    }

    @GetMapping("/system/capabilities")
    public CapabilitiesResponse capabilities() {
        return offHeapService.inspectCapabilities();
    }

    @PostMapping("/pricing/black-scholes")
    public BlackScholesResult calculateBlackScholes(@RequestBody OptionRequest req) {
        return blackScholesEngine.price(toOptionInput(req));
    }

    @PostMapping("/pricing/greeks")
    public GreeksResult calculateGreeks(@RequestBody GreeksRequest req) {
        return greeksEngine.calculate(toOptionInput(req), req.optionType);
    }

    @PostMapping("/pricing/monte-carlo")
    public ServerMonteCarloResponse calculateMonteCarlo(@RequestBody MonteCarloRequest req) {
        OptionInput input = toOptionInput(req);
        if (req.useOffHeapBuffer) {
            return offHeapService.simulateOffHeap(input, req.optionType, req.numPaths, req.seed);
        }
        MonteCarloResult res = monteCarloEngine.simulate(input, req.optionType, req.numPaths, req.seed);
        ServerMonteCarloResponse out = new ServerMonteCarloResponse();
        out.optionType = res.getOptionType();
        out.estimatedPrice = res.getEstimatedPrice();
        out.standardError = res.getStandardError();
        out.confidenceIntervalLow = res.getConfidenceIntervalLow();
        out.confidenceIntervalHigh = res.getConfidenceIntervalHigh();
        out.completedPaths = res.getCompletedPaths();
        out.seed = res.getSeed();
        out.executionTimeNanos = res.getExecutionTimeNanos();
        out.executionEngine = "SERVER_STANDARD_HEAP";
        out.offHeapBytesAllocated = 0L;
        return out;
    }

    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<Map<String, String>> handleValidationError(IllegalArgumentException ex) {
        return ResponseEntity.badRequest().body(Map.of("error", ex.getMessage()));
    }

    private OptionInput toOptionInput(OptionRequest req) {
        if (req == null) {
            throw new IllegalArgumentException("Option request payload must not be null.");
        }
        return new OptionInput(
                req.stockPrice,
                req.strikePrice,
                req.riskFreeRate,
                req.volatility,
                req.timeToExpiration,
                req.dividendYield
        );
    }
}
