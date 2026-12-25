package com.panamamatrix.app.util;

import java.text.NumberFormat;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.Currency;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/**
 * Global ISO 4217 currency registry and locale-aware formatter.
 * Currency selection never alters underlying quantitative pricing math.
 */
public final class CurrencyManager {

    public static final List<String> COMMON_CODES = Arrays.asList(
            "INR", "USD", "EUR", "GBP", "JPY",
            "AED", "CAD", "AUD", "CHF", "SGD",
            "CNY", "HKD", "SAR", "NZD", "KRW"
    );

    public static final class CurrencyItem {
        public final String code;
        public final String symbol;
        public final String displayName;
        public final int defaultFractionDigits;

        public CurrencyItem(String code, String symbol, String displayName, int defaultFractionDigits) {
            this.code = code;
            this.symbol = symbol;
            this.displayName = displayName;
            this.defaultFractionDigits = defaultFractionDigits;
        }
    }

    private CurrencyManager() {}

    public static String suggestInitialCurrency(Locale locale) {
        if (locale != null && "IN".equalsIgnoreCase(locale.getCountry())) {
            return "INR";
        }
        try {
            if (locale != null) {
                Currency c = Currency.getInstance(locale);
                if (c != null) return c.getCurrencyCode();
            }
        } catch (Exception ignored) {}
        return "USD";
    }

    public static boolean isValidIsoCurrency(String code) {
        if (code == null || code.trim().length() != 3) return false;
        try {
            Currency.getInstance(code.trim().toUpperCase(Locale.US));
            return true;
        } catch (IllegalArgumentException e) {
            return false;
        }
    }

    public static CurrencyItem getItem(String code) {
        String normalized = isValidIsoCurrency(code) ? code.trim().toUpperCase(Locale.US) : "USD";
        Currency c = Currency.getInstance(normalized);
        String sym = getSymbol(c);
        return new CurrencyItem(normalized, sym, c.getDisplayName(Locale.US), Math.max(0, c.getDefaultFractionDigits()));
    }

    public static String getSymbol(String code) {
        if (!isValidIsoCurrency(code)) return "$";
        return getSymbol(Currency.getInstance(code.trim().toUpperCase(Locale.US)));
    }

    private static String getSymbol(Currency c) {
        String code = c.getCurrencyCode();
        if ("INR".equals(code)) return "\u20B9";
        if ("USD".equals(code)) return "$";
        if ("EUR".equals(code)) return "\u20AC";
        if ("GBP".equals(code)) return "\u00A3";
        if ("JPY".equals(code)) return "\u00A5";
        return c.getSymbol(Locale.US);
    }

    /**
     * Formats a monetary calculation output with configurable analytical precision
     * and optional Indian lakh/crore grouping.
     */
    public static String formatAnalytical(
            double amount,
            String currencyCode,
            int precisionDecimals,
            boolean indianGrouping) {
        if (!Double.isFinite(amount)) return "N/A";
        String code = isValidIsoCurrency(currencyCode) ? currencyCode.toUpperCase(Locale.US) : "USD";
        int prec = Math.max(0, Math.min(8, precisionDecimals));
        if (indianGrouping) {
            return formatIndianNumber(amount, getSymbol(code), prec);
        }
        NumberFormat nf = NumberFormat.getCurrencyInstance(Locale.US);
        nf.setCurrency(Currency.getInstance(code));
        nf.setMinimumFractionDigits(prec);
        nf.setMaximumFractionDigits(prec);
        return nf.format(amount);
    }

    private static String formatIndianNumber(double amount, String symbol, int prec) {
        boolean neg = amount < 0.0;
        double abs = Math.abs(amount);
        String raw = String.format(Locale.US, "%." + prec + "f", abs);
        int dot = raw.indexOf('.');
        String intPart = dot >= 0 ? raw.substring(0, dot) : raw;
        String fracPart = dot >= 0 ? raw.substring(dot) : "";

        StringBuilder grouped = new StringBuilder();
        int len = intPart.length();
        if (len <= 3) {
            grouped.append(intPart);
        } else {
            String last3 = intPart.substring(len - 3);
            String rest = intPart.substring(0, len - 3);
            for (int i = 0; i < rest.length(); i++) {
                grouped.append(rest.charAt(i));
                int rem = rest.length() - 1 - i;
                if (rem > 0 && rem % 2 == 0) grouped.append(',');
            }
            grouped.append(',').append(last3);
        }
        return (neg ? "-" : "") + symbol + grouped + fracPart;
    }

    /**
     * Formats an ordinary monetary amount using the currency's ISO default fraction digits (e.g. 0 for JPY, 2 for USD/INR).
     */
    public static String formatOrdinary(
            double amount,
            String currencyCode,
            boolean indianGrouping) {
        String code = isValidIsoCurrency(currencyCode) ? currencyCode.toUpperCase(Locale.US) : "USD";
        int digits = Math.max(0, Currency.getInstance(code).getDefaultFractionDigits());
        return formatAnalytical(amount, code, digits, indianGrouping);
    }

    public static List<CurrencyItem> buildPickerList(List<String> recentCodes, String query) {
        String q = query == null ? "" : query.trim().toLowerCase(Locale.US);
        Set<String> seen = new LinkedHashSet<>();
        List<CurrencyItem> out = new ArrayList<>();

        if (recentCodes != null) {
            for (String code : recentCodes) {
                if (isValidIsoCurrency(code) && seen.add(code.toUpperCase(Locale.US))) {
                    CurrencyItem item = getItem(code);
                    if (matches(item, q)) out.add(item);
                }
            }
        }

        for (String code : COMMON_CODES) {
            if (isValidIsoCurrency(code) && seen.add(code)) {
                CurrencyItem item = getItem(code);
                if (matches(item, q)) out.add(item);
            }
        }

        List<CurrencyItem> allOthers = new ArrayList<>();
        for (Currency c : Currency.getAvailableCurrencies()) {
            String code = c.getCurrencyCode();
            if (seen.add(code)) {
                CurrencyItem item = new CurrencyItem(code, getSymbol(c), c.getDisplayName(Locale.US), Math.max(0, c.getDefaultFractionDigits()));
                if (matches(item, q)) allOthers.add(item);
            }
        }
        allOthers.sort(Comparator.comparing(a -> a.code));
        out.addAll(allOthers);
        return out;
    }

    private static boolean matches(CurrencyItem item, String q) {
        if (q.isEmpty()) return true;
        return item.code.toLowerCase(Locale.US).contains(q)
                || item.displayName.toLowerCase(Locale.US).contains(q)
                || item.symbol.toLowerCase(Locale.US).contains(q);
    }
}
