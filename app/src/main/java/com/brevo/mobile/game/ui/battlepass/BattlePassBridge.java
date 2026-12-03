package com.brevo.mobile.game.ui.battlepass;

import android.app.Activity;

public final class BattlePassBridge {
    private BattlePassBridge() {}

    private static BattlePassDialog getDialog(Activity activity) {
        return BattlePassDialog.from(activity);
    }

    public static void show(Activity activity, String json) {
        if (activity == null) return;
        activity.runOnUiThread(() -> getDialog(activity).show(json));
    }

    public static void updateData(Activity activity, String json) {
        if (activity == null) return;
        activity.runOnUiThread(() -> getDialog(activity).update(json));
    }

    public static void hide(Activity activity) {
        if (activity == null) return;
        activity.runOnUiThread(() -> getDialog(activity).hide());
    }

    public static native void nativeSendBattlePassClaimReward(int level, int premium);
    public static native void nativeSendBattlePassBuyPremium();
    public static native void nativeSendBattlePassBuyLevel();
    public static native void nativeSendBattlePassOpenTasks();
    public static native void nativeSendBattlePassOpenMain();
    public static native void nativeSendBattlePassOpenBuy();
    public static native void nativeSendBattlePassHide();
}
