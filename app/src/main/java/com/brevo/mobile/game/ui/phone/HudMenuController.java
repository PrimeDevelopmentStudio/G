package com.brevo.mobile.game.ui.phone;

import android.app.Activity;
import android.util.Log;
import android.view.View;
import android.view.ViewGroup;
import android.view.animation.AnimationUtils;
import android.view.animation.DecelerateInterpolator;

import androidx.annotation.IdRes;
import androidx.constraintlayout.widget.ConstraintLayout;

import com.brevo.mobile.game.R;
import com.nvidia.devtech.NvEventQueueActivity; // <-- Text Text Text/Text!

public class HudMenuController {

    private static final String TAG = "HudMenu";

    private final Activity activity;

    private ConstraintLayout root;      // @id/hud_menu_layout (Text Text)
    private ConstraintLayout content;   // @id/content_wrap (Text Text)
    private View dimView;               // Text Text

    private boolean visible = false;
    private boolean animating = false;
// Source comment
    private boolean autoCloseOnAction = true;
// Source comment
    private long closeDelayMs = 90;
// Source comment
    private NvEventQueueActivity nvActivity;

    public HudMenuController(Activity activity) {
        this.activity = activity;
        if (activity instanceof NvEventQueueActivity) {
            nvActivity = (NvEventQueueActivity) activity;
        }
    }

    public void setNvActivity(NvEventQueueActivity a) {
        this.nvActivity = a;
    }

    public void setAutoCloseOnAction(boolean enabled) {
        this.autoCloseOnAction = enabled;
    }

    public void setCloseDelayMs(long ms) {
        this.closeDelayMs = Math.max(0, ms);
    }

    public void init() {
        View v = activity.findViewById(R.id.hud_menu_layout);
        if (!(v instanceof ConstraintLayout)) {
            Log.w(TAG, "hud_menu_layout not found or not ConstraintLayout. Check id/include.");
            root = null;
            content = null;
            return;
        }
        root = (ConstraintLayout) v;

        View c = root.findViewById(R.id.content_wrap);
        if (!(c instanceof ConstraintLayout)) {
            Log.w(TAG, "content_wrap not found or not ConstraintLayout.");
            content = null;
            return;
        }
        content = (ConstraintLayout) c;
// Source comment
        root.setVisibility(View.GONE);
        root.setClickable(true);
        root.setFocusable(true);

        ensureDimView();
// Source comment
        content.setClickable(true);
        content.setFocusable(true);
        content.setOnClickListener(vv -> {
            // consume
        });
// Source comment
        content.setVisibility(View.INVISIBLE);
        content.setAlpha(0f);
        content.setScaleX(0.96f);
        content.setScaleY(0.96f);
        content.setTranslationY(dp(24));
// Source comment
        View close = content.findViewById(R.id.btn_close_phone);
        if (close != null) close.setOnClickListener(vv -> hide(true));
// Source comment
        bindMenuActions();
    }

    private void bindMenuActions() {
// Source comment
        bindCommand(R.id.btn_store, "/donate");
        bindCommand(R.id.container_store_simple, "/donate");

        bindCommand(R.id.tile_market, "/market");
        bindCommand(R.id.btn_market, "/market");

        bindCommand(R.id.tile_bank, "/bank");
        bindCommand(R.id.btn_bank, "/bank");

        bindCommand(R.id.tile_nav, "/nav");
        bindCommand(R.id.btn_nav, "/nav");

        bindCommand(R.id.tile_jobs, "/jobs");
        bindCommand(R.id.btn_jobs, "/jobs");
// Source comment
        bindCommand(R.id.tile_transport, "/transport");
        bindCommand(R.id.btn_transport, "/transport");

        bindCommand(R.id.tile_home, "/home");
        bindCommand(R.id.btn_home, "/home");

        bindCommand(R.id.tile_business, "/biz");
        bindCommand(R.id.btn_business, "/biz");

        bindCommand(R.id.tile_work, "/work");
        bindCommand(R.id.btn_work, "/work");

        bindCommand(R.id.tile_service, "/service");
        bindCommand(R.id.btn_service, "/service");
// Source comment
        bindCommand(R.id.btn_dock_phone, "/phone");
        bindCommand(R.id.btn_dock_contacts, "/contacts");
        bindCommand(R.id.btn_dock_apps, "/apps");
        bindCommand(R.id.btn_dock_mail, "/sms");
        bindCommand(R.id.btn_dock_settings, "/settings");
    }

