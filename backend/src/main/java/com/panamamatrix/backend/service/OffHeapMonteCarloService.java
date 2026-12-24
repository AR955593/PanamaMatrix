package com.panamamatrix.backend.service;

import com.panamamatrix.backend.dto.PricingDtos.CapabilitiesResponse;
import com.panamamatrix.backend.dto.PricingDtos.ServerMonteCarloResponse;
import com.panamamatrix.pricing.model.OptionInput;
import com.panamamatrix.pricing.model.OptionType;
import com.panamamatrix.pricing.validation.PricingValidator;
import org.springframework.stereotype.Service;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.util.Random;

/**
 * Desktop/Server off-heap quantitative pricing service using direct native ByteBuffer
 * and runtime capability detection for Project Panama FFM and Java Vector API.
 */
@Service
public class OffHeapMonteCarloService {

    public CapabilitiesResponse inspectCapabilities() {
        CapabilitiesResponse res = new CapabilitiesResponse();
        res.javaVersion = System.getProperty("java.version", "unknown");
        res.jvmName = System.getProperty("java.vm.name", "unknown");
        res.osArch = System.getProperty("os.arch", "unknown");
        res.availableProcessors = Runtime.getRuntime().availableProcessors();
        res.directOffHeapBufferSupported = true;
        res.panamaFfmAvailable = isClassPresent("java.lang.foreign.Arena");
        res.vectorApiAvailable = isClassPresent("jdk.incubator.vector.DoubleVector");
        res.notes = "Direct off-heap ByteBuffer is active on JVM. Panama FFM requires JDK 22+ (or incubator/preview); Vector API requires --add-modules jdk.incubator.vector.";
        return res;
    }

    public ServerMonteCarloResponse simulateOffHeap(
            OptionInput input,
            OptionType optionType,
            int numPaths,
            long seed) {
        PricingValidator.validateMonteCarloParams(input, optionType, numPaths);
        long startNanos = System.nanoTime();

        double s = input.getStockPrice();
        double k = input.getStrikePrice();
        double r = input.getRiskFreeRate();
        double sigma = input.getVolatility();
        double t = input.getTimeToExpiration();
        double q = input.getDividendYield();

        double drift = (r - q - 0.5 * sigma * sigma) * t;
        double volSqrtT = sigma * Math.sqrt(t);
        double discount = Math.exp(-r * t);

        long bytesNeeded = (long) numPaths * Double.BYTES;
        // Cap direct buffer allocation to 16 MB per request (2,000,000 paths * 8 bytes)
        ByteBuffer directBuffer = ByteBuffer.allocateDirect((int) bytesNeeded)
                .order(ByteOrder.nativeOrder());

        Random random = new Random(seed);
        for (int i = 0; i < numPaths; i++) {
            double z = random.nextGaussian();
            double st = s * Math.exp(drift + volSqrtT * z);
            double payoff = (optionType == OptionType.CALL)
                    ? Math.max(st - k, 0.0)
                    : Math.max(k - st, 0.0);
            directBuffer.putDouble(i * Double.BYTES, discount * payoff);
        }

        double mean = 0.0;
        double m2 = 0.0;
        for (int i = 0; i < numPaths; i++) {
            double val = directBuffer.getDouble(i * Double.BYTES);
            int n = i + 1;
            double delta = val - mean;
            mean += delta / n;
            m2 += delta * (val - mean);
        }

        double variance = (numPaths > 1) ? (m2 / (numPaths - 1)) : 0.0;
        double stdError = Math.sqrt(variance / numPaths);
        double margin95 = 1.959963984540054 * stdError;
        long elapsedNanos = System.nanoTime() - startNanos;

        ServerMonteCarloResponse response = new ServerMonteCarloResponse();
        response.optionType = optionType;
        response.estimatedPrice = mean;
        response.standardError = stdError;
        response.confidenceIntervalLow = mean - margin95;
        response.confidenceIntervalHigh = mean + margin95;
        response.completedPaths = numPaths;
        response.seed = seed;
        response.executionTimeNanos = elapsedNanos;
        response.executionEngine = "SERVER_DIRECT_OFF_HEAP_BUFFER";
        response.offHeapBytesAllocated = bytesNeeded;
        return response;
    }

    private boolean isClassPresent(String className) {
        try {
            Class.forName(className, false, getClass().getClassLoader());
            return true;
        } catch (ClassNotFoundException | LinkageError e) {
            return false;
        }
    }
}
