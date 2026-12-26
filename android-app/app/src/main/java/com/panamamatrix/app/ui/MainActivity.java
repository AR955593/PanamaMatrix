package com.panamamatrix.app.ui;

import android.graphics.drawable.Drawable;
import android.os.Bundle;
import android.view.Menu;
import android.view.MenuItem;
import android.view.View;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.core.graphics.drawable.DrawableCompat;
import androidx.fragment.app.Fragment;
import androidx.fragment.app.FragmentManager;
import androidx.lifecycle.ViewModelProvider;

import com.panamamatrix.app.R;
import com.panamamatrix.app.databinding.ActivityMainBinding;
import com.panamamatrix.app.util.InsetsHelper;
import com.panamamatrix.app.viewmodel.MainViewModel;

public class MainActivity extends AppCompatActivity {

    private ActivityMainBinding binding;
    private MainViewModel viewModel;
    private int lastPrimaryTabId = R.id.nav_dashboard;
    private boolean suppressingNavListener = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        InsetsHelper.enableEdgeToEdge(this);
        super.onCreate(savedInstanceState);
        binding = ActivityMainBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        InsetsHelper.applyTopAndBottomInsets(binding.appBarContainer, binding.bottomNav);
        tintToolbarIcons();

        viewModel = new ViewModelProvider(this).get(MainViewModel.class);

        if (savedInstanceState == null) {
            loadPrimaryFragment(new DashboardFragment(), R.id.nav_dashboard);
            if (viewModel.getSettingsManager().isBackendConfigured()) {
                viewModel.checkBackendStatus();
            }
        }

        binding.topAppBar.setNavigationOnClickListener(v ->
                getSupportFragmentManager().popBackStack());

        getSupportFragmentManager().addOnBackStackChangedListener(() -> {
            boolean hasBackStack = getSupportFragmentManager().getBackStackEntryCount() > 0;
            if (hasBackStack) {
                binding.topAppBar.setNavigationIcon(androidx.appcompat.R.drawable.abc_ic_ab_back_material);
                tintToolbarNavigationIcon();
                binding.bottomNav.setVisibility(View.GONE);
            } else {
                binding.topAppBar.setNavigationIcon(null);
                binding.topAppBar.setTitle(R.string.app_name);
                binding.bottomNav.setVisibility(View.VISIBLE);
                suppressingNavListener = true;
                binding.bottomNav.setSelectedItemId(lastPrimaryTabId);
                suppressingNavListener = false;
            }
        });

        binding.bottomNav.setOnItemSelectedListener(item -> {
            if (suppressingNavListener) return true;
            int id = item.getItemId();
            if (id == R.id.nav_dashboard) {
                loadPrimaryFragment(new DashboardFragment(), id);
                return true;
            } else if (id == R.id.nav_black_scholes) {
                loadPrimaryFragment(new BlackScholesFragment(), id);
                return true;
            } else if (id == R.id.nav_greeks) {
                loadPrimaryFragment(new GreeksFragment(), id);
                return true;
            } else if (id == R.id.nav_monte_carlo) {
                loadPrimaryFragment(new MonteCarloFragment(), id);
                return true;
            } else if (id == R.id.nav_history) {
                loadPrimaryFragment(new HistoryFragment(), id);
                return true;
            }
            return false;
        });

        binding.topAppBar.setOnMenuItemClickListener(item -> {
            int id = item.getItemId();
            if (id == R.id.action_performance) {
                openSecondaryFragment(new PerformanceFragment(), "HPC Control Center");
                return true;
            } else if (id == R.id.action_profile) {
                openSecondaryFragment(new ProfileFragment(), "Profile");
                return true;
            } else if (id == R.id.action_settings) {
                openSecondaryFragment(new SettingsFragment(), "Settings");
                return true;
            } else if (id == R.id.action_about) {
                openSecondaryFragment(new AboutFragment(), "About");
                return true;
            }
            return false;
        });

        viewModel.getReuseCalculation().observe(this, entity -> {
            if (entity == null) return;
            switch (entity.calculationType) {
                case "BLACK_SCHOLES" -> binding.bottomNav.setSelectedItemId(R.id.nav_black_scholes);
                case "GREEKS" -> binding.bottomNav.setSelectedItemId(R.id.nav_greeks);
                case "MONTE_CARLO" -> binding.bottomNav.setSelectedItemId(R.id.nav_monte_carlo);
            }
        });
    }

    public void navigateToTab(int menuItemId) {
        if (getSupportFragmentManager().getBackStackEntryCount() > 0) {
            getSupportFragmentManager().popBackStack(null, FragmentManager.POP_BACK_STACK_INCLUSIVE);
        }
        binding.bottomNav.setSelectedItemId(menuItemId);
    }

    public void openSecondaryFragment(Fragment fragment) {
        openSecondaryFragment(fragment, getString(R.string.app_name));
    }

    public void openSecondaryFragment(Fragment fragment, String title) {
        binding.topAppBar.setTitle(title);
        getSupportFragmentManager()
                .beginTransaction()
                .setCustomAnimations(android.R.anim.fade_in, android.R.anim.fade_out,
                        android.R.anim.fade_in, android.R.anim.fade_out)
                .replace(R.id.fragmentContainer, fragment)
                .addToBackStack(null)
                .commit();
    }

    private void loadPrimaryFragment(Fragment fragment, int tabId) {
        lastPrimaryTabId = tabId;
        binding.topAppBar.setTitle(R.string.app_name);
        getSupportFragmentManager().popBackStack(null, FragmentManager.POP_BACK_STACK_INCLUSIVE);
        getSupportFragmentManager()
                .beginTransaction()
                .setCustomAnimations(android.R.anim.fade_in, android.R.anim.fade_out)
                .replace(R.id.fragmentContainer, fragment)
                .commit();
    }

    private void tintToolbarIcons() {
        int color = ContextCompat.getColor(this, R.color.pm_text_primary);
        Menu menu = binding.topAppBar.getMenu();
        for (int i = 0; i < menu.size(); i++) {
            MenuItem mi = menu.getItem(i);
            Drawable icon = mi.getIcon();
            if (icon != null) {
                Drawable wrapped = DrawableCompat.wrap(icon.mutate());
                DrawableCompat.setTint(wrapped, color);
                mi.setIcon(wrapped);
            }
        }
        Drawable overflow = binding.topAppBar.getOverflowIcon();
        if (overflow != null) {
            Drawable wrapped = DrawableCompat.wrap(overflow.mutate());
            DrawableCompat.setTint(wrapped, color);
            binding.topAppBar.setOverflowIcon(wrapped);
        }
    }

    private void tintToolbarNavigationIcon() {
        Drawable nav = binding.topAppBar.getNavigationIcon();
        if (nav != null) {
            Drawable wrapped = DrawableCompat.wrap(nav.mutate());
            DrawableCompat.setTint(wrapped, ContextCompat.getColor(this, R.color.pm_text_primary));
            binding.topAppBar.setNavigationIcon(wrapped);
        }
    }
}