    private void bindCommand(@IdRes int viewId, final String command) {
        if (content == null) return;

        View v = content.findViewById(viewId);
        if (v == null) return;

        v.setClickable(true);
        v.setFocusable(true);

        v.setOnClickListener(view -> {
// Source comment
            try {
                view.startAnimation(AnimationUtils.loadAnimation(activity, R.anim.button_click));
            } catch (Exception ignored) {}
// Source comment
            sendCommand(command);
// Source comment
            if (autoCloseOnAction) {
                view.postDelayed(() -> hide(true), closeDelayMs);
            }
        });
    }

    private void sendCommand(String command) {
        if (command == null) return;
        if (!command.startsWith("/")) command = "/" + command;

        byte[] commandBytes = command.getBytes();

        try {
            if (nvActivity != null) {
                nvActivity.sendCommand(commandBytes);
            } else {
                NvEventQueueActivity.getInstance().sendCommand(commandBytes);
            }
            Log.d(TAG, "Command sent: " + command);
        } catch (Throwable t) {
            Log.e(TAG, "sendCommand failed: " + command, t);
        }
    }

    private void ensureDimView() {
        if (dimView != null) return;

        dimView = new View(activity);
        dimView.setId(View.generateViewId());
        dimView.setBackgroundColor(0x99000000);
        dimView.setAlpha(0f);
        dimView.setClickable(true);
        dimView.setFocusable(true);

        ConstraintLayout.LayoutParams lp = new ConstraintLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
        );
        lp.leftToLeft = ConstraintLayout.LayoutParams.PARENT_ID;
        lp.rightToRight = ConstraintLayout.LayoutParams.PARENT_ID;
        lp.topToTop = ConstraintLayout.LayoutParams.PARENT_ID;
        lp.bottomToBottom = ConstraintLayout.LayoutParams.PARENT_ID;
// Source comment
        root.addView(dimView, 0, lp);
// Source comment
        dimView.setOnClickListener(v -> hide(true));
// Source comment
        root.setOnClickListener(v -> hide(true));
    }

    public boolean isVisible() {
        return visible;
    }

    public void toggle() {
        if (visible) hide(true);
        else show(true);
    }

    public void show(boolean animate) {
        if (root == null || content == null) return;
        if (animating || visible) return;

        animating = true;
        visible = true;

        root.setVisibility(View.VISIBLE);
        root.bringToFront();
// Source comment
        dimView.setAlpha(0f);
        dimView.setVisibility(View.VISIBLE);
// Source comment
        content.setVisibility(View.VISIBLE);
        content.bringToFront();
// Source comment
        content.setAlpha(0f);
        content.setScaleX(0.96f);
        content.setScaleY(0.96f);
        content.setTranslationY(dp(24));

        if (!animate) {
            dimView.setAlpha(1f);
            content.setAlpha(1f);
            content.setScaleX(1f);
            content.setScaleY(1f);
            content.setTranslationY(0f);
            animating = false;
            return;
        }

        dimView.animate()
                .alpha(1f)
                .setDuration(160)
                .setInterpolator(new DecelerateInterpolator())
                .start();

        content.animate()
                .alpha(1f)
                .translationY(0f)
                .scaleX(1f)
                .scaleY(1f)
                .setDuration(240)
                .setInterpolator(new DecelerateInterpolator())
                .withEndAction(() -> animating = false)
                .start();
    }

    public void hide(boolean animate) {
        if (root == null || content == null) return;
        if (animating || !visible) return;

        animating = true;
        visible = false;

        if (!animate) {
            dimView.setAlpha(0f);
            dimView.setVisibility(View.GONE);

            content.setAlpha(0f);
            content.setVisibility(View.INVISIBLE);

            root.setVisibility(View.GONE);
            animating = false;
            return;
        }

        dimView.animate()
                .alpha(0f)
                .setDuration(140)
                .setInterpolator(new DecelerateInterpolator())
                .start();

        content.animate()
                .alpha(0f)
                .translationY(dp(24))
                .scaleX(0.96f)
                .scaleY(0.96f)
                .setDuration(200)
                .setInterpolator(new DecelerateInterpolator())
                .withEndAction(() -> {
                    content.setVisibility(View.INVISIBLE);
                    dimView.setVisibility(View.GONE);
                    root.setVisibility(View.GONE);
                    animating = false;
                })
                .start();
    }

    private float dp(float v) {
        return v * activity.getResources().getDisplayMetrics().density;
    }
}