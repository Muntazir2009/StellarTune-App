package com.newtube.mobile.ui.settings;

import android.app.Activity;
import android.content.Context;
import android.os.Handler;
import android.os.Looper;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.liskovsoft.mediaserviceinterfaces.data.MediaItemFormatInfo;
import com.liskovsoft.sharedutils.helpers.MessageHelpers;
import com.liskovsoft.youtubeapi.service.YouTubeMediaItemService;
import com.liskovsoft.smartyoutubetv2.tv.R;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

/**
 * STELLARTUNE(diagnostic): one-tap check of the whole song pipeline's data half, run on THIS
 * phone: it fetches a real /player answer for a stable test song through the app's own client
 * (the same chain a song tap rides) and shows what came back - which link families, how fast,
 * or the exact network error, or that the request never returned (the "stuck at 0:00" case).
 * Read the dialog to whoever is helping: it names the failing stage in one line.
 */
public final class DiagnosticRun {
    private static final String TEST_SONG = "dQw4w9WgXcQ"; // stable, always available
    private static final long TIMEOUT_S = 30;

    private DiagnosticRun() {}

    public static void start(Activity activity) {
        Context context = activity != null ? activity : null;
        if (context == null) return;
        MessageHelpers.showLongMessage(context, context.getString(R.string.stellartune_diag_running));
        Handler ui = new Handler(Looper.getMainLooper());
        long startedAt = System.currentTimeMillis();
        ScheduledExecutorService exec = Executors.newSingleThreadScheduledExecutor();
        List<String> lines = new ArrayList<>();
        final boolean[] done = {false};

        exec.execute(() -> {
            try {
                List<MediaItemFormatInfo> got = new ArrayList<>();
                List<Throwable> bad = new ArrayList<>();
                YouTubeMediaItemService.instance()
                        .getFormatInfoObserve(TEST_SONG)
                        .blockingSubscribe(got::add, bad::add);
                long ms = System.currentTimeMillis() - startedAt;
                if (!bad.isEmpty()) {
                    lines.add(context.getString(R.string.stellartune_diag_failed, ms / 1000f));
                    Throwable cause = bad.get(0);
                    int depth = 0;
                    while (cause != null && depth < 4) { // the real network reason at the bottom
                        lines.add("\u2022 " + cause.getClass().getSimpleName() + ": " + cause.getMessage());
                        cause = cause.getCause();
                        depth++;
                    }
                } else if (got.isEmpty()) {
                    lines.add(context.getString(R.string.stellartune_diag_empty, ms / 1000f));
                } else {
                    MediaItemFormatInfo info = got.get(0);
                    lines.add(context.getString(R.string.stellartune_diag_ok, ms / 1000f));
                    lines.add(context.getString(R.string.stellartune_diag_dash, info.containsDashFormats())
                            + "  ·  HLS: " + info.containsHlsUrl()
                            + "  ·  " + context.getString(R.string.stellartune_diag_formats,
                            info.getAdaptiveFormats() != null ? info.getAdaptiveFormats().size() : 0));
                    if (info.isUnplayable()) lines.add(context.getString(R.string.stellartune_diag_unplayable));
                    if (info.isBotCheckRequired()) lines.add(context.getString(R.string.stellartune_diag_bot));
                }
            } catch (Throwable t) {
                lines.add(context.getString(R.string.stellartune_diag_error) + "\n\u2022 " + t);
            }
            done[0] = true;
        });

        // The timeout arm: if the fetch never returns, that IS the finding (the 0:00 symptom).
        exec.schedule(() -> {
            if (!done[0]) {
                done[0] = true;
                lines.add(context.getString(R.string.stellartune_diag_timeout, TIMEOUT_S));
            }
        }, TIMEOUT_S, TimeUnit.SECONDS);

        Runnable show = () -> {
            if (activity.isFinishing() || activity.isDestroyed()) return;
            StringBuilder text = new StringBuilder();
            for (String line : lines) text.append(line).append("\n");
            new MaterialAlertDialogBuilder(activity, R.style.MobileAlertDialog)
                    .setTitle(R.string.stellartune_diag_title)
                    .setMessage(text.toString().trim())
                    .setPositiveButton(android.R.string.ok, null)
                    .show();
        };

        // Poll until the answer (or the timeout) is in, then show it on the UI thread.
        ui.postDelayed(new Runnable() {
            @Override
            public void run() {
                if (done[0]) {
                    ui.post(show);
                    exec.shutdownNow();
                } else if (System.currentTimeMillis() - startedAt < (TIMEOUT_S + 5) * 1000) {
                    ui.postDelayed(this, 250);
                }
            }
        }, 250);
    }
}
