package com.newtube.mobile.ui.settings;

import android.content.Context;
import android.content.Intent;
import android.os.Build;
import android.provider.Settings;

import com.liskovsoft.smartyoutubetv2.tv.R;
import com.newtube.mobile.ui.playback.BackgroundPlay;
import java.util.ArrayList;
import java.util.List;



/**
 * MEETUBE(issue #239): Settings > Notifications - new uploads on or off, how often they are checked,
 * which channels ring (the same bell as beside Subscribed on a channel page), and what keeps the
 * checks running with MeeTube closed.
 */
final class NotificationPages {
    private NotificationPages() {
    }

    static SettingsPages.Page notifications(Context context) {
        List<SettingsRow> rows = new ArrayList<>();

        rows.add(SettingsRow.header(context.getString(R.string.mobile_settings_notify_reliable)));
        rows.add(SettingsRow.action(0, context.getString(R.string.mobile_settings_notify_background),
                () -> context.getString(BackgroundPlay.isExempt(context)
                        ? R.string.mobile_settings_notify_background_on : R.string.mobile_settings_notify_background_off),
                page -> BackgroundPlay.request(page.requireActivity())));
        rows.add(SettingsRow.action(context.getString(R.string.mobile_settings_notify_system),
                context.getString(R.string.mobile_settings_notify_system_summary), page -> {
                    Intent intent = Build.VERSION.SDK_INT >= 26
                            ? new Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                            .putExtra(Settings.EXTRA_APP_PACKAGE, context.getPackageName())
                            : new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                            android.net.Uri.parse("package:" + context.getPackageName()));
                    try {
                        page.startActivity(intent);
                    } catch (RuntimeException ignored) {
                        // no such settings screen on this build
                    }
                }));
        rows.add(SettingsRow.note(context.getString(R.string.mobile_settings_notify_note)));

        return new SettingsPages.Page(context.getString(R.string.mobile_settings_notifications), rows);
    }

    static CharSequence summary(Context context) {
        return context.getString(R.string.mobile_settings_notifications);
    }


}
