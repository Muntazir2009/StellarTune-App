package com.newtube.mobile;

import android.content.Context;

import com.liskovsoft.mediaserviceinterfaces.data.MediaItemFormatInfo;
import com.liskovsoft.sharedutils.okhttp.OkHttpManager;
import com.liskovsoft.sharedutils.prefs.GlobalPreferences;
import com.liskovsoft.youtubeapi.service.YouTubeMediaItemService;

import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.LooperMode;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

/**
 * STELLARTUNE(diagnosis): headless probe of the /player data layer that song playback rides on
 * (MusicApi -> PlaybackPresenter -> getFormatInfoObserve -> Media3SourceFactory). Fetches a
 * real /player answer for a known song and prints which link families came back.
 *
 * <p>Robolectric runs the test method ON the (paused) main looper thread; blockingSubscribe
 * there would deadlock the network callback's hop back to main. So the fetch runs on a worker
 * while this thread pumps the looper.</p>
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = {34})
@LooperMode(LooperMode.Mode.PAUSED)
public class PlayerProbeTest {
    @Before
    public void init() {
        Context ctx = RuntimeEnvironment.getApplication();
        GlobalPreferences.instance(ctx);
        OkHttpManager.setPreferHttp2(true); // what MobileMainApplication's static init pins
    }

    @Test
    public void songFormatsArrive() throws Exception {
        String videoId = "dQw4w9WgXcQ"; // a song, always available
        ExecutorService exec = Executors.newSingleThreadExecutor();
        Future<List<String>> future = exec.submit((Callable<List<String>>) () -> {
            List<String> lines = new ArrayList<>();
            try {
                List<MediaItemFormatInfo> got = new ArrayList<>();
                List<Throwable> bad = new ArrayList<>();
                YouTubeMediaItemService.instance()
                        .getFormatInfoObserve(videoId)
                        .blockingSubscribe(got::add, bad::add);
                if (!bad.isEmpty()) {
                    Throwable e = bad.get(0);
                    lines.add("PROBE: error=" + e);
                    Throwable cause = e;
                    while (cause != null) { // the whole chain: Retrofit -> OkHttp -> TLS/HTTP
                        lines.add("PROBE: caused by " + cause.getClass().getName() + ": " + cause.getMessage());
                        cause = cause.getCause();
                    }
                    return lines;
                }
                if (got.isEmpty()) {
                    lines.add("PROBE: /player returned nothing (no value, no error)");
                    return lines;
                }
                MediaItemFormatInfo info = got.get(0);
                lines.add("PROBE: videoId=" + videoId
                        + " dash=" + info.containsDashFormats()
                        + " hls=" + info.containsHlsUrl()
                        + " urlList=" + info.containsUrlFormats()
                        + " live=" + info.isLive()
                        + " unplayable=" + info.isUnplayable()
                        + " botCheck=" + info.isBotCheckRequired()
                        + " adaptiveFormats=" + (info.getAdaptiveFormats() != null ? info.getAdaptiveFormats().size() : 0));
            } catch (Throwable t) {
                lines.add("PROBE: threw " + t);
            }
            return lines;
        });

        // Pump the paused main looper (the chain hops through it) while waiting for the worker.
        List<String> lines = null;
        long deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(90);
        android.os.Looper main = RuntimeEnvironment.getApplication().getMainLooper();
        org.robolectric.shadows.ShadowLooper shadow = org.robolectric.Shadows.shadowOf(main);
        while (System.nanoTime() < deadline) {
            try { shadow.idle(); } catch (IllegalStateException ignored) { }
            if (future.isDone()) {
                lines = future.get(5, TimeUnit.SECONDS);
                break;
            }
            Thread.sleep(50);
        }
        exec.shutdownNow();
        if (lines == null) {
            throw new AssertionError("probe timed out after 90s (the fetch never completed)");
        }
        for (String line : lines) {
            System.out.println(line);
        }
        boolean ok = lines.stream().anyMatch(l -> l.startsWith("PROBE: videoId="));
        if (!ok) {
            throw new AssertionError(String.join("\n", lines));
        }
        // A usable answer must carry at least one playable link family.
        String summary = lines.stream().filter(l -> l.startsWith("PROBE: videoId=")).findFirst().orElse("");
        if (!summary.contains("dash=true") && !summary.contains("hls=true") && !summary.contains("urlList=true")) {
            throw new AssertionError("no playable link family: " + summary);
        }
    }
}
