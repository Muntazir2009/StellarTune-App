package com.liskovsoft.smartyoutubetv2.common.app.models.data;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;

import android.app.Application;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.ConscryptMode;

/**
 * STELLARTUNE(bug #1: "Play next" must only insert after the current one):
 * a manually queued song (Play next) must land between the current song and the rest of the
 * queue, and nothing else about the queue may change - not the order, not the rest, not the
 * queue's own next pick. The player advances by setCurrent() (see VideoLoaderController.loadVideo),
 * so the invariant is checked across that hand-off too.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 28, manifest = Config.NONE, application = Application.class)
@ConscryptMode(ConscryptMode.Mode.OFF)
public class PlaylistPlayNextTest {
    private Playlist playlist;

    @Before
    public void setUp() {
        playlist = Playlist.instance();
        playlist.clear();
    }

    @After
    public void tearDown() {
        playlist.clear();
    }

    private static Video video(String id) {
        Video video = new Video();
        video.videoId = id;
        return video;
    }

    private void seed() {
        // A tap-built music queue: current A, then B and C after it.
        playlist.clear();
        playlist.setCurrent(video("A"));
        playlist.add(video("B"));
        playlist.add(video("C"));
        playlist.setCurrent(video("A"));
    }

    @Test
    public void playNextInsertsAfterCurrentAndLeavesTheRest() {
        seed();
        assertEquals("A", playlist.getCurrent().videoId);
        assertEquals("B", playlist.getNext().videoId);

        playlist.next(video("X"));

        assertEquals("A", playlist.getCurrent().videoId);
        assertEquals("X is the next to play", "X", playlist.getNext().videoId);

        // The rest is unchanged, in order.
        java.util.List<Video> after = playlist.getAllAfterCurrent();
        assertEquals(3, after.size());
        assertEquals("X", after.get(0).videoId);
        assertEquals("B", after.get(1).videoId);
        assertEquals("C", after.get(2).videoId);
    }

    @Test
    public void afterTheInsertedSongPlaysTheOldOrderResumes() {
        seed();
        playlist.next(video("X"));

        // The player plays X (that is what loadVideo's setCurrent does).
        playlist.setCurrent(video("X"));

        assertEquals("X", playlist.getCurrent().videoId);
        assertEquals("B", playlist.getNext().videoId);
        playlist.setCurrent(video("B"));
        assertEquals("C", playlist.getNext().videoId);
    }

    @Test
    public void playNextWhileNothingPlaysStillPlaysWhenASongStarts() {
        playlist.clear();
        playlist.next(video("X")); // nothing playing yet
        playlist.add(video("A")); // the first tapped song starts
        playlist.setCurrent(video("A"));
        assertEquals("A", playlist.getCurrent().videoId);
        assertEquals("X", playlist.getNext().videoId);
    }

    @Test
    public void twoPlayNextsStackNewestNearestTheCurrentSong() {
        // YouTube semantics: each "Play next" lands directly after the CURRENT song, so the
        // newest pick is the immediate next; earlier picks follow it, then the untouched rest.
        seed();
        playlist.next(video("X"));
        playlist.next(video("Y"));
        java.util.List<Video> after = playlist.getAllAfterCurrent();
        assertEquals(4, after.size());
        assertEquals("Y", after.get(0).videoId);
        assertEquals("X", after.get(1).videoId);
        assertEquals("B", after.get(2).videoId);
        assertEquals("C", after.get(3).videoId);
    }

    @Test
    public void reQueuingAnAlreadyQueuedSongMovesOnlyThatSong() {
        seed();
        playlist.next(video("X"));
        playlist.next(video("B")); // B is already in the queue, after A

        // B moves to the slot right after A; X and C keep their relative order.
        java.util.List<Video> after = playlist.getAllAfterCurrent();
        assertEquals(3, after.size());
        assertEquals("B", after.get(0).videoId);
        assertEquals("X", after.get(1).videoId);
        assertEquals("C", after.get(2).videoId);
    }
}
