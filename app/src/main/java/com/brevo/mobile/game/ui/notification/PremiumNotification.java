package com.brevo.mobile.game.ui.notification;

import android.animation.Animator;
import android.animation.AnimatorListenerAdapter;
import android.animation.ValueAnimator;
import android.app.Activity;
import android.graphics.drawable.Drawable;
import android.media.AudioAttributes;
import android.media.SoundPool;
import android.os.Handler;
import android.os.Looper;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.animation.AccelerateDecelerateInterpolator;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.ProgressBar;
import android.widget.TextView;

import androidx.appcompat.content.res.AppCompatResources;

import com.brevo.mobile.game.R;

public final class PremiumNotification {
    private final Activity activity;
    private final Handler handler = new Handler(Looper.getMainLooper());

    private View view;
    private TextView titleView;
    private TextView subtitleView;
    private ImageView iconView;
    private View cardView;
    private View shadowView;
    private View iconWrapView;
    private ProgressBar progressBar;

    private Runnable autoHideRunnable;
    private ValueAnimator progressAnimator;

    private SoundPool soundPool;
    private int soundSuccess;
    private int soundError;
    private int soundWarning;
    private boolean soundsLoaded;

    public PremiumNotification(Activity activity) {
        this.activity = activity;
        initSound();
    }

    public void show(int type, String text, int durationMs) {
        if (Looper.myLooper() != Looper.getMainLooper()) {
            final String safeText = text;
            handler.post(() -> show(type, safeText, durationMs));
            return;
        }

        ensureView();
        bind(type, text);
        if (view.getParent() == null) {
            attachToRoot();
        }

        playSound(type);

        view.animate().cancel();
        cardView.animate().cancel();
        iconWrapView.animate().cancel();

        view.setVisibility(View.VISIBLE);
        view.setAlpha(0f);
        view.setTranslationY(dp(18));
        cardView.setScaleX(0.985f);
        cardView.setScaleY(0.985f);
        iconWrapView.setScaleX(0.88f);
        iconWrapView.setScaleY(0.88f);
        iconWrapView.setAlpha(0.75f);
        view.bringToFront();

        view.animate()
                .alpha(1f)
                .translationY(0f)
                .setDuration(220)
                .setInterpolator(new AccelerateDecelerateInterpolator())
                .start();

        cardView.animate()
                .scaleX(1f)
                .scaleY(1f)
                .setDuration(240)
                .setInterpolator(new AccelerateDecelerateInterpolator())
                .start();

        iconWrapView.animate()
                .alpha(1f)
                .scaleX(1f)
                .scaleY(1f)
                .setDuration(260)
                .setInterpolator(new AccelerateDecelerateInterpolator())
                .start();

        scheduleHide(durationMs);
        startProgress(durationMs);
    }

    public void update(int type, String text, int durationMs) {
        if (Looper.myLooper() != Looper.getMainLooper()) {
            final String safeText = text;
            handler.post(() -> update(type, safeText, durationMs));
            return;
        }

        ensureView();
        bind(type, text);
        if (view.getParent() == null) {
            attachToRoot();
        }

        view.setVisibility(View.VISIBLE);
        view.setAlpha(1f);
        view.setTranslationY(0f);
        view.bringToFront();

        cardView.animate().cancel();
        iconWrapView.animate().cancel();

        cardView.setScaleX(0.992f);
        cardView.setScaleY(0.992f);
        cardView.animate()
                .scaleX(1f)
                .scaleY(1f)
                .setDuration(170)
                .setInterpolator(new AccelerateDecelerateInterpolator())
                .start();

        iconWrapView.setScaleX(0.94f);
        iconWrapView.setScaleY(0.94f);
        iconWrapView.animate()
                .scaleX(1f)
                .scaleY(1f)
                .setDuration(180)
                .setInterpolator(new AccelerateDecelerateInterpolator())
                .start();

        playSound(type);
        scheduleHide(durationMs);
        startProgress(durationMs);
    }

    public void hide() {
        if (Looper.myLooper() != Looper.getMainLooper()) {
            handler.post(this::hide);
            return;
        }

        cancelAutoHide();
        stopProgress();
        if (view == null) return;

        view.animate().cancel();
        cardView.animate().cancel();

        view.animate()
                .alpha(0f)
                .translationY(dp(14))
                .setDuration(180)
                .withEndAction(() -> {
                    if (view != null) {
                        view.setVisibility(View.GONE);
                    }
                })
                .start();
    }

    private void ensureView() {
        if (view != null) return;
        view = LayoutInflater.from(activity).inflate(R.layout.view_premium_status_notification, null, false);
        titleView = view.findViewById(R.id.taxiNotificationTitle);
        subtitleView = view.findViewById(R.id.taxiNotificationSubtitle);
        iconView = view.findViewById(R.id.taxiNotificationIcon);
        cardView = view.findViewById(R.id.taxiNotificationCard);
        shadowView = view.findViewById(R.id.taxiNotificationShadow);
        iconWrapView = view.findViewById(R.id.taxiNotificationIconWrap);
        progressBar = view.findViewById(R.id.taxiNotificationProgress);
    }

