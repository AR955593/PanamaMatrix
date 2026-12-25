package com.panamamatrix.app;

import com.panamamatrix.app.database.CalculationEntity;
import com.panamamatrix.app.network.ApiClient;
import com.panamamatrix.app.util.CsvExporter;
import com.panamamatrix.app.util.CurrencyManager;
import com.panamamatrix.pricing.engine.BlackScholesEngine;
import com.panamamatrix.pricing.model.BlackScholesResult;
import com.panamamatrix.pricing.model.OptionInput;

import org.junit.Test;

import java.util.Collections;
import java.util.Locale;

import static org.junit.Assert.*;

public class AndroidAppUnitTest {

    @Test
    public void urlNormalizationHandlesMissingSchemeAndSlash() {
        assertEquals("http://10.0.2.2:8080/", ApiClient.normalizeUrl(""));
        assertEquals("http://192.168.1.10:8080/", ApiClient.normalizeUrl("192.168.1.10:8080"));
        assertEquals("https://api.panamamatrix.io/", ApiClient.normalizeUrl("https://api.panamamatrix.io"));
    }

    @Test
    public void csvExporterIncludesCurrencyAndPrecision() {
        CalculationEntity entity = new CalculationEntity(
                "BLACK_SCHOLES", "{\"stockPrice\":100}", "{\"callPrice\":10.45}",
                "Call=₹10.4506", 12000L, 1700000000000L, "LOCAL", "GUEST", "INR", 4);
        String csv = CsvExporter.toCsv(Collections.singletonList(entity));
        assertTrue(csv.contains("BLACK_SCHOLES"));
        assertTrue(csv.contains("INR"));
        assertTrue(csv.contains(",4,"));
        assertTrue(csv.contains("Call=₹10.4506"));
    }

    @Test
    public void pricingCoreInvarianceAcrossDenominations() {
        BlackScholesEngine engine = new BlackScholesEngine();
        BlackScholesResult res = engine.price(new OptionInput(100.0, 100.0, 0.05, 0.20, 1.0, 0.0));
        assertEquals(10.4506, res.getCallPrice(), 1e-4);
        assertEquals(5.5735, res.getPutPrice(), 1e-4);

        // Formatting in INR, USD, or JPY never alters underlying mathematical value
        String inr = CurrencyManager.formatAnalytical(res.getCallPrice(), "INR", 4, true);
        String usd = CurrencyManager.formatAnalytical(res.getCallPrice(), "USD", 4, false);
        String jpy = CurrencyManager.formatOrdinary(1045.0, "JPY", false);
        assertTrue(inr.contains("10.4506"));
        assertTrue(usd.contains("10.4506"));
        assertFalse(jpy.contains(".00"));
    }

    @Test
    public void isoCurrencyValidationAndLocaleSuggestion() {
        assertTrue(CurrencyManager.isValidIsoCurrency("INR"));
        assertTrue(CurrencyManager.isValidIsoCurrency("USD"));
        assertTrue(CurrencyManager.isValidIsoCurrency("JPY"));
        assertFalse(CurrencyManager.isValidIsoCurrency("XYZ123"));
        assertEquals("INR", CurrencyManager.suggestInitialCurrency(new Locale("en", "IN")));
        assertEquals("USD", CurrencyManager.suggestInitialCurrency(Locale.US));
    }

    @Test
    public void indianGroupingFormatsLakhsCorrectly() {
        String formatted = CurrencyManager.formatAnalytical(1234567.89, "INR", 2, true);
        assertTrue(formatted.contains("12,34,567.89"));
    }
}
