package com.newtube.mobile.ui.meetune;

import androidx.annotation.Nullable;

import java.util.Locale;

/**
 * STELLARTUNE(trim): the canvas - the looped moving cover, from Spotify, a community index or a cut
 * of the song's own music video - is gone. What stays here are the song-matching helpers the rest
 * of the app shares: matching a song by its name and artist (the video-song twin, add-ons), reading
 * a length like "3:45".
 */
public final class MeeTuneCanvas {
    private MeeTuneCanvas() {
    }

    static boolean sameTitle(String want, String got) {
        return !want.isEmpty() && !got.isEmpty() && (want.equals(got) || want.startsWith(got + " ") || got.startsWith(want + " "))
                && Math.abs(want.length() - got.length()) <= 12;
    }

    /** {@code part} as whole words of {@code text} ("her" is in "her love", not in "mother"). */
    static boolean words(String text, String part) {
        return (" " + text + " ").contains(" " + part + " ");
    }

    /** Lower case, no "(...)"/"[...]", no "feat. ...", letters and digits only, single spaces. */
    static String normal(@Nullable String text) {
        if (text == null) return "";
        String s = text.toLowerCase(Locale.ROOT)
                .replaceAll("\\([^)]*\\)|\\[[^]]*]", " ")
                .replaceAll("\\s(feat\\.?|ft\\.?|featuring)\\s.*$", " ")
                .replaceAll("[^\\p{L}\\p{N}]+", " ");
        return s.trim();
    }

    /** "3:45" or "1:02:03" in ms; 0 when unknown. */
    static long durationMs(@Nullable String text) {
        if (text == null || !text.matches("\\d+(:\\d{1,2}){1,2}")) return 0;
        long seconds = 0;
        for (String part : text.split(":")) seconds = seconds * 60 + Long.parseLong(part);
        return seconds * 1000;
    }
}
