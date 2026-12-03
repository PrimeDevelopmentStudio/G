package com.brevo.mobile.game.ui;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.os.Handler;
import android.util.DisplayMetrics;
import android.util.Log;
import android.view.View;
import android.view.WindowManager;
import android.view.animation.AnimationUtils;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.constraintlayout.widget.ConstraintLayout;

import com.brevo.mobile.game.R;
import com.brevo.mobile.game.ui.phone.HudMenuController;
import com.nvidia.devtech.NvEventQueueActivity;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileReader;
import java.io.IOException;
import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

public class Hud {

    private static final String TAG = "Hud";

    public Activity activity;
    public ConstraintLayout main_hud;

    private NvEventQueueActivity nvActivity;
    private HudMenuController menuController;
    private final Handler handler = new Handler();

    private FrameLayout minimapWrap;
    private FrameLayout minimapExpandBtn;
    private LinearLayout infoWrap;
    private LinearLayout topRightGroup;
    private LinearLayout moneyWrap;
    private LinearLayout foodWrap;
    private LinearLayout playerInfoWrap;

    private TextView hud_money;
    private TextView playerNameText;
    private TextView playerInfoText;

    private LinearLayout healthRow;
    private LinearLayout armourRow;
    private LinearLayout eatRow;

    private View healthBar;
    private View armourBar;
    private View eatBar;

    private FrameLayout hud_button_star;
    private FrameLayout hud_button_inv;
    private FrameLayout hud_button_menu;

    private String playerName = "Dev_Mobile";
    private int playerId = 0;
    private int currentWeaponId = 0;
    private int currentAmmo = 0;
    private int currentAmmoInClip = 0;
    private boolean isFirstShow = true;

    public Hud(Activity activity) {
        this.activity = activity;
        this.main_hud = findMainHud();

        try {
            nvActivity = NvEventQueueActivity.getInstance();
        } catch (Exception e) {
            Log.e(TAG, "Error getting NvEventQueueActivity instance: " + e.getMessage());
        }

        if (main_hud == null) {
            Log.e(TAG, "Main HUD layout is null! Check HUD layout id.");
            return;
        }

        initializeViews();

        try {
            menuController = new HudMenuController(activity);
            menuController.init();
        } catch (Throwable t) {
            Log.w(TAG, "HudMenuController init failed: " + t.getMessage());
        }

        loadPlayerNameFromSettings();
        setupRadarPosition();
        HideHud();
        setInitialValues();
        setupButtonClickListeners();
    }

    private ConstraintLayout findMainHud() {
        if (activity == null) return null;

        View root = activity.findViewById(R.id.hudRoot);
        if (root instanceof ConstraintLayout) {
            return (ConstraintLayout) root;
        }

        root = activity.findViewById(R.id.main_hud);
        if (root instanceof ConstraintLayout) {
            return (ConstraintLayout) root;
        }

        return null;
    }

    private void initializeViews() {
        minimapWrap = main_hud.findViewById(R.id.minimapWrap);
        minimapExpandBtn = main_hud.findViewById(R.id.minimapExpandBtn);
        infoWrap = main_hud.findViewById(R.id.infoWrap);
        topRightGroup = main_hud.findViewById(R.id.topRightGroup);
        moneyWrap = main_hud.findViewById(R.id.moneyWrap);
        foodWrap = main_hud.findViewById(R.id.foodWrap);
        playerInfoWrap = main_hud.findViewById(R.id.playerInfoWrap);

        hud_money = main_hud.findViewById(R.id.tvHudMoney);
        playerNameText = main_hud.findViewById(R.id.tvPlayerName);
        playerInfoText = main_hud.findViewById(R.id.tvPlayerInfo);

        healthRow = main_hud.findViewById(R.id.healthRow);
        armourRow = main_hud.findViewById(R.id.armourRow);
        eatRow = main_hud.findViewById(R.id.eatRow);

        healthBar = main_hud.findViewById(R.id.healthBar);
        armourBar = main_hud.findViewById(R.id.armourBar);
        eatBar = main_hud.findViewById(R.id.eatBar);

        resolveTopButtons();
    }

