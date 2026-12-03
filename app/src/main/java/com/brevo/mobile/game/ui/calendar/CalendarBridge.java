package com.brevo.mobile.game.ui.calendar;

import android.app.Activity;
import android.util.Log;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.MainThread;

import java.lang.ref.WeakReference;

public final class CalendarBridge {

    private static WeakReference<Activity> lastActivity = new WeakReference<>(null);
    private static CalendarController controller;

    private CalendarBridge() {}

    // JNI
    private static native void nativeSendCalendarTake();
    private static native void nativeSendCalendarHide();

    @MainThread
    public static void show(Activity activity, int hours, int day, int canTake) {
        if (activity == null) return;

        activity.runOnUiThread(() -> {
            try {
                View root = activity.findViewById(android.R.id.content);
                if (root == null) return;

                if (controller == null) {
                    controller = new CalendarController(activity);
                    controller.init();

                    controller.setListener(new CalendarController.Listener() {
                        @Override
                        public void onClose() {
                            nativeSendCalendarHide();
                            hide(activity);
                        }

                        @Override
                        public void onTake() {
                            nativeSendCalendarTake();
                        }
                    });
                }

                controller.update(hours, day, canTake != 0);
                controller.show();

                lastActivity = new WeakReference<>(activity);

            } catch (Throwable t) {
                Log.e("CalendarBridge", "show error", t);
            }
        });
    }

    @MainThread
    public static void hide(Activity activity) {
        if (activity == null) return;

        activity.runOnUiThread(() -> {
            if (controller != null) {
                controller.hide();
            }
            controller = null;
            lastActivity = new WeakReference<>(null);
        });
    }

    @MainThread
    public static void updateData(Activity activity, int hours, int day, int canTake) {
        if (activity == null) return;

        activity.runOnUiThread(() -> {
            if (controller != null) {
                controller.update(hours, day, canTake != 0);
            }
        });
    }

    @MainThread
    public static void onTakeResult(Activity activity, int ok) {
        if (activity == null) return;

        activity.runOnUiThread(() -> {
            Log.d("CalendarBridge", "Take result: " + ok);
        });
    }
}