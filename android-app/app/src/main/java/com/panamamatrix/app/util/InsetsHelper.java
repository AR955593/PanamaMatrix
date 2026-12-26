package com.panamamatrix.app.util;

import android.app.Activity;
import android.content.res.Configuration;
import android.view.View;

import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.core.view.WindowInsetsControllerCompat;

/**
 * Edge-to-edge WindowInsets helper preventing status bar, display cutout,
 * navigation bar, and IME keyboard overlap, and setting light/dark system bar icons.
 */
public final class InsetsHelper {

    private InsetsHelper() {}

    public static void enableEdgeToEdge(Activity activity) {
        WindowCompat.setDecorFitsSystemWindows(activity.getWindow(), false);
        int nightFlags = activity.getResources().getConfiguration().uiMode & Configuration.UI_MODE_NIGHT_MASK;
        boolean isDark = (nightFlags == Configuration.UI_MODE_NIGHT_YES);
        WindowInsetsControllerCompat controller = new WindowInsetsControllerCompat(
                activity.getWindow(), activity.getWindow().getDecorView());
        controller.setAppearanceLightStatusBars(!isDark);
        controller.setAppearanceLightNavigationBars(!isDark);
    }

    public static void applyTopAndBottomInsets(View topView, View bottomView) {
        final int origTopPad = topView.getPaddingTop();
        final int origLeftPad = topView.getPaddingLeft();
        final int origRightPad = topView.getPaddingRight();

        ViewCompat.setOnApplyWindowInsetsListener(topView, (v, windowInsets) -> {
            Insets bars = windowInsets.getInsets(
                    WindowInsetsCompat.Type.statusBars() | WindowInsetsCompat.Type.displayCutout());
            v.setPadding(
                    origLeftPad + bars.left,
                    origTopPad + bars.top,
                    origRightPad + bars.right,
                    v.getPaddingBottom()
            );
            return windowInsets;
        });

        if (bottomView != null) {
            final int origBottomPad = bottomView.getPaddingBottom();
            ViewCompat.setOnApplyWindowInsetsListener(bottomView, (v, windowInsets) -> {
                Insets nav = windowInsets.getInsets(WindowInsetsCompat.Type.navigationBars());
                v.setPadding(v.getPaddingLeft(), v.getPaddingTop(), v.getPaddingRight(), origBottomPad + nav.bottom);
                return windowInsets;
            });
        }
    }

    public static void applyFullScreenInsets(View rootView) {
        final int origLeft = rootView.getPaddingLeft();
        final int origTop = rootView.getPaddingTop();
        final int origRight = rootView.getPaddingRight();
        final int origBottom = rootView.getPaddingBottom();

        ViewCompat.setOnApplyWindowInsetsListener(rootView, (v, windowInsets) -> {
            Insets sys = windowInsets.getInsets(
                    WindowInsetsCompat.Type.systemBars()
                            | WindowInsetsCompat.Type.displayCutout()
                            | WindowInsetsCompat.Type.ime());
            v.setPadding(origLeft + sys.left, origTop + sys.top, origRight + sys.right, origBottom + sys.bottom);
            return WindowInsetsCompat.CONSUMED;
        });
    }
}