    private void resolveTopButtons() {
        if (topRightGroup == null) return;

        if (topRightGroup.getChildCount() > 0 && topRightGroup.getChildAt(0) instanceof FrameLayout) {
            hud_button_star = (FrameLayout) topRightGroup.getChildAt(0);
        }
        if (topRightGroup.getChildCount() > 1 && topRightGroup.getChildAt(1) instanceof FrameLayout) {
            hud_button_inv = (FrameLayout) topRightGroup.getChildAt(1);
        }
        if (topRightGroup.getChildCount() > 2 && topRightGroup.getChildAt(2) instanceof FrameLayout) {
            hud_button_menu = (FrameLayout) topRightGroup.getChildAt(2);
        }
    }

    private void setupButtonClickListeners() {
        setMenuButtonClickListener(v -> {
            playClickAnim(v);
            if (menuController != null) {
                menuController.toggle();
            }
        });

        setStarButtonClickListener(v -> {
            playClickAnim(v);
            sendCommand("/mm");
        });

        setInvButtonClickListener(v -> {
            playClickAnim(v);
            sendCommand("/mm");
        });

        if (minimapExpandBtn != null) {
            minimapExpandBtn.setOnClickListener(v -> {
                playClickAnim(v);
                toggleView(infoWrap);
            });
        }
    }

    private void playClickAnim(View v) {
        if (v == null || activity == null) return;
        try {
            v.startAnimation(AnimationUtils.loadAnimation(activity, R.anim.button_click));
        } catch (Throwable ignored) {
        }
    }

    private void sendCommand(String command) {
        byte[] commandBytes = command.getBytes();
        try {
            if (nvActivity != null) {
                nvActivity.sendCommand(commandBytes);
            } else {
                NvEventQueueActivity.getInstance().sendCommand(commandBytes);
            }
        } catch (Exception e) {
            Log.e(TAG, "Failed to send command: " + command, e);
        }
    }

    private void toggleView(View view) {
        if (view == null) return;
        view.setVisibility(view.getVisibility() == View.VISIBLE ? View.GONE : View.VISIBLE);
    }

    private void loadPlayerNameFromSettings() {
        try {
            File file = new File(activity.getExternalFilesDir(null) + "/SAMP/settings.ini");

            if (file.exists()) {
                BufferedReader reader = new BufferedReader(new FileReader(file));
                String line;

                while ((line = reader.readLine()) != null) {
                    if (line.trim().startsWith("name")) {
                        String[] parts = line.split("=");
                        if (parts.length >= 2) {
                            playerName = parts[1].trim();
                            Log.d(TAG, "Loaded player name from settings: " + playerName);
                            break;
                        }
                    }
                }
                reader.close();

                if (playerName.equals("Egor_Kuzn")) {
                    reader = new BufferedReader(new FileReader(file));
                    boolean inClientSection = false;

                    while ((line = reader.readLine()) != null) {
                        line = line.trim();

                        if (line.startsWith("[") && line.endsWith("]")) {
                            inClientSection = line.equalsIgnoreCase("[client]");
                            continue;
                        }

                        if (inClientSection && line.startsWith("name")) {
                            String[] parts = line.split("=");
                            if (parts.length >= 2) {
                                playerName = parts[1].trim();
                                Log.d(TAG, "Loaded player name from [client] section: " + playerName);
                                break;
                            }
                        }
                    }
                    reader.close();
                }
            } else {
                Log.e(TAG, "SAMP settings file not found: " + file.getAbsolutePath());
            }
        } catch (IOException e) {
            Log.e(TAG, "Error reading SAMP settings: " + e.getMessage());
            playerName = "Egor_Kuzn";
        }

        updatePlayerCard();
    }

