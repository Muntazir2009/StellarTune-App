package com.newtube.mobile.ui.meetune;

import android.content.Context;

import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.ConscryptMode;

import java.util.ArrayList;
import java.util.List;

/**
 * STELLARTUNE(bug #2: "Speed dial doesn't work"): the live probe fetches the real YouTube Music
 * Home page with the app's own MusicApi (signed out, visitor) and prints every shelf with its
 * dial flag - it showed the cause: signed out, Home carries no Listen-again/strapline shelf at
 * all, so the old dial restyled nothing. The regression tests pin the fix: the dial is built
 * from the phone's own play History whenever the server serves no dial shelf of its own.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = {34})
@ConscryptMode(ConscryptMode.Mode.OFF)
public class HomeShelvesProbeTest {
    private Context context;

    @Before
    public void init() {
        context = RuntimeEnvironment.getApplication();
        MeeTune.prefs(context).edit().clear().commit();
    }

    private void seedHistory(String... videoIds) {
        StringBuilder json = new StringBuilder("[");
        for (int i = 0; i < videoIds.length; i++) {
            if (i > 0) json.append(',');
            json.append("{\"v\":\"").append(videoIds[i]).append("\",\"t\":\"Song ").append(i + 1)
                    .append("\",\"a\":\"Artist\",\"art\":null}");
        }
        json.append(']');
        MeeTune.prefs(context).edit().putString("history", json.toString()).commit();
    }

    private List<MusicApi.Shelf> plainShelves() {
        List<MusicApi.Shelf> shelves = new ArrayList<>();
        MusicApi.Shelf plain = new MusicApi.Shelf();
        plain.title = "Your fav decades, on repeat!";
        shelves.add(plain);
        return shelves;
    }

    /** The live probe: what Home actually answers today, and whether any shelf is dialable. */
    @Test
    public void shelvesArriveAndDialDetectionPrints() throws Exception {
        MusicApi.HomePage page = MusicApi.home(context, null, null);
        List<MusicApi.Shelf> shelves = page.shelves;
        System.out.println("PROBE: shelves=" + shelves.size() + " chips=" + page.chips.size());
        int dialable = 0;
        for (MusicApi.Shelf shelf : shelves) {
            System.out.println("PROBE: shelf '" + shelf.title + "' items=" + shelf.items.size()
                    + " dial=" + shelf.dial + " strapline=" + shelf.strapline);
            if (shelf.dial) dialable++;
        }
        if (shelves.isEmpty()) {
            throw new AssertionError("Home returned no shelves - the page is broken outright");
        }
        System.out.println("PROBE: dialable shelves=" + dialable);
    }

    /** The toggle off: nothing is built, Home stays as it was. */
    @Test
    public void speedDialOffBuildsNothing() {
        seedHistory("a", "b");
        org.junit.Assert.assertNull(MeeTune.speedDialShelf(context, plainShelves()));
    }

    /** The fix's heart: toggle on, History has songs, the server served no dial shelf - the dial
     * is built from History, newest first, and marked dial so the adapter pages it as tiles. */
    @Test
    public void speedDialOnBuildsFromHistoryWhenServerServesNone() {
        MeeTune.setSpeedDial(context, true);
        seedHistory("a", "b", "c");
        MusicApi.Shelf dial = MeeTune.speedDialShelf(context, plainShelves());
        org.junit.Assert.assertNotNull(dial);
        org.junit.Assert.assertTrue(dial.dial);
        org.junit.Assert.assertEquals("Listen again", dial.title);
        org.junit.Assert.assertEquals(3, dial.items.size());
        org.junit.Assert.assertEquals("a", dial.items.get(0).videoId); // newest first
        org.junit.Assert.assertEquals("c", dial.items.get(2).videoId);
    }

    /** A server dial shelf (signed-in Home's Listen again) is used as-is; nothing is doubled. */
    @Test
    public void servedDialShelfWinsOverTheLocalOne() {
        MeeTune.setSpeedDial(context, true);
        seedHistory("a");
        List<MusicApi.Shelf> shelves = plainShelves();
        MusicApi.Shelf served = new MusicApi.Shelf();
        served.dial = true;
        served.title = "Listen again";
        shelves.add(served);
        org.junit.Assert.assertNull(MeeTune.speedDialShelf(context, shelves));
    }

    /** Nothing played yet (a brand-new install): no dial, no empty row. */
    @Test
    public void emptyHistoryBuildsNothing() {
        MeeTune.setSpeedDial(context, true);
        org.junit.Assert.assertNull(MeeTune.speedDialShelf(context, plainShelves()));
    }

    /** Two pages of nine: a long History is capped, the pages stay glanceable. */
    @Test
    public void longHistoryCapsAtEighteenTiles() {
        MeeTune.setSpeedDial(context, true);
        String[] ids = new String[25];
        StringBuilder json = new StringBuilder("[");
        for (int i = 0; i < ids.length; i++) {
            if (i > 0) json.append(',');
            json.append("{\"v\":\"s").append(i).append("\",\"t\":\"S\",\"a\":\"A\",\"art\":null}");
        }
        json.append(']');
        MeeTune.prefs(context).edit().putString("history", json.toString()).commit();
        MusicApi.Shelf dial = MeeTune.speedDialShelf(context, plainShelves());
        org.junit.Assert.assertNotNull(dial);
        org.junit.Assert.assertEquals(18, dial.items.size());
    }
}
