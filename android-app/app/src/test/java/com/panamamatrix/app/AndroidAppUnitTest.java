package com.panamamatrix.app;

import com.panamamatrix.app.database.CalculationEntity;
import com.panamamatrix.app.network.ApiClient;
import com.panamamatrix.app.util.CsvExporter;
import com.panamamatrix.pricing.engine.BlackScholesEngine;
import com.panamamatrix.pricing.model.BlackScholesResult;
import com.panamamatrix.pricing.model.OptionInput;

import org.junit.Test;

import java.util.Collections;

import static org.junit.Assert.*;

public class AndroidAppUnitTest {

    @Test
    public void urlNormalizationHandlesMissingSchemeAndSlash() {
        assertEquals("http://10.0.2.2:8080/", ApiClient.normalizeUrl(""));
        assertEquals("http://192.168.1.10:8080/", ApiClient.normalizeUrl("192.168.1.10:8080"));
        assertEquals("https://api.panamamatrix.io/", ApiClient.normalizeUrl("https://api.panamamatrix.io"));
    }

    @Test
    public void csvExporterFormatsCalculationRow() {
        CalculationEntity entity = new CalculationEntity(
                "BLACK_SCHOLES", "{\"stockPrice\":100}", "{\"callPrice\":10.45}",
                "Call=$10.4506", 12000L, 1700000000000L, "LOCAL", "GUEST");
        String csv = CsvExporter.toCsv(Collections.singletonList(entity));
        assertTrue(csv.contains("BLACK_SCHOLES"));
        assertTrue(csv.contains("LOCAL"));
        assertTrue(csv.contains("Call=$10.4506"));
    }

    @Test
    public void pricingCoreAccessibleFromAndroidAppModule() {
        BlackScholesResult res = new BlackScholesEngine().price(
                new OptionInput(100.0, 100.0, 0.05, 0.20, 1.0, 0.0));
        assertEquals(10.4506, res.getCallPrice(), 1e-4);
        assertEquals(5.5735, res.getPutPrice(), 1e-4);
    }
}
