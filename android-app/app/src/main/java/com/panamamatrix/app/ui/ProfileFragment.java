package com.panamamatrix.app.ui;

import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;

import com.panamamatrix.app.databinding.FragmentProfileBinding;
import com.panamamatrix.app.network.PanamaApiService;
import com.panamamatrix.app.repository.PricingRepository;
import com.panamamatrix.app.util.TokenStorage;
import com.panamamatrix.app.viewmodel.MainViewModel;

public class ProfileFragment extends Fragment {

    private FragmentProfileBinding binding;
    private MainViewModel viewModel;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        binding = FragmentProfileBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        viewModel = new ViewModelProvider(requireActivity()).get(MainViewModel.class);
        TokenStorage ts = viewModel.getTokenStorage();

        binding.tvProfileName.setText(ts.getUserName());
        if (ts.isAuthenticated()) {
            binding.tvProfileEmail.setText(ts.getUserEmail());
            binding.tvProfileStatus.setText("Authenticated Account");
            binding.cardGuestInvite.setVisibility(View.GONE);
            binding.panelAuthedProfile.setVisibility(View.VISIBLE);
            binding.etProfileName.setText(ts.getUserName());
        } else {
            binding.tvProfileEmail.setText("Offline Local Session");
            binding.tvProfileStatus.setText("Guest Mode");
            binding.cardGuestInvite.setVisibility(View.VISIBLE);
            binding.panelAuthedProfile.setVisibility(View.GONE);
        }

        binding.btnGuestSignIn.setOnClickListener(v -> {
            startActivity(new Intent(requireContext(), AuthActivity.class));
            requireActivity().finish();
        });

        binding.btnProfileSettings.setOnClickListener(v ->
                ((MainActivity) requireActivity()).openSecondaryFragment(new SettingsFragment()));

        binding.btnUpdateProfile.setOnClickListener(v -> {
            String name = binding.etProfileName.getText() == null ? "" : binding.etProfileName.getText().toString().trim();
            if (name.length() < 2) {
                Toast.makeText(requireContext(), "Name must be at least 2 characters", Toast.LENGTH_SHORT).show();
                return;
            }
            viewModel.getRepository().updateProfile(name, new PricingRepository.Callback<>() {
                @Override public void onSuccess(PanamaApiService.UserProfile result) {
                    if (isAdded()) requireActivity().runOnUiThread(() -> {
                        binding.tvProfileName.setText(result.fullName);
                        Toast.makeText(requireContext(), "Profile updated", Toast.LENGTH_SHORT).show();
                    });
                }
                @Override public void onError(String message) {
                    if (isAdded()) requireActivity().runOnUiThread(() ->
                            Toast.makeText(requireContext(), message, Toast.LENGTH_LONG).show());
                }
            });
        });

        binding.btnChangePassword.setOnClickListener(v -> {
            String cur = binding.etCurrentPwd.getText() == null ? "" : binding.etCurrentPwd.getText().toString();
            String np = binding.etNewPwd.getText() == null ? "" : binding.etNewPwd.getText().toString();
            if (np.length() < 8) {
                Toast.makeText(requireContext(), "New password must be >= 8 characters", Toast.LENGTH_SHORT).show();
                return;
            }
            viewModel.getRepository().changePassword(cur, np, new PricingRepository.Callback<>() {
                @Override public void onSuccess(String result) {
                    if (isAdded()) requireActivity().runOnUiThread(() -> {
                        binding.etCurrentPwd.setText("");
                        binding.etNewPwd.setText("");
                        Toast.makeText(requireContext(), "Password updated", Toast.LENGTH_SHORT).show();
                    });
                }
                @Override public void onError(String message) {
                    if (isAdded()) requireActivity().runOnUiThread(() ->
                            Toast.makeText(requireContext(), message, Toast.LENGTH_LONG).show());
                }
            });
        });

        binding.btnLogout.setOnClickListener(v -> {
            viewModel.getRepository().logoutRemoteAndClear();
            startActivity(new Intent(requireContext(), AuthActivity.class));
            requireActivity().finish();
        });
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
