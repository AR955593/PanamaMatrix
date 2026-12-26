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

        binding.btnToggleTechDetails.setOnClickListener(v -> {
            boolean show = binding.tvAboutTechStack.getVisibility() != View.VISIBLE;
            binding.tvAboutTechStack.setVisibility(show ? View.VISIBLE : View.GONE);
            binding.btnToggleTechDetails.setText(show ? "Hide Technology Stack" : "Show Technology Stack");
        });

        binding.btnOpenGithub.setOnClickListener(v ->
                startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(BuildConfig.GITHUB_URL))));
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
