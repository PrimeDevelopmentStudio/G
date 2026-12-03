package com.brevo.mobile.game.ui;

import android.app.Activity;
import android.media.AudioAttributes;
import android.media.SoundPool;
import android.os.Build;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.ViewTreeObserver;
import android.view.animation.AnimationUtils;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;

import com.brevo.mobile.game.R;
import com.brevo.mobile.launcher.util.Util;
import com.nvidia.devtech.NvEventQueueActivity;

public class Speedometer {

    private static final String TAG = "Speedometer";

    private final Activity activity;
    private NvEventQueueActivity nvActivity;

    private FrameLayout speedometerRoot;
    private LinearLayout mSpeedLayout;
    private LinearLayout speedExtraActions;
    private FrameLayout btnEngine;
    private FrameLayout btnLights;
    private FrameLayout btnDoor;
    private FrameLayout speedCenterButton;
    private TextView tvSpeed;
    private TextView tvSpeedLabel;
    private TextView tvVehicleHealth;
    private TextView tvFuel;
    private View vehicleHealthBar;
    private View vehicleFuelBar;

    private static Speedometer instance;

    private boolean mKeyboardVisible = false;
    private boolean actionsVisible = false;
    private boolean inVehicle = false;
    private boolean overlayInflated = false;

    private final Handler handler = new Handler(Looper.getMainLooper());

    private boolean stateEngine = false;
    private boolean stateLock = false;
    private boolean stateLights = false;

    private SoundPool soundPool;
    private int sndTick1 = 0;
    private int sndTick2 = 0;

    public enum TurnLightState {
        TURNLIGHT_OFF,
        TURNLIGHT_LEFT,
        TURNLIGHT_RIGHT,
        TURNLIGHT_ALL
    }

    public Speedometer(Activity activity) {
        this.activity = activity;

        if (activity instanceof NvEventQueueActivity) {
            this.nvActivity = (NvEventQueueActivity) activity;
        }

        instance = this;

        initSoundPool();
        ensureOverlayInflated();
        initializeViews();
        setupActionButtonListeners();
        setupKeyboardListener();
        setupSpeedometerClick();
        hideImmediately();

        Log.d(TAG, "Speedometer initialized as separate overlay");
    }

    private void ensureOverlayInflated() {
        try {
            ViewGroup contentRoot = activity.findViewById(android.R.id.content);
            if (contentRoot == null) {
                Log.e(TAG, "android.R.id.content not found");
                return;
            }

            View existing = contentRoot.findViewById(R.id.speedometerRoot);
            if (existing != null) {
                overlayInflated = true;
                return;
            }

            LayoutInflater.from(activity).inflate(R.layout.layout_speedometer_expandable, contentRoot, true);
            overlayInflated = true;
        } catch (Throwable t) {
            Log.e(TAG, "Failed to inflate speedometer overlay", t);
        }
    }

