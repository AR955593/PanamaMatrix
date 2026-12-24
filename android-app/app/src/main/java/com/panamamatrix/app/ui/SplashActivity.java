package com.panamamatrix.app.ui;

import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;

import androidx.appcompat.app.AppCompatActivity;

import com.panamamatrix.app.R;
import com.panamamatrix.app.util.SettingsManager;
import com.panamamatrix.app.util.ThemeManager;

public class SplashActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        SettingsManager settings = new SettingsManager(this);
        ThemeManager.applyTheme(settings.getThemeMode());
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_splash);

        new Handler(Looper.getMainLooper()).postDelayed(() -> {
            startActivity(new Intent(SplashActivity.this, MainActivity.class));
            finish();
        }, 850);
    }
}
