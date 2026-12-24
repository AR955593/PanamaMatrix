package com.panamamatrix.app.ui;

import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import com.panamamatrix.app.BuildConfig;
import com.panamamatrix.app.databinding.FragmentAboutBinding;

public class AboutFragment extends Fragment {

    private FragmentAboutBinding binding;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        binding = FragmentAboutBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        binding.tvAboutVersion.setText("Version " + BuildConfig.VERSION_NAME);
        binding.tvAboutBody.setText(
                "PanamaMatrix is a hybrid quantitative finance platform combining a shared pure-Java pricing engine, a Spring Boot off-heap REST backend, and a native Android client.\n\n" +
                "Supported Pricing Models:\n" +
                "• Black-Scholes-Merton European Call & Put (with continuous dividend yield)\n" +
                "• Analytical Greeks (Delta, Gamma, Theta, Vega, Rho)\n" +
                "• Geometric Brownian Motion Monte Carlo Simulation with 95% CI\n\n" +
                "Technology Stack:\n" +
                "• Android Java, Material Design 3, MVVM, Room, Retrofit, OkHttp\n" +
                "• Pure Java pricing-core (100% offline capable)\n" +
                "• Spring Boot 3.4 REST API with Direct Off-Heap ByteBuffer\n\n" +
                "Android Optimization Limitations:\n" +
                "• Android ART does not include desktop HotSpot jdk.incubator.vector (Vector API) or java.lang.foreign (Project Panama FFM). Mobile calculations safely execute on verified scalar Java pricing-core, while off-heap execution runs on the Spring Boot backend."
        );

        binding.btnOpenGithub.setOnClickListener(v -> {
            Intent intent = new Intent(Intent.ACTION_VIEW, Uri.parse(BuildConfig.GITHUB_URL));
            startActivity(intent);
        });
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
