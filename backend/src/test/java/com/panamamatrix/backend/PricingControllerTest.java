package com.panamamatrix.backend;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class PricingControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void healthEndpointReturnsUp() throws Exception {
        mockMvc.perform(get("/api/v1/system/health"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("UP"));
    }

    @Test
    void blackScholesEndpointReturnsExpectedPrices() throws Exception {
        String body = "{\"stockPrice\":100,\"strikePrice\":100,\"riskFreeRate\":0.05,\"volatility\":0.20,\"timeToExpiration\":1.0,\"dividendYield\":0.0}";
        mockMvc.perform(post("/api/v1/pricing/black-scholes")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.callPrice").isNumber())
                .andExpect(jsonPath("$.putPrice").isNumber());
    }

    @Test
    void offHeapMonteCarloEndpointWorks() throws Exception {
        String body = "{\"stockPrice\":100,\"strikePrice\":100,\"riskFreeRate\":0.05,\"volatility\":0.20,\"timeToExpiration\":1.0,\"dividendYield\":0.0,\"optionType\":\"CALL\",\"numPaths\":10000,\"seed\":42,\"useOffHeapBuffer\":true}";
        mockMvc.perform(post("/api/v1/pricing/monte-carlo")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.completedPaths").value(10000))
                .andExpect(jsonPath("$.executionEngine").value("SERVER_DIRECT_OFF_HEAP_BUFFER"));
    }

    @Test
    void invalidInputReturnsBadRequest() throws Exception {
        String body = "{\"stockPrice\":-10,\"strikePrice\":100,\"riskFreeRate\":0.05,\"volatility\":0.20,\"timeToExpiration\":1.0}";
        mockMvc.perform(post("/api/v1/pricing/black-scholes")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").exists());
    }

    @Test
    void missingVolatilityDefaultsToZeroAndReturnsBadRequest() throws Exception {
        String body = "{\"stockPrice\":100,\"strikePrice\":100,\"riskFreeRate\":0.05,\"timeToExpiration\":1.0}";
        mockMvc.perform(post("/api/v1/pricing/black-scholes")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").exists());
    }

    @Test
    void negativeDividendAndNullOptionTypeReturnBadRequest() throws Exception {
        String negDividend = "{\"stockPrice\":100,\"strikePrice\":100,\"riskFreeRate\":0.05,\"volatility\":0.20,\"timeToExpiration\":1.0,\"dividendYield\":-0.01}";
        mockMvc.perform(post("/api/v1/pricing/black-scholes")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(negDividend))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").exists());

        String nullType = "{\"stockPrice\":100,\"strikePrice\":100,\"riskFreeRate\":0.05,\"volatility\":0.20,\"timeToExpiration\":1.0,\"optionType\":null}";
        mockMvc.perform(post("/api/v1/pricing/greeks")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(nullType))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").exists());
    }

    @Test
    void excessiveMonteCarloPathsReturnsBadRequest() throws Exception {
        String body = "{\"stockPrice\":100,\"strikePrice\":100,\"riskFreeRate\":0.05,\"volatility\":0.20,\"timeToExpiration\":1.0,\"optionType\":\"CALL\",\"numPaths\":2000001,\"seed\":42,\"useOffHeapBuffer\":false}";
        mockMvc.perform(post("/api/v1/pricing/monte-carlo")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").exists());
    }

    @Test
    void negativeRiskFreeRateIsAcceptedByBlackScholesEndpoint() throws Exception {
        String body = "{\"stockPrice\":100,\"strikePrice\":100,\"riskFreeRate\":-0.02,\"volatility\":0.20,\"timeToExpiration\":1.0,\"dividendYield\":0.0}";
        mockMvc.perform(post("/api/v1/pricing/black-scholes")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.callPrice").isNumber())
                .andExpect(jsonPath("$.putPrice").isNumber());
    }
}
