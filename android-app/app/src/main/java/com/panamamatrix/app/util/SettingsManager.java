package com.panamamatrix.app.util;

import android.content.Context;
import android.content.SharedPreferences;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;

public final class SettingsManager {
    private static final String PREFS_NAME = "panamamatrix_prefs";
    private static final String KEY_THEME = "theme_mode"; // 0=system, 1=light, 2=dark
    private static final String KEY_BACKEND_URL = "backend_url";
    private static final String KEY_MC_PATHS = "default_mc_paths";
    private static final String KEY_PRECISION = "precision_decimals";
    private static final String KEY_ONBOARDING_DONE = "onboarding_done";
    private static final String KEY_CURRENCY = "preferred_currency";
    private static final String KEY_RECENT_CURRENCIES = "recent_currencies";
    private static final String KEY_INDIAN_GROUPING = "indian_grouping";

    public static final int THEME_SYSTEM = 0;
    public static final int THEME_LIGHT = 1;
    public static final int THEME_DARK = 2;

    private final SharedPreferences prefs;

    public SettingsManager(Context context) {
        this.prefs = context.getApplicationContext()
                .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
    }

    public int getThemeMode() {
        return prefs.getInt(KEY_THEME, THEME_DARK);
    }

    public void setThemeMode(int mode) {
        prefs.edit().putInt(KEY_THEME, mode).apply();
    }

    public String getBackendUrl() {
        String saved = prefs.getString(KEY_BACKEND_URL, null);
        if (saved != null) return saved;
        return isEmulator() ? "http://10.0.2.2:8080/" : "";
    }

    public boolean isBackendConfigured() {
        String url = getBackendUrl();
        return url != null && !url.trim().isEmpty();
    }

    private static boolean isEmulator() {
        String fp = android.os.Build.FINGERPRINT;
        String model = android.os.Build.MODEL;
        return (fp != null && (fp.contains("generic") || fp.contains("emulator")))
                || (model != null && (model.contains("Emulator") || model.contains("sdk_gphone")));
    }

    public void setBackendUrl(String url) {
        prefs.edit().putString(KEY_BACKEND_URL, url).apply();
    }

    public int getDefaultMcPaths() {
        return prefs.getInt(KEY_MC_PATHS, 25000);
    }

    public void setDefaultMcPaths(int paths) {
        prefs.edit().putInt(KEY_MC_PATHS, paths).apply();
    }

    public int getPrecisionDecimals() {
        return prefs.getInt(KEY_PRECISION, 4);
    }

    public void setPrecisionDecimals(int decimals) {
        prefs.edit().putInt(KEY_PRECISION, Math.max(2, Math.min(8, decimals))).apply();
    }

    public boolean isOnboardingCompleted() {
        return prefs.getBoolean(KEY_ONBOARDING_DONE, false);
    }

    public void setOnboardingCompleted(boolean completed) {
        prefs.edit().putBoolean(KEY_ONBOARDING_DONE, completed).apply();
    }

    public String getPreferredCurrency() {
        String saved = prefs.getString(KEY_CURRENCY, null);
        if (saved != null && CurrencyManager.isValidIsoCurrency(saved)) {
            return saved;
        }
        return CurrencyManager.suggestInitialCurrency(Locale.getDefault());
    }

    public void setPreferredCurrency(String code) {
        if (!CurrencyManager.isValidIsoCurrency(code)) return;
        String upper = code.trim().toUpperCase(Locale.US);
        List<String> recent = new ArrayList<>(getRecentCurrencies());
        recent.remove(upper);
        recent.add(0, upper);
        if (recent.size() > 5) {
            recent = recent.subList(0, 5);
        }
        prefs.edit()
                .putString(KEY_CURRENCY, upper)
                .putString(KEY_RECENT_CURRENCIES, String.join(",", recent))
                .apply();
    }

    public List<String> getRecentCurrencies() {
        String raw = prefs.getString(KEY_RECENT_CURRENCIES, "");
        if (raw == null || raw.isEmpty()) return new ArrayList<>();
        return new ArrayList<>(Arrays.asList(raw.split(",")));
    }

    public boolean isIndianGrouping() {
        if (prefs.contains(KEY_INDIAN_GROUPING)) {
            return prefs.getBoolean(KEY_INDIAN_GROUPING, false);
        }
        return "INR".equals(getPreferredCurrency())
                || "IN".equalsIgnoreCase(Locale.getDefault().getCountry());
    }

    public void setIndianGrouping(boolean enabled) {
        prefs.edit().putBoolean(KEY_INDIAN_GROUPING, enabled).apply();
    }
}
