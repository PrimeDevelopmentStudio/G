package com.brevo.mobile.game.ui.death;

import android.app.Activity;

import com.nvidia.devtech.NvEventQueueActivity;

public final class DeathBridge {
    private DeathBridge() {
    }

    public static void show(Activity activity,
                            String title,
                            String description,
                            String killer,
                            String weapon,
                            String reason,
                            int canCallMedic,
                            int medicCalled,
                            int medicWait,
                            int canHospital,
                            int hospitalWait,
                            int canSkipWait,
                            int skipUsed) {
        NvEventQueueActivity.showDeathScreenUi(
                title, description, killer, weapon, reason,
                canCallMedic, medicCalled, medicWait,
                canHospital, hospitalWait, canSkipWait, skipUsed
        );
    }

    public static void updateData(Activity activity,
                                  String title,
                                  String description,
                                  String killer,
                                  String weapon,
                                  String reason,
                                  int canCallMedic,
                                  int medicCalled,
                                  int medicWait,
                                  int canHospital,
                                  int hospitalWait,
                                  int canSkipWait,
                                  int skipUsed) {
        NvEventQueueActivity.updateDeathScreenUi(
                title, description, killer, weapon, reason,
                canCallMedic, medicCalled, medicWait,
                canHospital, hospitalWait, canSkipWait, skipUsed
        );
    }

    public static void hide(Activity activity) {
        NvEventQueueActivity.hideDeathScreenUi();
    }

    public static native void nativeSendDeathCallMedic();
    public static native void nativeSendDeathToHospital();
    public static native void nativeSendDeathSkipWait();
    public static native void nativeSendDeathHide();
}
