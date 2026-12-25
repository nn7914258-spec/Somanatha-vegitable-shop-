package com.somannth.pae.util;

import android.os.Handler;
import android.os.Looper;
import android.view.View;
import android.widget.TextView;

/**
 * Displays the top floating neon-bordered toast notification banner matching the original CSS .toast.
 */
public final class ToastHelper {

    private static final Handler HANDLER = new Handler(Looper.getMainLooper());
    private static Runnable pendingHide;

    private ToastHelper() {
    }

    public static void show(TextView banner, String message) {
        if (banner == null || message == null) {
            return;
        }
        if (pendingHide != null) {
            HANDLER.removeCallbacks(pendingHide);
        }
        banner.setText(message);
        banner.setVisibility(View.VISIBLE);
        banner.setTranslationY(-120f);
        banner.setAlpha(0f);
        banner.animate()
                .translationY(0f)
                .alpha(1f)
                .setDuration(260)
                .start();

        pendingHide = () -> banner.animate()
                .translationY(-120f)
                .alpha(0f)
                .setDuration(260)
                .withEndAction(() -> banner.setVisibility(View.GONE))
                .start();
        HANDLER.postDelayed(pendingHide, 2800);
    }
}
