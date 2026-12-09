package com.vagabound.ui;

import android.view.View;
import android.view.animation.DecelerateInterpolator;
import android.view.animation.LinearInterpolator;

/**
 * Low-RAM TV motion helpers (API 24 compatible):
 * - 100ms focus-snap scale & subtle Z-lift on D-pad focus
 * - Gentle ambient backdrop motion without allocating extra bitmaps
 */
public final class NoireMotion {
    private static final DecelerateInterpolator FOCUS_INTERPOLATOR = new DecelerateInterpolator(1.6f);

    private NoireMotion() {}

    public static void attachFocusScale(final View target, final float focusedScale) {
        if (target == null) return;
        target.setOnFocusChangeListener((v, hasFocus) -> {
            float scale = hasFocus ? focusedScale : 1.0f;
            float z = hasFocus ? 6f : 0f;
            v.animate()
                    .scaleX(scale)
                    .scaleY(scale)
                    .translationZ(z)
                    .setDuration(110)
                    .setInterpolator(FOCUS_INTERPOLATOR)
                    .start();
        });
    }

    public static void startHeroAmbientDrift(final View backdrop) {
        if (backdrop == null) return;
        backdrop.animate().cancel();
        backdrop.setScaleX(1.0f);
        backdrop.setScaleY(1.0f);
        backdrop.setTranslationX(0f);
        backdrop.animate()
                .scaleX(1.06f)
                .scaleY(1.06f)
                .translationX(-14f)
                .setDuration(14000)
                .setInterpolator(new LinearInterpolator())
                .withEndAction(() -> {
                    if (backdrop.getWindowToken() != null) {
                        backdrop.animate()
                                .scaleX(1.0f)
                                .scaleY(1.0f)
                                .translationX(0f)
                                .setDuration(14000)
                                .setInterpolator(new LinearInterpolator())
                                .start();
                    }
                })
                .start();
    }

    public static void stopHeroAmbientDrift(final View backdrop) {
        if (backdrop != null) {
            backdrop.animate().cancel();
        }
    }
}