    private void attachToRoot() {
        ViewGroup root = activity.findViewById(R.id.ui_layout);
        if (root == null) {
            root = activity.findViewById(android.R.id.content);
        }
        if (root == null) return;

        if (view.getParent() instanceof ViewGroup) {
            ((ViewGroup) view.getParent()).removeView(view);
        }

        FrameLayout.LayoutParams lp = new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
        );
        lp.gravity = Gravity.BOTTOM | Gravity.CENTER_HORIZONTAL;
        root.addView(view, lp);
    }

    private void bind(int type, String text) {
        final String safeText = text == null ? "" : text;
        titleView.setText(safeText);

        if (subtitleView != null) {
            subtitleView.setVisibility(View.GONE);
        }

        switch (type) {
            case NotificationBridge.TYPE_ERROR:
                applyStyle(
                        R.drawable.bg_taxi_notification_error,
                        R.drawable.bg_taxi_notification_outer_glow_error,
                        R.drawable.bg_taxi_error_icon_holder,
                        R.drawable.ic_taxi_error,
                        R.drawable.progress_taxi_error,
                        R.color.taxi_error_text
                );
                break;

            case NotificationBridge.TYPE_WARNING:
                applyStyle(
                        R.drawable.bg_taxi_notification_warning,
                        R.drawable.bg_taxi_notification_outer_glow_warning,
                        R.drawable.bg_taxi_warning_icon_holder,
                        R.drawable.ic_taxi_warning,
                        R.drawable.progress_taxi_warning,
                        R.color.taxi_warning_text
                );
                break;

            case NotificationBridge.TYPE_SUCCESS:
            default:
                applyStyle(
                        R.drawable.bg_taxi_notification_success,
                        R.drawable.bg_taxi_notification_outer_glow_success,
                        R.drawable.bg_taxi_success_icon_holder,
                        R.drawable.ic_taxi_success_check,
                        R.drawable.progress_taxi_success,
                        R.color.taxi_notification_text
                );
                break;
        }
    }

    private void applyStyle(int cardDrawableRes, int shadowDrawableRes, int iconWrapDrawableRes, int iconRes, int progressDrawableRes, int textColorRes) {
        Drawable cardBg = AppCompatResources.getDrawable(activity, cardDrawableRes);
        Drawable shadowBg = AppCompatResources.getDrawable(activity, shadowDrawableRes);
        Drawable iconWrapBg = AppCompatResources.getDrawable(activity, iconWrapDrawableRes);
        Drawable progressDrawable = AppCompatResources.getDrawable(activity, progressDrawableRes);

        if (cardBg != null) cardView.setBackground(cardBg);
        if (shadowBg != null) shadowView.setBackground(shadowBg);
        if (iconWrapBg != null) iconWrapView.setBackground(iconWrapBg);
        if (progressDrawable != null && progressBar != null) progressBar.setProgressDrawable(progressDrawable);

        iconView.setImageResource(iconRes);
        titleView.setTextColor(activity.getResources().getColor(textColorRes, activity.getTheme()));
    }

    private void scheduleHide(int durationMs) {
        cancelAutoHide();
        final int safeDuration = durationMs > 0 ? durationMs : 3500;
        autoHideRunnable = this::hide;
        handler.postDelayed(autoHideRunnable, safeDuration);
    }

    private void cancelAutoHide() {
        if (autoHideRunnable != null) {
            handler.removeCallbacks(autoHideRunnable);
            autoHideRunnable = null;
        }
    }

    private void startProgress(int durationMs) {
        if (progressBar == null) return;
        stopProgress();

        final int safeDuration = durationMs > 0 ? durationMs : 3500;
        progressBar.setMax(1000);
        progressBar.setProgress(1000, false);

        progressAnimator = ValueAnimator.ofInt(1000, 0);
        progressAnimator.setDuration(safeDuration);
        progressAnimator.setInterpolator(null);
        progressAnimator.addUpdateListener(animation -> {
            if (progressBar != null) {
                progressBar.setProgress((Integer) animation.getAnimatedValue(), true);
            }
        });
        progressAnimator.start();
    }

    private void stopProgress() {
        if (progressAnimator != null) {
            progressAnimator.cancel();
            progressAnimator = null;
        }
    }

    private void initSound() {
        try {
            AudioAttributes attrs = new AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_ASSISTANCE_SONIFICATION)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                    .build();

            soundPool = new SoundPool.Builder()
                    .setMaxStreams(3)
                    .setAudioAttributes(attrs)
                    .build();

            soundSuccess = soundPool.load(activity, R.raw.notificatino_succes, 1);
            soundError = soundPool.load(activity, R.raw.notification_error, 1);
            soundWarning = soundPool.load(activity, R.raw.notificaton_warn, 1);
            soundPool.setOnLoadCompleteListener((sp, sampleId, status) -> soundsLoaded = true);
        } catch (Throwable ignored) {
        }
    }

    private void playSound(int type) {
        if (soundPool == null || !soundsLoaded) return;

        int soundId;
        switch (type) {
            case NotificationBridge.TYPE_ERROR:
                soundId = soundError;
                break;
            case NotificationBridge.TYPE_WARNING:
                soundId = soundWarning;
                break;
            case NotificationBridge.TYPE_SUCCESS:
            default:
                soundId = soundSuccess;
                break;
        }

        if (soundId != 0) {
            try {
                soundPool.play(soundId, 0.85f, 0.85f, 1, 0, 1.0f);
            } catch (Throwable ignored) {
            }
        }
    }

    private float dp(float value) {
        return value * activity.getResources().getDisplayMetrics().density;
    }
}
