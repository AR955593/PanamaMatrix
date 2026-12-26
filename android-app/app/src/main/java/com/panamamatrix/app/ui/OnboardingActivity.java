package com.panamamatrix.app.ui;

import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.RecyclerView;
import androidx.viewpager2.widget.ViewPager2;

import com.panamamatrix.app.R;
import com.panamamatrix.app.databinding.ActivityOnboardingBinding;
import com.panamamatrix.app.util.InsetsHelper;
import com.panamamatrix.app.util.SettingsManager;
import com.panamamatrix.app.util.TokenStorage;

public class OnboardingActivity extends AppCompatActivity {

    private static class Page {
        final int iconRes;
        final String title;
        final String desc;
        Page(int iconRes, String title, String desc) {
            this.iconRes = iconRes;
            this.title = title;
            this.desc = desc;
        }
    }

    private ActivityOnboardingBinding binding;
    private final Page[] pages = new Page[] {
            new Page(
                    R.drawable.ill_onboarding_1,
                    "Precision in Option Pricing",
                    "Compute Black-Scholes-Merton Call and Put fair values, put-call parity residuals, and payoff curves in your preferred ISO 4217 currency."
            ),
            new Page(
                    R.drawable.ill_onboarding_2,
                    "Portfolio Risk Intelligence",
                    "Evaluate analytical Delta, Gamma, Vega, Theta, and Rho sensitivities alongside reproducible stochastic Monte Carlo simulations."
            ),
            new Page(
                    R.drawable.ill_onboarding_3,
                    "High-Performance Java Engineering",
                    "Run verified scalar pricing offline on Android ART, or connect to the desktop JDK 25 backend for Project Panama off-heap memory, SIMD Vector API, and LMAX Disruptor."
            )
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        InsetsHelper.enableEdgeToEdge(this);
        super.onCreate(savedInstanceState);
        binding = ActivityOnboardingBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());
        InsetsHelper.applyFullScreenInsets(binding.onboardingRoot);

        binding.vpOnboarding.setAdapter(new RecyclerView.Adapter<PageHolder>() {
            @NonNull
            @Override
            public PageHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
                View v = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_onboarding, parent, false);
                return new PageHolder(v);
            }

            @Override
            public void onBindViewHolder(@NonNull PageHolder holder, int position) {
                Page p = pages[position];
                holder.iv.setImageResource(p.iconRes);
                holder.title.setText(p.title);
                holder.desc.setText(p.desc);
            }

            @Override
            public int getItemCount() {
                return pages.length;
            }
        });

        updateDots(0);
        binding.vpOnboarding.registerOnPageChangeCallback(new ViewPager2.OnPageChangeCallback() {
            @Override
            public void onPageSelected(int position) {
                updateDots(position);
                binding.btnNextOnboarding.setText(position == pages.length - 1 ? "Get Started" : "Next");
            }
        });

        binding.btnSkipOnboarding.setOnClickListener(v -> finishOnboarding());
        binding.btnNextOnboarding.setOnClickListener(v -> {
            int cur = binding.vpOnboarding.getCurrentItem();
            if (cur < pages.length - 1) {
                binding.vpOnboarding.setCurrentItem(cur + 1, true);
            } else {
                finishOnboarding();
            }
        });
    }

    private void updateDots(int active) {
        binding.llDots.removeAllViews();
        for (int i = 0; i < pages.length; i++) {
            View dot = new View(this);
            int size = (int) (getResources().getDisplayMetrics().density * (i == active ? 10 : 8));
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    i == active ? size * 2 : size, size);
            lp.setMargins(8, 0, 8, 0);
            dot.setLayoutParams(lp);
            dot.setBackgroundColor(ContextCompat.getColor(
                    this, i == active ? R.color.pm_primary : R.color.pm_divider));
            binding.llDots.addView(dot);
        }
    }

    private void finishOnboarding() {
        new SettingsManager(this).setOnboardingCompleted(true);
        TokenStorage ts = new TokenStorage(this);
        Intent next = ts.hasActiveSession()
                ? new Intent(this, MainActivity.class)
                : new Intent(this, AuthActivity.class);
        startActivity(next);
        finish();
    }

    static class PageHolder extends RecyclerView.ViewHolder {
        final ImageView iv;
        final TextView title;
        final TextView desc;
        PageHolder(View itemView) {
            super(itemView);
            iv = itemView.findViewById(R.id.ivOnboardIll);
            title = itemView.findViewById(R.id.tvOnboardTitle);
            desc = itemView.findViewById(R.id.tvOnboardDesc);
        }
    }
}
