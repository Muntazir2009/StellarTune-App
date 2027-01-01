package com.newtube.mobile.ui.common;

import android.app.Activity;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.os.Build;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;

/**
 * STELLARTUNE(smooth themes): a theme picked fades in over the old one instead of snapping. The
 * screen as it is becomes an overlay, the theme is laid under it, and the overlay melts away.
 */
public final class SmoothTheme {
    private static final long FADE_MS = 360;

    private SmoothTheme() {
    }

    /** {@code screen} as it looks now, over whatever is laid in under it as the theme changes. */
    public static void snap(Activity screen) {
        if (screen == null || screen.isFinishing()) return;
        View decor = screen.getWindow() != null ? screen.getWindow().getDecorView() : null;
        if (decor == null || decor.getWidth() == 0 || decor.getHeight() == 0) return;
        Bitmap shot;
        try {
            shot = Bitmap.createBitmap(decor.getWidth(), decor.getHeight(), Bitmap.Config.ARGB_8888);
        } catch (Throwable e) {
            return; // a huge screen at the wrong moment: snap instead of melt
        }
        Canvas canvas = new Canvas(shot);
        try {
            decor.draw(canvas); // what shows now, whole
        } catch (Throwable t) {
            shot.recycle();
            return;
        }
        final ImageView overlay = new ImageView(screen);
        overlay.setImageBitmap(shot);
        overlay.setClickable(true); // nothing takes a tap under it while it is over everything
        ViewGroup parent = (ViewGroup) decor;
        screen.runOnUiThread(() -> {
            try {
                parent.addView(overlay, new ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.MATCH_PARENT));
            } catch (IllegalStateException ignored) {
                shot.recycle();
                return;
            }
            overlay.post(() -> {
                overlay.animate().alpha(0f).setDuration(FADE_MS)
                        .setInterpolator(Motion.STANDARD)
                        .withEndAction(() -> {
                            if (overlay.getParent() instanceof ViewGroup) {
                                ((ViewGroup) overlay.getParent()).removeView(overlay);
                            }
                            shot.recycle();
                        }).start();
            });
        });
    }
}
