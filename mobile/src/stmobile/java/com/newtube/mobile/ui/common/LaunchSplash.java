package com.newtube.mobile.ui.common;

import android.app.Activity;
import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.drawable.Animatable;
import android.view.ViewGroup;
import android.widget.ImageView;

import androidx.core.content.ContextCompat;

import com.liskovsoft.smartyoutubetv2.tv.R;

/**
 * STELLARTUNE(launch): the opening animation, played over Home's first frame once per process
 * (MeeTuneActivity calls {@link #play} in onCreate; a song opened cold - Android Auto, a link -
 * calls {@link #skip} first so it never covers playback). The default is STELLAR: the star mark
 * breathes in over the deep-space backdrop the launcher icon uses. Picked in Settings >
 * Customize theme > Launch animation. Not the system splash's animated icon: vivo's launcher
 * shows its own starting window and never plays it (YouTube animates in-app the same way).
 */
public final class LaunchSplash {
    public static final int OFF = 0;
    public static final int GLASS_TILE = 1;
    public static final int GLASS_SHADOW = 2;
    public static final int TRACE = 3;
    public static final int PILL = 4;
    public static final int RIPPLE = 5;
    public static final int ORIGINAL = 6;
    public static final int STELLAR = 7;
    private static final String PREFS = "launch_splash";
    private static final String STYLE = "style";
    private static final long PLAY_MS = 480; // every avd_splash_*'s length but the original's and stellar's
    private static final long ORIGINAL_MS = 800;
    private static final long STELLAR_MS = 560; // 40 ms start offset + the 520 ms scale-in
    private static final long FADE_MS = 180;
    private static boolean sPlayed;

    private LaunchSplash() {
    }

    public static int style(Context context) {
        return prefs(context).getInt(STYLE, STELLAR);
    }

    public static void setStyle(Context context, int style) {
        prefs(context).edit().putInt(STYLE, style).apply();
    }

    private static SharedPreferences prefs(Context context) {
        return context.getApplicationContext().getSharedPreferences(PREFS, Context.MODE_PRIVATE);
    }

    private static int drawable(int style) {
        switch (style) {
            case GLASS_SHADOW: return R.drawable.avd_splash_shadow;
            case TRACE: return R.drawable.avd_splash_trace;
            case PILL: return R.drawable.avd_splash_pill;
            case RIPPLE: return R.drawable.avd_splash_ripple;
            case ORIGINAL: return R.drawable.avd_splash_original;
            case STELLAR: return R.drawable.avd_splash_stellar;
            default: return R.drawable.avd_splash_glass;
        }
    }

    public static void skip() {
        sPlayed = true;
    }

    public static void play(Activity activity) {
        if (sPlayed) {
            return;
        }
        sPlayed = true;
        int style = style(activity);
        if (style == OFF) {
            return;
        }
        ImageView splash = new ImageView(activity);
        if (style == STELLAR) {
            // the app's own sky, the launcher icon's gradient, not the theme's background
            splash.setBackgroundResource(R.drawable.splash_bg_stellar);
        } else {
            splash.setBackgroundColor(ContextCompat.getColor(activity, R.color.mobile_color_background));
        }
        splash.setScaleType(ImageView.ScaleType.CENTER);
        splash.setImageResource(style == STELLAR ? AppIcon.mark(activity) : drawable(style)); // the picked mark
        splash.setClickable(true); // nothing under it takes a tap before it is gone
        ((ViewGroup) activity.getWindow().getDecorView()).addView(splash,
                new ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        if (style == STELLAR) { // the mark breathes in over the deep space, as the star did
            splash.setScaleX(0.55f);
            splash.setScaleY(0.55f);
            splash.animate().scaleX(1f).scaleY(1f).setStartDelay(40).setDuration(520)
                    .setInterpolator(Motion.STANDARD).start();
        } else {
            ((Animatable) splash.getDrawable()).start();
        }
        long play = style == ORIGINAL ? ORIGINAL_MS : (style == STELLAR ? STELLAR_MS : PLAY_MS);
        splash.animate().alpha(0f).setStartDelay(play)
                .setDuration(FADE_MS).setInterpolator(Motion.STANDARD)
                .withEndAction(() -> ((ViewGroup) splash.getParent()).removeView(splash));
    }
}
