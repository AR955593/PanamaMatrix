package com.panamamatrix.cli;

import com.panamamatrix.pricing.model.OptionInput;
import com.panamamatrix.pricing.model.OptionType;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Unit tests for CLI input parsing, type conversion, and validation helpers in
 * {@link PanamaMatrixCli}.
 */
class PanamaMatrixCliInputTest {

    @Test
    void parseOptionInputUsesDefaultsWhenNoFlagsGiven() {
        OptionInput input = PanamaMatrixCli.parseOptionInput(new String[]{"price"});
        assertEquals(100.0, input.getStockPrice(), 0.0);
        assertEquals(100.0, input.getStrikePrice(), 0.0);
        assertEquals(0.05, input.getRiskFreeRate(), 0.0);
        assertEquals(0.20, input.getVolatility(), 0.0);
        assertEquals(1.0, input.getTimeToExpiration(), 0.0);
        assertEquals(0.0, input.getDividendYield(), 0.0);
    }

    @Test
    void parseOptionInputParsesAllCustomFlagsAndNegativeRate() {
        String[] args = {
                "price", "--spot", "125.5", "--strike", "110",
                "--rate", "-0.01", "--vol", "0.32",
                "--time", "0.5", "--dividend", "0.02"
        };
        OptionInput input = PanamaMatrixCli.parseOptionInput(args);
        assertEquals(125.5, input.getStockPrice(), 1e-12);
        assertEquals(110.0, input.getStrikePrice(), 1e-12);
        assertEquals(-0.01, input.getRiskFreeRate(), 1e-12);
        assertEquals(0.32, input.getVolatility(), 1e-12);
        assertEquals(0.5, input.getTimeToExpiration(), 1e-12);
        assertEquals(0.02, input.getDividendYield(), 1e-12);
    }

    @Test
    void parseOptionInputRejectsInvalidFinancialValues() {
        assertThrows(IllegalArgumentException.class, () ->
                PanamaMatrixCli.parseOptionInput(new String[]{"price", "--spot", "-5"}));
        assertThrows(IllegalArgumentException.class, () ->
                PanamaMatrixCli.parseOptionInput(new String[]{"price", "--vol", "0"}));
        assertThrows(IllegalArgumentException.class, () ->
                PanamaMatrixCli.parseOptionInput(new String[]{"price", "--time", "NaN"}));
        assertThrows(IllegalArgumentException.class, () ->
                PanamaMatrixCli.parseOptionInput(new String[]{"price", "--dividend", "-0.02"}));
    }

    @Test
    void parseOptionTypeIsCaseInsensitiveAndRejectsUnknownTypes() {
        assertEquals(OptionType.CALL, PanamaMatrixCli.parseOptionType(new String[]{"greeks"}, OptionType.CALL));
        assertEquals(OptionType.PUT, PanamaMatrixCli.parseOptionType(new String[]{"greeks", "--type", "put"}, OptionType.CALL));
        assertEquals(OptionType.CALL, PanamaMatrixCli.parseOptionType(new String[]{"greeks", "--type", "Call"}, OptionType.PUT));

        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class, () ->
                PanamaMatrixCli.parseOptionType(new String[]{"greeks", "--type", "STRADDLE"}, OptionType.CALL));
        assertTrue(ex.getMessage().contains("CALL or PUT"));
    }

    @Test
    void missingAndMalformedNumericFlagsThrowClearMessages() {
        assertTrue(assertThrows(IllegalArgumentException.class, () ->
                PanamaMatrixCli.parseDoubleFlag(new String[]{"price", "--spot"}, "--spot", 100.0))
                .getMessage().contains("Missing value"));

        assertTrue(assertThrows(IllegalArgumentException.class, () ->
                PanamaMatrixCli.parseDoubleFlag(new String[]{"price", "--vol", "abc"}, "--vol", 0.2))
                .getMessage().contains("valid number"));

        assertTrue(assertThrows(IllegalArgumentException.class, () ->
                PanamaMatrixCli.parseIntFlag(new String[]{"monte-carlo", "--paths", "10.5"}, "--paths", 1000))
                .getMessage().contains("valid integer"));

        assertTrue(assertThrows(IllegalArgumentException.class, () ->
                PanamaMatrixCli.parseLongFlag(new String[]{"monte-carlo", "--seed", "xyz"}, "--seed", 42L))
                .getMessage().contains("valid integer"));
    }

    @Test
    void parseSizeFlagSupportsBytesMegabytesAndGigabytes() {
        assertEquals(1024L, PanamaMatrixCli.parseSizeFlag(new String[]{"memory-test", "--size", "1024"}, "--size", "64M"));
        assertEquals(64L * 1024L * 1024L, PanamaMatrixCli.parseSizeFlag(new String[]{"memory-test", "--size", "64m"}, "--size", "16M"));
        assertEquals(2L * 1024L * 1024L * 1024L, PanamaMatrixCli.parseSizeFlag(new String[]{"memory-test", "--size", "2G"}, "--size", "16M"));
        assertEquals(16L * 1024L * 1024L, PanamaMatrixCli.parseSizeFlag(new String[]{"memory-test"}, "--size", "16M"));
    }

    @ParameterizedTest
    @ValueSource(strings = {"0", "-16", "-5M", "10K", "abc"})
    void parseSizeFlagRejectsInvalidOrNonPositiveValues(String badSize) {
        assertThrows(IllegalArgumentException.class, () ->
                PanamaMatrixCli.parseSizeFlag(new String[]{"memory-test", "--size", badSize}, "--size", "64M"));
    }
}
