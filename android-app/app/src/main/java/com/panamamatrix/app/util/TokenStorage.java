package com.panamamatrix.app.util;

import android.content.Context;
import android.content.SharedPreferences;

import androidx.security.crypto.EncryptedSharedPreferences;
import androidx.security.crypto.MasterKey;

/**
 * Stores JWT access/refresh tokens and user session metadata using Android Keystore-backed
 * EncryptedSharedPreferences.
 */
public final class TokenStorage {
    private static final String FILE_NAME = "panama_secure_session";
    private static final String KEY_ACCESS = "access_token";
    private static final String KEY_REFRESH = "refresh_token";
    private static final String KEY_EMAIL = "user_email";
    private static final String KEY_NAME = "user_name";
    private static final String KEY_GUEST = "is_guest";
    private static final String KEY_REMEMBER = "remember_session";

    private final SharedPreferences prefs;

    public TokenStorage(Context context) {
        SharedPreferences resolved;
        try {
            MasterKey masterKey = new MasterKey.Builder(context.getApplicationContext())
                    .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
                    .build();
            resolved = EncryptedSharedPreferences.create(
                    context.getApplicationContext(),
                    FILE_NAME,
                    masterKey,
                    EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
                    EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
            );
        } catch (Exception e) {
            // Fallback only if Keystore is unavailable (e.g. unit test environment)
            resolved = context.getApplicationContext()
                    .getSharedPreferences(FILE_NAME + "_fallback", Context.MODE_PRIVATE);
        }
        this.prefs = resolved;
    }

    public void saveAuthenticatedSession(
            String accessToken,
            String refreshToken,
            String fullName,
            String email,
            boolean remember) {
        prefs.edit()
                .putString(KEY_ACCESS, accessToken)
                .putString(KEY_REFRESH, refreshToken)
                .putString(KEY_NAME, fullName)
                .putString(KEY_EMAIL, email)
                .putBoolean(KEY_GUEST, false)
                .putBoolean(KEY_REMEMBER, remember)
                .apply();
    }

    public void startGuestSession() {
        prefs.edit()
                .remove(KEY_ACCESS)
                .remove(KEY_REFRESH)
                .remove(KEY_EMAIL)
                .putString(KEY_NAME, "Guest Analyst")
                .putBoolean(KEY_GUEST, true)
                .putBoolean(KEY_REMEMBER, true)
                .apply();
    }

    public void clearSession() {
        prefs.edit().clear().apply();
    }

    public boolean hasActiveSession() {
        return isGuest() || (getAccessToken() != null && !getAccessToken().isEmpty());
    }

    public boolean isAuthenticated() {
        return !isGuest() && getAccessToken() != null && !getAccessToken().isEmpty();
    }

    public boolean isGuest() {
        return prefs.getBoolean(KEY_GUEST, false);
    }

    public boolean isRememberSession() {
        return prefs.getBoolean(KEY_REMEMBER, true);
    }

    public String getAccessToken() {
        return prefs.getString(KEY_ACCESS, null);
    }

    public String getRefreshToken() {
        return prefs.getString(KEY_REFRESH, null);
    }

    public String getUserEmail() {
        return prefs.getString(KEY_EMAIL, "");
    }

    public String getUserName() {
        return prefs.getString(KEY_NAME, "Guest Analyst");
    }

    public void updateUserName(String fullName) {
        prefs.edit().putString(KEY_NAME, fullName).apply();
    }

    /**
     * Returns "GUEST" in guest mode, or the authenticated user's email for Room history isolation.
     */
    public String getHistoryOwnerId() {
        if (isAuthenticated() && !getUserEmail().isEmpty()) {
            return getUserEmail().toLowerCase();
        }
        return "GUEST";
    }
}
