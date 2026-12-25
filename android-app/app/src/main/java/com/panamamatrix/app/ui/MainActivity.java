package com.panamamatrix.app.ui;

import android.os.Bundle;

import androidx.appcompat.app.AppCompatActivity;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;

import com.panamamatrix.app.R;
import com.panamamatrix.app.databinding.ActivityMainBinding;
import com.panamamatrix.app.util.InsetsHelper;
import com.panamamatrix.app.viewmodel.MainViewModel;

public class MainActivity extends AppCompatActivity {

    private ActivityMainBinding binding;
    private MainViewModel viewModel;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        InsetsHelper.enableEdgeToEdge(this);
        super.onCreate(savedInstanceState);
        binding = ActivityMainBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        // Fix status bar, display cutout, and navigation bar overlap cleanly
        InsetsHelper.applyTopAndBottomInsets(binding.appBarContainer, binding.bottomNav);

        viewModel = new ViewModelProvider(this).get(MainViewModel.class);

        if (savedInstanceState == null) {
            loadFragment(new DashboardFragment());
            viewModel.checkBackendStatus();
        }

        binding.bottomNav.setOnItemSelectedListener(item -> {
            int id = item.getItemId();
            if (id == R.id.nav_dashboard) {
                loadFragment(new DashboardFragment());
                return true;
            } else if (id == R.id.nav_black_scholes) {
                loadFragment(new BlackScholesFragment());
                return true;
            } else if (id == R.id.nav_greeks) {
                loadFragment(new GreeksFragment());
                return true;
            } else if (id == R.id.nav_monte_carlo) {
                loadFragment(new MonteCarloFragment());
                return true;
            } else if (id == R.id.nav_history) {
                loadFragment(new HistoryFragment());
                return true;
            }
            return false;
        });

        binding.topAppBar.setOnMenuItemClickListener(item -> {
            int id = item.getItemId();
            if (id == R.id.action_performance) {
                openSecondaryFragment(new PerformanceFragment());
                return true;
            } else if (id == R.id.action_profile) {
                openSecondaryFragment(new ProfileFragment());
                return true;
            } else if (id == R.id.action_settings) {
                openSecondaryFragment(new SettingsFragment());
                return true;
            } else if (id == R.id.action_about) {
                openSecondaryFragment(new AboutFragment());
                return true;
            }
            return false;
        });

        viewModel.getReuseCalculation().observe(this, entity -> {
            if (entity == null) return;
            switch (entity.calculationType) {
                case "BLACK_SCHOLES":
                    binding.bottomNav.setSelectedItemId(R.id.nav_black_scholes);
                    break;
                case "GREEKS":
                    binding.bottomNav.setSelectedItemId(R.id.nav_greeks);
                    break;
                case "MONTE_CARLO":
                    binding.bottomNav.setSelectedItemId(R.id.nav_monte_carlo);
                    break;
            }
        });
    }

    public void navigateToTab(int menuItemId) {
        binding.bottomNav.setSelectedItemId(menuItemId);
    }

    public void openSecondaryFragment(Fragment fragment) {
        getSupportFragmentManager()
                .beginTransaction()
                .replace(R.id.fragmentContainer, fragment)
                .addToBackStack(null)
                .commit();
    }

    private void loadFragment(Fragment fragment) {
        getSupportFragmentManager().popBackStack(null, androidx.fragment.app.FragmentManager.POP_BACK_STACK_INCLUSIVE);
        getSupportFragmentManager()
                .beginTransaction()
                .replace(R.id.fragmentContainer, fragment)
                .commit();
    }
}
