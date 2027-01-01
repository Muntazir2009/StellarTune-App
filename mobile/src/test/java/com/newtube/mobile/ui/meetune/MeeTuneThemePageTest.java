package com.newtube.mobile.ui.meetune;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;

import android.app.Activity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import com.liskovsoft.smartyoutubetv2.tv.R;
import com.newtube.mobile.ui.common.Look;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.Shadows;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.ConscryptMode;

/**
 * STELLARTUNE(themes): the music app's own theme page - the themes show as swatches (the manga
 * ones included), picking one takes it live, and the tuned player styles start where each look
 * needs them (Signal and Aurora as the rounded card, the glass look edge to edge).
 */
@ConscryptMode(ConscryptMode.Mode.OFF)
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, application = android.app.Application.class)
public class MeeTuneThemePageTest {

    private Activity withThemePage() {
        org.robolectric.android.controller.ActivityController<Activity> screen = Robolectric.buildActivity(Activity.class);
        Activity activity = screen.get();
        activity.setTheme(R.style.Theme_NewTube);
        View page = MeeTuneSettings.page(activity, MeeTuneSettings.THEME, which -> { });
        screen.create();
        android.widget.FrameLayout root = new android.widget.FrameLayout(activity);
        root.setId(R.id.meetune_root);
        root.addView(page);
        activity.setContentView(root);
        screen.start().resume().visible();
        Shadows.shadowOf(activity.getMainLooper()).idle();
        return activity;
    }

    @Test
    public void themePageShowsTheThemesAsSwatches() {
        Activity activity = withThemePage();
        ViewGroup root = (ViewGroup) activity.findViewById(R.id.meetune_root);
        // every built-in theme's name is on the page, the two manga ones with it
        for (Look look : Look.builtIn(true)) {
            assertNotNull("swatch label for " + look.id, findText(root, look.name(activity)));
        }
        assertNotNull(findText(root, "Manga"));
        assertNotNull(findText(root, "Manga Night"));
    }

    @Test
    public void pickingAThemeTakesItLive() {
        Activity activity = withThemePage();
        Look night = null;
        for (Look look : Look.builtIn(true)) {
            if ("manganight".equals(look.id)) night = look;
        }
        assertNotNull(night);
        Look.set(activity, night);
        assertEquals("manganight", Look.current(activity).id);
        assertEquals(0xFF0B0E1A, Look.current(activity).page);
    }

    @Test
    public void theTunedStylesStartAsTheRoundedCardCover() {
        Activity activity = Robolectric.buildActivity(Activity.class).get();
        activity.setTheme(R.style.Theme_NewTube);
        MeeTune.prefs(activity).edit().clear().commit();

        MeeTune.setPlayerStyle(activity, MeeTune.STYLE_SIGNAL);
        assertEquals(MeeTune.ART_CARD, MeeTune.coverStyle(activity));
        MeeTune.setPlayerStyle(activity, MeeTune.STYLE_AURORA);
        assertEquals(MeeTune.ART_CARD, MeeTune.coverStyle(activity));
        MeeTune.setPlayerStyle(activity, MeeTune.STYLE_MEETUNE);
        assertEquals(MeeTune.ART_IMMERSIVE, MeeTune.coverStyle(activity));
        MeeTune.setPlayerStyle(activity, MeeTune.STYLE_MINIMAL);
        assertEquals(MeeTune.ART_IMMERSIVE, MeeTune.coverStyle(activity));
    }

    @Test
    public void signalForcesItsLookOnTheMinimalEngine() {
        Activity activity = Robolectric.buildActivity(Activity.class).get();
        activity.setTheme(R.style.Theme_NewTube);
        MeeTune.prefs(activity).edit().clear().commit();
        MeeTune.setPlayerStyle(activity, MeeTune.STYLE_SIGNAL);
        // no knobs of its own: the plain page, the capsule bar, a square cover with its handle
        assertEquals(MeeTune.THEME_DEFAULT, MeeTune.minimal(activity, MeeTune.MIN_THEME));
        assertEquals(MeeTune.SEEK_CAPSULE, MeeTune.minimal(activity, MeeTune.MIN_SEEK));
        assertEquals(0, MeeTune.minimal(activity, MeeTune.MIN_TALL));
        assertEquals(0, MeeTune.minimal(activity, MeeTune.MIN_HIDE_HANDLE));
    }

    private static TextView findText(View view, CharSequence text) {
        if (view instanceof TextView && text.toString().contentEquals(((TextView) view).getText())) {
            return (TextView) view;
        }
        if (view instanceof ViewGroup) {
            ViewGroup group = (ViewGroup) view;
            for (int i = 0; i < group.getChildCount(); i++) {
                TextView found = findText(group.getChildAt(i), text);
                if (found != null) return found;
            }
        }
        return null;
    }
}
