package com.newtube.mobile.ui.playback;

import android.content.Context;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

/**
 * STELLARTUNE(trim): what survived the lock-screen music feature - the word-synced lyrics data the
 * player's karaoke-style lyrics and {@link MeeTuneLockLyrics} run on: a song's {@link Words}, built
 * from the shared {@code Lyrics} answer, and the two looks that read per-word timing
 * ({@code size} and {@code align} are the player's own lyrics settings now).
 */
public final class WordLyrics {
    private WordLyrics() {}

    /** The lyrics prefs the word rendering still reads (moved from the lock screen's set). */
    public static final String LYRICS_SIZE = "meetune_word_lyrics_size";
    public static final String LYRICS_ALIGN = "meetune_word_lyrics_align";

    public static int get(Context context, String key) {
        return prefs(context).getInt(key, key.equals(LYRICS_SIZE) ? 32 : 0);
    }

    private static android.content.SharedPreferences prefs(Context context) {
        return context.getSharedPreferences("meetune", Context.MODE_PRIVATE);
    }

    /** A song's words for {@link MeeTuneLockLyrics}. */
    public static final class Words {
        public final CharSequence[] lines;
        /** Each line's start in ms, null when they are not timed. */
        @Nullable public final long[] times;
        /** Per line its words as {start ms, end ms, first letter, letter after the last}; null, or a null line, without. */
        @Nullable public final long[][][] words;

        public Words(@NonNull CharSequence[] lines, @Nullable long[] times, @Nullable long[][][] words) {
            this.lines = lines;
            this.times = times;
            this.words = words;
        }
    }

    /** The player's lyrics in the word form, sooner by the song's Lyrics offset. */
    @Nullable
    public static Words words(@Nullable Lyrics lyrics, boolean romanized, long offset) {
        if (lyrics == null || lyrics.lines.isEmpty()) return null;
        int count = lyrics.lines.size();
        CharSequence[] lines = new CharSequence[count];
        long[][][] words = lyrics.words != null ? new long[count][][] : null;
        for (int i = 0; i < count; i++) {
            lines[i] = lyrics.text(i, romanized);
            if (words != null) words[i] = words(lyrics, i, offset);
        }
        long[] times = lyrics.times != null ? lyrics.times.clone() : null;
        for (int i = 0; times != null && i < times.length; i++) times[i] -= offset;
        return new Words(lines, times, words);
    }

    /** One line's words, as {start ms, end ms, first letter, letter after the last}; null when they are not timed. */
    @Nullable
    public static long[][] words(Lyrics lyrics, int line, long offset) {
        Lyrics.Word[] in = lyrics.words != null && line < lyrics.words.length ? lyrics.words[line] : null;
        if (in == null || in.length == 0) return null;
        long[][] words = new long[in.length][];
        for (int w = 0; w < in.length; w++) words[w] = new long[] {in[w].at - offset, in[w].end - offset, in[w].from, in[w].to};
        return words;
    }
}
