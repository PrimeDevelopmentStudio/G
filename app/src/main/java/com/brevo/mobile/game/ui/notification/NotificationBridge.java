package com.brevo.mobile.game.ui.notification;

import android.app.Activity;

import com.nvidia.devtech.NvEventQueueActivity;

public final class NotificationBridge {
    public static final int TYPE_SUCCESS = 0;
    public static final int TYPE_ERROR = 1;
    public static final int TYPE_WARNING = 2;

    private NotificationBridge() {}

    public static void show(Activity activity, int type, String text, int durationMs) {
        if (!(activity instanceof NvEventQueueActivity)) return;
        NvEventQueueActivity act = (NvEventQueueActivity) activity;
        act.runOnUiThread(() -> act.showPremiumNotification(type, text, durationMs));
    }

    public static void updateData(Activity activity, int type, String text, int durationMs) {
        if (!(activity instanceof NvEventQueueActivity)) return;
        NvEventQueueActivity act = (NvEventQueueActivity) activity;
        act.runOnUiThread(() -> act.updatePremiumNotification(type, text, durationMs));
    }

    public static void hide(Activity activity) {
        if (!(activity instanceof NvEventQueueActivity)) return;
        NvEventQueueActivity act = (NvEventQueueActivity) activity;
        act.runOnUiThread(act::hidePremiumNotification);
    }
}
