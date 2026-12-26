package com.panamamatrix.app.ui;

import android.content.Intent;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.util.Patterns;
import android.view.View;
import android.widget.EditText;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;

import com.panamamatrix.app.databinding.ActivityAuthBinding;
import com.panamamatrix.app.network.ApiClient;
import com.panamamatrix.app.network.PanamaApiService;
import com.panamamatrix.app.repository.PricingRepository;
import com.panamamatrix.app.util.CurrencyManager;
import com.panamamatrix.app.util.InsetsHelper;
import com.panamamatrix.app.util.SettingsManager;
import com.panamamatrix.app.util.TokenStorage;

public class AuthActivity extends AppCompatActivity {

    private ActivityAuthBinding binding;
    private PricingRepository repository;
    private TokenStorage tokenStorage;
    private SettingsManager settingsManager;
    private String selectedRegCurrency;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        InsetsHelper.enableEdgeToEdge(this);
        super.onCreate(savedInstanceState);
        binding = ActivityAuthBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());
        InsetsHelper.applyFullScreenInsets(binding.authRoot);

        repository = new PricingRepository(this);
        tokenStorage = new TokenStorage(this);
        settingsManager = new SettingsManager(this);
        selectedRegCurrency = settingsManager.getPreferredCurrency();
        updateRegCurrencyLabel();
        updateServerConfigLabel();

        binding.btnAuthServerConfig.setOnClickListener(v -> showServerConfigDialog());

        binding.btnRegCurrency.setOnClickListener(v ->
                CurrencyPickerDialog.show(this, selectedRegCurrency, item -> {
                    selectedRegCurrency = item.code;
                    updateRegCurrencyLabel();
                }));

        showPanel(binding.panelWelcome);

        binding.btnWelcomeSignIn.setOnClickListener(v -> showPanel(binding.panelLogin));
        binding.btnWelcomeRegister.setOnClickListener(v -> showPanel(binding.panelRegister));
        binding.btnWelcomeGuest.setOnClickListener(v -> {
            tokenStorage.startGuestSession();
            goToMain();
        });

        binding.btnLoginToRegister.setOnClickListener(v -> showPanel(binding.panelRegister));
        binding.btnLoginBackWelcome.setOnClickListener(v -> showPanel(binding.panelWelcome));
        binding.btnGoForgot.setOnClickListener(v -> showPanel(binding.panelForgot));
        binding.btnRegToLogin.setOnClickListener(v -> showPanel(binding.panelLogin));
        binding.btnForgotToLogin.setOnClickListener(v -> showPanel(binding.panelLogin));

        binding.btnLoginSubmit.setOnClickListener(v -> submitLogin());
        binding.btnRegSubmit.setOnClickListener(v -> submitRegister());
        binding.btnRequestReset.setOnClickListener(v -> submitResetRequest());
        binding.btnConfirmReset.setOnClickListener(v -> submitResetConfirm());

        binding.etRegPassword.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) {
                updatePasswordStrength(s == null ? "" : s.toString());
            }
            @Override public void afterTextChanged(Editable s) {}
        });
    }

    private void showPanel(View target) {
        binding.tvAuthError.setVisibility(View.GONE);
        binding.panelWelcome.setVisibility(target == binding.panelWelcome ? View.VISIBLE : View.GONE);
        binding.panelLogin.setVisibility(target == binding.panelLogin ? View.VISIBLE : View.GONE);
        binding.panelRegister.setVisibility(target == binding.panelRegister ? View.VISIBLE : View.GONE);
        binding.panelForgot.setVisibility(target == binding.panelForgot ? View.VISIBLE : View.GONE);
    }

    private void setLoading(boolean loading) {
        binding.pbAuth.setVisibility(loading ? View.VISIBLE : View.GONE);
        binding.btnLoginSubmit.setEnabled(!loading);
        binding.btnRegSubmit.setEnabled(!loading);
        binding.btnRequestReset.setEnabled(!loading);
        binding.btnConfirmReset.setEnabled(!loading);
    }

    private void showError(String msg) {
        binding.tvAuthError.setText(msg);
        binding.tvAuthError.setVisibility(View.VISIBLE);
    }

    private void submitLogin() {
        String email = textOf(binding.etLoginEmail);
        String password = textOf(binding.etLoginPassword);
        if (!Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            showError("Enter a valid email address.");
            return;
        }
        if (password.isEmpty()) {
            showError("Password is required.");
            return;
        }
        setLoading(true);
        binding.tvAuthError.setVisibility(View.GONE);
        boolean remember = binding.cbRememberSession.isChecked();
        repository.login(email, password, remember, new PricingRepository.Callback<>() {
            @Override public void onSuccess(PanamaApiService.AuthResponse result) {
                runOnUiThread(() -> {
                    setLoading(false);
                    goToMain();
                });
            }

            @Override public void onError(String message) {
                runOnUiThread(() -> {
                    setLoading(false);
                    showError(message);
                });
            }
        });
    }

    private void submitRegister() {
        String name = textOf(binding.etRegName);
        String email = textOf(binding.etRegEmail);
        String pwd = textOf(binding.etRegPassword);
        String confirm = textOf(binding.etRegConfirm);

        if (name.length() < 2) {
            showError("Full name must be at least 2 characters.");
            return;
        }
        if (!Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            showError("Enter a valid email address.");
            return;
        }
        if (pwd.length() < 8) {
            showError("Password must be at least 8 characters.");
            return;
        }
        if (!pwd.equals(confirm)) {
            showError("Passwords do not match.");
            return;
        }

        setLoading(true);
        binding.tvAuthError.setVisibility(View.GONE);
        repository.register(name, email, pwd, selectedRegCurrency, new PricingRepository.Callback<>() {
            @Override public void onSuccess(PanamaApiService.AuthResponse result) {
                runOnUiThread(() -> {
                    setLoading(false);
                    Toast.makeText(AuthActivity.this, "Account created!", Toast.LENGTH_SHORT).show();
                    goToMain();
                });
            }

            @Override public void onError(String message) {
                runOnUiThread(() -> {
                    setLoading(false);
                    showError(message);
                });
            }
        });
    }

    private void submitResetRequest() {
        String email = textOf(binding.etForgotEmail);
        if (!Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            showError("Enter a valid email address.");
            return;
        }
        setLoading(true);
        binding.tvAuthError.setVisibility(View.GONE);
        repository.requestPasswordReset(email, new PricingRepository.Callback<>() {
            @Override public void onSuccess(PanamaApiService.PasswordResetRequestResponse res) {
                runOnUiThread(() -> {
                    setLoading(false);
                    binding.tvResetNotice.setVisibility(View.VISIBLE);
                    binding.tvResetNotice.setText(res.message);
                    if (res.devResetToken != null && !res.devResetToken.isEmpty()) {
                        binding.etResetToken.setText(res.devResetToken);
                    }
                });
            }

            @Override public void onError(String message) {
                runOnUiThread(() -> {
                    setLoading(false);
                    showError(message);
                });
            }
        });
    }

    private void submitResetConfirm() {
        String token = textOf(binding.etResetToken);
        String newPwd = textOf(binding.etResetNewPassword);
        if (token.isEmpty() || newPwd.length() < 8) {
            showError("Enter the reset token and a new password (min 8 chars).");
            return;
        }
        setLoading(true);
        repository.confirmPasswordReset(token, newPwd, new PricingRepository.Callback<>() {
            @Override public void onSuccess(String result) {
                runOnUiThread(() -> {
                    setLoading(false);
                    Toast.makeText(AuthActivity.this, "Password reset! Please sign in.", Toast.LENGTH_LONG).show();
                    showPanel(binding.panelLogin);
                });
            }

            @Override public void onError(String message) {
                runOnUiThread(() -> {
                    setLoading(false);
                    showError(message);
                });
            }
        });
    }

    private void updatePasswordStrength(String pwd) {
        int score = 0;
        if (pwd.length() >= 8) score += 30;
        if (pwd.length() >= 12) score += 20;
        if (pwd.matches(".*[A-Z].*")) score += 15;
        if (pwd.matches(".*[0-9].*")) score += 15;
        if (pwd.matches(".*[^a-zA-Z0-9].*")) score += 20;
        binding.pbPasswordStrength.setProgress(Math.min(100, score));
        String label = score >= 80 ? "Strong" : (score >= 50 ? "Medium" : "Weak");
        binding.tvPasswordStrength.setText("Password strength: " + label);
    }

    private String textOf(android.widget.EditText et) {
        return et.getText() == null ? "" : et.getText().toString().trim();
    }

    private void updateServerConfigLabel() {
        binding.btnAuthServerConfig.setText("Server: " + settingsManager.getBackendUrl() + " (Configure)");
    }

    private void showServerConfigDialog() {
        EditText input = new EditText(this);
        input.setText(settingsManager.getBackendUrl());
        input.setHint("http://192.168.x.x:8080/ or http://10.0.2.2:8080/");
        int pad = (int) (16 * getResources().getDisplayMetrics().density);
        input.setPadding(pad, pad, pad, pad);

        new AlertDialog.Builder(this)
                .setTitle("Backend Server URL")
                .setMessage("Emulator: http://10.0.2.2:8080/\nPhysical Phone (same Wi-Fi): http://<PC_LAN_IP>:8080/\nProduction: https://<your-domain>/")
                .setView(input)
                .setPositiveButton("Save & Test", (d, w) -> {
                    String raw = input.getText() == null ? "" : input.getText().toString().trim();
                    String normalized = ApiClient.normalizeUrl(raw);
                    settingsManager.setBackendUrl(normalized);
                    updateServerConfigLabel();
                    setLoading(true);
                    repository.checkBackendHealth(new PricingRepository.Callback<>() {
                        @Override public void onSuccess(PanamaApiService.HealthResponse res) {
                            runOnUiThread(() -> {
                                setLoading(false);
                                Toast.makeText(AuthActivity.this, "Connected: " + res.status, Toast.LENGTH_SHORT).show();
                            });
                        }
                        @Override public void onError(String msg) {
                            runOnUiThread(() -> {
                                setLoading(false);
                                showError("Server unreachable at " + normalized + " (" + msg + "). Check IP, firewall port 8080, or use Guest Mode.");
                            });
                        }
                    });
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    private void updateRegCurrencyLabel() {
        CurrencyManager.CurrencyItem item = CurrencyManager.getItem(selectedRegCurrency);
        binding.btnRegCurrency.setText("Preferred Currency: " + item.code + " (" + item.symbol + ")");
    }

    private void goToMain() {
        startActivity(new Intent(this, MainActivity.class));
        finish();
    }
}
