package com.panamamatrix.backend;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@TestPropertySource(properties = {
        "spring.datasource.url=jdbc:h2:mem:panamahpctest;DB_CLOSE_DELAY=-1"
})
class HpcControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void hpcStatusAndCapabilitiesReturnRealData() throws Exception {
        mockMvc.perform(get("/api/v1/hpc/status"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.engine").value("PanamaMatrix V3.0 HPC Engine"))
                .andExpect(jsonPath("$.vectorSpecies").isNotEmpty());

        mockMvc.perform(get("/api/v1/hpc/memory"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.jvmHeapMaxBytes").isNumber());
    }

    @Test
    void portfolioGreeksProcesses10kDerivatives() throws Exception {
        mockMvc.perform(post("/api/v1/hpc/portfolio/greeks")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"size\":10000,\"seed\":42,\"useOffHeap\":true}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.portfolioSize").value(10000))
                .andExpect(jsonPath("$.engineMode").value("VECTOR_OFFHEAP_SPECIES_256"));
    }

    @Test
    void unboundedPortfolioSizeIsRejected() throws Exception {
        mockMvc.perform(post("/api/v1/hpc/portfolio/greeks")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"size\":5000000,\"seed\":42,\"useOffHeap\":true}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").exists());
    }

    @Test
    void benchmarkRunRequiresAuthentication() throws Exception {
        mockMvc.perform(post("/api/v1/hpc/benchmark/run")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"size\":10000}"))
                .andExpect(status().isForbidden());
    }
}
