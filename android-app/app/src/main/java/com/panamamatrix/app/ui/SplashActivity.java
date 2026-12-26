package com.panamamatrix.app.ui;

import android.content.Intent;
import android.os.Bundle;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.splashscreen.SplashScreen;

import com.panamamatrix.app.util.SettingsManager;
import com.panamamatrix.app.util.ThemeManager;
import com.panamamatrix.app.util.TokenStorage;

public class SplashActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        SplashScreen.installSplashScreen(this);
        SettingsManager settings = new SettingsManager(this);
        ThemeManager.applyTheme(settings.getThemeMode());
        super.onCreate(savedInstanceState);

        TokenStorage tokenStorage = new TokenStorage(this);
        if (!tokenStorage.isRememberSession() && tokenStorage.isAuthenticated()) {
            tokenStorage.clearSession();
        }

        Intent next;
        if (!settings.isOnboardingCompleted()) {
            next = new Intent(this, OnboardingActivity.class);
        } else if (!tokenStorage.hasActiveSession()) {
            next = new Intent(this, AuthActivity.class);
        } else {
            next = new Intent(this, MainActivity.class);
        }
        startActivity(next);
        finish();
    }
}