    private void initSoundPool() {
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
                AudioAttributes aa = new AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_GAME)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .build();
                soundPool = new SoundPool.Builder()
                        .setAudioAttributes(aa)
                        .setMaxStreams(2)
                        .build();
            } else {
                //noinspection deprecation
                soundPool = new SoundPool(2, android.media.AudioManager.STREAM_MUSIC, 0);
            }

            sndTick1 = safeLoadRawSound("turnlight_tick_1");
            sndTick2 = safeLoadRawSound("turnlight_tick_2");
        } catch (Throwable t) {
            Log.w(TAG, "SoundPool init failed: " + t.getMessage());
            soundPool = null;
        }
    }

    private int safeLoadRawSound(String rawName) {
        try {
            int resId = activity.getResources().getIdentifier(rawName, "raw", activity.getPackageName());
            if (resId == 0 || soundPool == null) return 0;
            return soundPool.load(activity, resId, 1);
        } catch (Throwable t) {
            return 0;
        }
    }

    private void initializeViews() {
        if (!overlayInflated) {
            ensureOverlayInflated();
        }

        speedometerRoot = activity.findViewById(R.id.speedometerRoot);
        mSpeedLayout = activity.findViewById(R.id.speedHudWrap);
        speedExtraActions = activity.findViewById(R.id.speedExtraActions);
        btnEngine = activity.findViewById(R.id.btnEngine);
        btnLights = activity.findViewById(R.id.btnLights);
        btnDoor = activity.findViewById(R.id.btnDoor);
        speedCenterButton = activity.findViewById(R.id.speedCenterButton);
        tvSpeed = activity.findViewById(R.id.tvSpeed);
        tvSpeedLabel = activity.findViewById(R.id.tvSpeedLabel);
        tvVehicleHealth = activity.findViewById(R.id.tvVehicleHealth);
        tvFuel = activity.findViewById(R.id.tvFuel);
        vehicleHealthBar = activity.findViewById(R.id.vehicleHealthBar);
        vehicleFuelBar = activity.findViewById(R.id.vehicleFuelBar);

        if (speedExtraActions != null) {
            speedExtraActions.setVisibility(View.GONE);
            speedExtraActions.setAlpha(0f);
            speedExtraActions.setTranslationY(16f);
        }

        if (tvSpeed != null) tvSpeed.setText("000");
        if (tvSpeedLabel != null) tvSpeedLabel.setText("UPRAVLENIE");
        if (tvVehicleHealth != null) tvVehicleHealth.setText("100 %");
        if (tvFuel != null) tvFuel.setText("Text");

        setBarValue(vehicleHealthBar, 100);
        setBarValue(vehicleFuelBar, 100);
        applyVehicleButtonsUi();
    }

    private void setupKeyboardListener() {
        try {
            final View activityRootView = activity.getWindow().getDecorView().findViewById(android.R.id.content);
            activityRootView.getViewTreeObserver().addOnGlobalLayoutListener(new ViewTreeObserver.OnGlobalLayoutListener() {
                private boolean wasKeyboardOpened = false;

                @Override
                public void onGlobalLayout() {
                    int heightDiff = activityRootView.getRootView().getHeight() - activityRootView.getHeight();
                    int threshold = (int) (100 * activity.getResources().getDisplayMetrics().density);

                    boolean isKeyboardNowVisible = heightDiff > threshold;
                    if (isKeyboardNowVisible == wasKeyboardOpened) return;

                    wasKeyboardOpened = isKeyboardNowVisible;
                    mKeyboardVisible = isKeyboardNowVisible;

                    if (isKeyboardNowVisible) {
                        HideSpeed();
                    } else if (inVehicle) {
                        ShowSpeed();
                    }
                }
            });
        } catch (Throwable t) {
            Log.e(TAG, "Keyboard listener setup failed", t);
        }
    }

    private boolean isKeyboardVisible() {
        return mKeyboardVisible;
    }

    public void UpdateSpeedInfo(int speed) {
        if (speed < 0) speed = 0;
        if (speed > 500) speed = 500;

        if (tvSpeed != null) {
            tvSpeed.setText(String.format("%03d", speed));
        }

        // VAZhNO:
// Source comment
        if (!inVehicle) {
            inVehicle = true;
        }

        if (!isKeyboardVisible()) {
            ShowSpeed();
        }
    }

    public void setInVehicle(boolean inVehicle) {
        this.inVehicle = inVehicle;

        if (!inVehicle) {
            actionsVisible = false;

            if (tvSpeed != null) tvSpeed.setText("000");
            if (tvSpeedLabel != null) tvSpeedLabel.setText("UPRAVLENIE");

            if (speedExtraActions != null) {
                speedExtraActions.animate().cancel();
                speedExtraActions.setVisibility(View.GONE);
                speedExtraActions.setAlpha(0f);
                speedExtraActions.setTranslationY(16f);
            }

            HideSpeed();
        } else if (!isKeyboardVisible()) {
            ShowSpeed();
        }
    }

    public static void SetInVehicleFromNative(boolean inVehicle) {
        if (instance != null) {
            instance.setInVehicle(inVehicle);
        }
    }

    public void ShowSpeed() {
        if (!overlayInflated || speedometerRoot == null || mSpeedLayout == null) {
            ensureOverlayInflated();
            initializeViews();
        }

        if (speedometerRoot != null) {
            speedometerRoot.setVisibility(View.VISIBLE);
            speedometerRoot.setAlpha(1f);
        }

        if (mSpeedLayout != null && !isKeyboardVisible()) {
            mSpeedLayout.setVisibility(View.VISIBLE);
            mSpeedLayout.setAlpha(1f);
            Util.ShowLayout(mSpeedLayout, false);
        }
    }

    public void HideSpeed() {
        if (mSpeedLayout != null) {
            Util.HideLayout(mSpeedLayout, false);
        }

        if (speedometerRoot != null) {
            speedometerRoot.setAlpha(0f);
            speedometerRoot.setVisibility(View.GONE);
        }
    }

    private void hideImmediately() {
        if (mSpeedLayout != null) {
            mSpeedLayout.clearAnimation();
            mSpeedLayout.setAlpha(0f);
            mSpeedLayout.setVisibility(View.GONE);
        }

        if (speedometerRoot != null) {
            speedometerRoot.clearAnimation();
            speedometerRoot.setAlpha(0f);
            speedometerRoot.setVisibility(View.GONE);
        }
    }

    public static void UpdateFromNative(int speed) {
        if (instance != null) {
            instance.UpdateSpeedInfo(speed);
        }
    }

    public static void cleanup() {
        if (instance != null) {
            instance.handler.removeCallbacksAndMessages(null);
            instance.releaseSounds();

            if (instance.speedometerRoot != null && instance.speedometerRoot.getParent() instanceof ViewGroup) {
                ((ViewGroup) instance.speedometerRoot.getParent()).removeView(instance.speedometerRoot);
            }
        }
        instance = null;
    }

    private void releaseSounds() {
        try {
            if (soundPool != null) {
                soundPool.release();
                soundPool = null;
            }
        } catch (Throwable ignored) {
        }
    }

    public boolean isVisible() {
        return mSpeedLayout != null && mSpeedLayout.getVisibility() == View.VISIBLE;
    }

    private void setupSpeedometerClick() {
        if (speedCenterButton != null) {
            speedCenterButton.setOnClickListener(v -> {
                if (!inVehicle) return;
                playClickAnim(v);
                toggleActions();
            });
        }
    }

    private void toggleActions() {
        actionsVisible = !actionsVisible;
        animateView(speedExtraActions, actionsVisible);

        if (tvSpeedLabel != null) {
            tvSpeedLabel.setText(actionsVisible ? "SVERNUT" : "UPRAVLENIE");
        }
    }

    private void setupActionButtonListeners() {
        setupToggleButton(btnEngine, "/engine", ToggleType.ENGINE);
        setupToggleButton(btnDoor, "/lock", ToggleType.LOCK);
        setupToggleButton(btnLights, "/lights", ToggleType.LIGHTS);
    }

    private enum ToggleType {
        ENGINE,
        LOCK,
        LIGHTS
    }

    private void setupToggleButton(View button, String command, ToggleType type) {
        if (button == null) return;

        button.setOnClickListener(v -> {
            if (!inVehicle) return;

            playClickAnim(v);

            if (type == ToggleType.ENGINE) stateEngine = !stateEngine;
            else if (type == ToggleType.LOCK) stateLock = !stateLock;
            else if (type == ToggleType.LIGHTS) stateLights = !stateLights;

            applyVehicleButtonsUi();
            sendServerCommand(command);
        });
    }

    private void applyVehicleButtonsUi() {
        setCarButtonState(btnEngine, stateEngine);
        setCarButtonState(btnDoor, stateLock);
        setCarButtonState(btnLights, stateLights);
    }

    private void setCarButtonState(View container, boolean enabled) {
        if (container == null) return;
        container.setBackgroundResource(enabled
                ? R.drawable.background_enabled_car
                : R.drawable.background_disabled_car
        );
    }

    private void setBarValue(View bar, int percent) {
        if (bar == null) return;

        int normalized = Math.max(0, Math.min(100, percent));
        float scale = Math.max(0.02f, normalized / 100f);
        bar.setPivotX(0f);
        bar.setScaleX(scale);
        bar.setAlpha(normalized <= 0 ? 0.35f : 1f);
    }

    public void updateVehicleState(int engine, int light, int lock) {
        activity.runOnUiThread(() -> {
            stateEngine = engine == 1;
            stateLights = light == 1;
            stateLock = lock == 1;

            applyVehicleButtonsUi();

            inVehicle = true;
            if (!isKeyboardVisible()) {
                ShowSpeed();
            }
        });
    }

    public static void UpdateVehicleFromNative(int engine, int light, int lock) {
        if (instance != null) {
            instance.updateVehicleState(engine, light, lock);
        }
    }

    public void updateVehicleIndicators(int healthPercent, int fuelLiters, int maxFuelLiters) {
        activity.runOnUiThread(() -> {
            if (tvVehicleHealth != null) {
                tvVehicleHealth.setText(String.format("%d %%", Math.max(0, Math.min(100, healthPercent))));
            }

            if (tvFuel != null) {
                tvFuel.setText(String.format("Text", Math.max(0, fuelLiters)));
            }

            setBarValue(vehicleHealthBar, healthPercent);

            int fuelPercent = maxFuelLiters > 0 ? (fuelLiters * 100) / maxFuelLiters : 0;
            setBarValue(vehicleFuelBar, fuelPercent);
        });
    }

    public void updateTurnLightState(TurnLightState state) {
        playOptionalBlinkSound();
    }

    private void playOptionalBlinkSound() {
        if (soundPool == null) return;

        int snd = sndTick1 != 0 ? sndTick1 : sndTick2;
        if (snd == 0) return;

        try {
            soundPool.play(snd, 0.1f, 0.2f, 1, 0, 1.0f);
        } catch (Throwable ignored) {
        }
    }

    private void sendServerCommand(String command) {
        byte[] commandBytes = command.getBytes();
        try {
            if (nvActivity != null) nvActivity.sendCommand(commandBytes);
            else NvEventQueueActivity.getInstance().sendCommand(commandBytes);
            Log.d(TAG, "Command sent: " + command);
        } catch (Exception e) {
            Log.e(TAG, "Failed to send command " + command + ": " + e.getMessage(), e);
        }
    }

    private void animateView(View view, boolean show) {
        if (view == null) return;

        view.animate().cancel();

        if (show) {
            view.setVisibility(View.VISIBLE);
            view.setAlpha(0f);
            view.setTranslationY(16f);
            view.animate()
                    .alpha(1f)
                    .translationY(0f)
                    .setDuration(220)
                    .setListener(null)
                    .start();
        } else {
            view.animate()
                    .alpha(0f)
                    .translationY(16f)
                    .setDuration(180)
                    .withEndAction(() -> view.setVisibility(View.GONE))
                    .start();
        }
    }

    private void playClickAnim(View v) {
        if (v == null) return;
        try {
            v.startAnimation(AnimationUtils.loadAnimation(activity, R.anim.button_click));
        } catch (Throwable ignored) {
        }
    }
}