    private int[] getScreenSize() {
        DisplayMetrics metrics = new DisplayMetrics();
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.R) {
            if (activity.getDisplay() != null) {
                activity.getDisplay().getRealMetrics(metrics);
            }
        } else {
            WindowManager wm = (WindowManager) activity.getSystemService(Context.WINDOW_SERVICE);
            if (wm != null) {
                wm.getDefaultDisplay().getMetrics(metrics);
            }
        }
        return new int[]{metrics.widthPixels, metrics.heightPixels};
    }

    private class ConvertViewCoordsToGta {
        class Data {
            float x;
            float y;
            float width;
            float height;

            Data(float x, float y, float width, float height) {
                this.x = x;
                this.y = y;
                this.width = width;
                this.height = height;
            }
        }

        Data convertCoordsToGta(Data data) {
            int[] screenSize = Hud.this.getScreenSize();
            float screenWidth = Math.max(1f, screenSize[0]);
            float screenHeight = Math.max(1f, screenSize[1]);

            Data returnData = new Data(0, 0, 0, 0);

            float viewPercentX = data.x / screenWidth;
            float viewPercentY = data.y / screenHeight;

            returnData.x = 640f * viewPercentX;
            returnData.y = 480f * viewPercentY;

            float viewPercentWidth = data.width / screenWidth;
            float viewPercentHeight = data.height / screenHeight;

            returnData.width = 640f * viewPercentWidth * 0.895f;
            returnData.height = 480f * viewPercentHeight;

            return returnData;
        }
    }

    native void SetRadarBgPos(float x1, float y1, float x2, float y2);
    native void nativeSetRadarPos(float x, float y, float width, float height);

    private void setupRadarPosition() {
        if (minimapWrap == null) return;

        minimapWrap.post(() -> {
            float x = minimapWrap.getX();
            float y = minimapWrap.getY();
            float w = minimapWrap.getWidth();
            float h = minimapWrap.getHeight();

            ConvertViewCoordsToGta convert = new ConvertViewCoordsToGta();
            ConvertViewCoordsToGta.Data data = convert.new Data(x, y, w, h);
            ConvertViewCoordsToGta.Data gtaData = convert.convertCoordsToGta(data);

            nativeSetRadarPos(gtaData.x, gtaData.y, gtaData.width * 0.96f, gtaData.height * 0.96f);
            SetRadarBgPos(x, y, x + w, y + h);

            Log.d(TAG, "Radar Pos: X=" + gtaData.x + " Y=" + gtaData.y +
                    " W=" + gtaData.width + " H=" + gtaData.height);
        });
    }

    private void setInitialValues() {
        setBarValue(healthBar, 0);
        setBarValue(armourBar, 0);
        setBarValue(eatBar, 100);

        if (hud_money != null) {
            hud_money.setText("0");
        }

        updatePlayerCard();
    }

    private void setBarValue(View bar, int percent) {
        if (bar == null) return;

        int normalized = Math.max(0, Math.min(100, percent));
        float scale = Math.max(0.02f, normalized / 100f);
        bar.setPivotX(0f);
        bar.setScaleX(scale);
        bar.setAlpha(normalized <= 0 ? 0.35f : 1f);
    }

    private String formatMoney(int money) {
        DecimalFormat formatter = new DecimalFormat("#,###");
        DecimalFormatSymbols symbols = new DecimalFormatSymbols();
        symbols.setGroupingSeparator(' ');
        formatter.setDecimalFormatSymbols(symbols);
        return formatter.format(money);
    }

    private void updatePlayerCard() {
        if (playerNameText != null) {
            playerNameText.setText(playerName);
        }

        if (playerInfoText != null) {
            SimpleDateFormat sdf = new SimpleDateFormat("dd.MM.yyyy HH:mm", Locale.getDefault());
            String currentDate = sdf.format(new Date());
            playerInfoText.setText(String.format(Locale.getDefault(), "ID %d %s", playerId, currentDate));
        }
    }

    public void updatePlayerInfo(String name, int id) {
        this.playerName = name;
        this.playerId = id;
        updatePlayerCard();
    }

    public void UpdateHudInfo(int health, int armor, int weaponid, int ammo, int ammoinclip,
                              int money, int wanted, int eat, int drink, int bankMoney, int playerid) {
        setBarValue(healthBar, health);
        setBarValue(armourBar, armor);
        setBarValue(eatBar, eat);

        if (hud_money != null) {
            hud_money.setText(formatMoney(money));
        }

        currentWeaponId = weaponid;
        currentAmmo = ammo;
        currentAmmoInClip = ammoinclip;

        if (playerid != this.playerId) {
            this.playerId = playerid;
        }

        updatePlayerCard();
    }

    public void updateAmmoOnFire() {
        if (currentWeaponId != 0 && currentAmmoInClip > 0) {
            currentAmmoInClip--;
        }
    }

    public void updateAmmoOnReload(int newAmmoInClip, int totalAmmo) {
        currentAmmoInClip = newAmmoInClip;
        currentAmmo = totalAmmo;
    }

    public void toggleWeaponView() {
// Source comment
    }

    public void ShowHud() {
        if (main_hud != null) {
            main_hud.setVisibility(View.VISIBLE);
            Log.d(TAG, "HUD shown");

            if (isFirstShow) {
                isFirstShow = false;
                sendHudShownBroadcast();
            }
        }
    }

    public void HideHud() {
        if (main_hud != null) {
            main_hud.setVisibility(View.INVISIBLE);
            Log.d(TAG, "HUD hidden");
        }
    }

    private void sendHudShownBroadcast() {
        try {
            Intent hudShownIntent = new Intent("HUD_SHOWN");
            activity.sendBroadcast(hudShownIntent);
            Log.d(TAG, "Broadcast sent: HUD_SHOWN");
        } catch (Exception e) {
            Log.e(TAG, "Error sending broadcast: " + e.getMessage());
        }
    }

    public void updateRadarVisibility(boolean visible) {
        if (minimapWrap != null) {
            minimapWrap.setVisibility(visible ? View.VISIBLE : View.INVISIBLE);
        }
        if (minimapExpandBtn != null) {
            minimapExpandBtn.setVisibility(visible ? View.VISIBLE : View.INVISIBLE);
        }
    }

    public void setWeaponVisibility(boolean visible) {
// Source comment
    }

    public void setHealthVisibility(boolean visible) {
        if (healthRow != null) healthRow.setVisibility(visible ? View.VISIBLE : View.GONE);
    }

    public void setArmourVisibility(boolean visible) {
        if (armourRow != null) armourRow.setVisibility(visible ? View.VISIBLE : View.GONE);
    }

    public void setEatVisibility(boolean visible) {
        if (eatRow != null) eatRow.setVisibility(visible ? View.VISIBLE : View.GONE);
    }

    public void setMoneyVisibility(boolean visible) {
        if (moneyWrap != null) moneyWrap.setVisibility(visible ? View.VISIBLE : View.GONE);
    }

    public void setButtonsVisibility(boolean visible) {
        if (topRightGroup != null) topRightGroup.setVisibility(visible ? View.VISIBLE : View.GONE);
    }

    public void setLogoVisibility(boolean visible) {
        if (playerInfoWrap != null) playerInfoWrap.setVisibility(visible ? View.VISIBLE : View.GONE);
    }

    public void setMenuButtonClickListener(View.OnClickListener listener) {
        if (hud_button_menu != null) hud_button_menu.setOnClickListener(listener);
    }

    public void setStarButtonClickListener(View.OnClickListener listener) {
        if (hud_button_star != null) hud_button_star.setOnClickListener(listener);
    }

    public void setInvButtonClickListener(View.OnClickListener listener) {
        if (hud_button_inv != null) hud_button_inv.setOnClickListener(listener);
    }

    public void setShopButtonClickListener(View.OnClickListener listener) {
// Source comment
    }
}
