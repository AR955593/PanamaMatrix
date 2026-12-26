package com.panamamatrix.app.util;

import android.animation.ValueAnimator;
import android.view.View;
import android.view.animation.DecelerateInterpolator;
import android.widget.TextView;

/**
 * Purposeful FinTech motion helpers respecting system reduced-motion settings.
 */
public final class MotionHelper {

    private MotionHelper() {}

    public static void revealCard(View view) {
        if (view.getVisibility() != View.VISIBLE) {
            view.setVisibility(View.VISIBLE);
        }
        if (!ValueAnimator.areAnimatorsEnabled()) {
            view.setAlpha(1f);
            view.setTranslationY(0f);
            return;
        }
        view.setAlpha(0f);
        view.setTranslationY(18f);
        view.animate()
                .alpha(1f)
                .translationY(0f)
                .setDuration(240L)
                .setInterpolator(new DecelerateInterpolator())
                .start();
    }

    public static void animateMonetaryValue(
            TextView tv,
            double targetValue,
            String currencyCode,
            int precision,
            boolean indianGrouping) {
        if (!ValueAnimator.areAnimatorsEnabled() || !Double.isFinite(targetValue)) {
            tv.setText(CurrencyManager.formatAnalytical(targetValue, currencyCode, precision, indianGrouping));
            return;
        }
        ValueAnimator anim = ValueAnimator.ofFloat(0f, 1f);
        anim.setDuration(450L);
        anim.setInterpolator(new DecelerateInterpolator());
        anim.addUpdateListener(a -> {
            float f = (float) a.getAnimatedValue();
            double current = targetValue * f;
            tv.setText(CurrencyManager.formatAnalytical(current, currencyCode, precision, indianGrouping));
        });
        anim.start();
    }
}
