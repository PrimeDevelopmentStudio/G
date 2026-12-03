package com.brevo.mobile.game.ui.spawn;

import android.app.Activity;
import android.app.Dialog;
import android.graphics.Color;
import android.graphics.drawable.ColorDrawable;
import android.os.Build;
import android.view.View;
import android.view.Window;
import android.view.WindowManager;
import android.widget.TextView;

import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.brevo.mobile.game.R;

import java.lang.ref.WeakReference;
import java.util.ArrayList;
import java.util.List;

public final class SpawnBridge {

    private static WeakReference<Activity> hostRef = new WeakReference<>(null);
    private static Dialog dialog;
    private static RecyclerView spawnsRc;
    private static SpawnAdapter adapter;
    private static TextView enterButton;
    private static final List<SpawnData> spawns = new ArrayList<>();
    private static int selectedSpawnId = -1;
    private static boolean suppressHideCallback = false;

    private SpawnBridge() {
    }

    public static void show(Activity activity, int selectedSpawnId, int[] spawnIds, String[] titles, boolean[] availability, String[] reasons) {
        if (activity == null) {
            return;
        }

        activity.runOnUiThread(() -> {
            recreateDialogIfNeeded(activity);
            ensureDialog(activity);
            applyData(selectedSpawnId, spawnIds, titles, availability, reasons);

            if (dialog != null && !dialog.isShowing()) {
                dialog.show();
                applyImmersive(dialog.getWindow());
            }
        });
    }

    public static void hide(Activity activity) {
        Activity target = activity != null ? activity : hostRef.get();
        if (target == null) {
            dismissDialogSilently();
            return;
        }

        target.runOnUiThread(SpawnBridge::dismissDialogSilently);
    }

    public static void updateData(Activity activity, int selectedSpawnId, int[] spawnIds, String[] titles, boolean[] availability, String[] reasons) {
        Activity target = activity != null ? activity : hostRef.get();
        if (target == null) {
            return;
        }

        target.runOnUiThread(() -> {
            recreateDialogIfNeeded(target);
            ensureDialog(target);
            applyData(selectedSpawnId, spawnIds, titles, availability, reasons);
            if (dialog != null) {
                applyImmersive(dialog.getWindow());
            }
        });
    }

    private static void recreateDialogIfNeeded(Activity activity) {
        Activity currentHost = hostRef.get();
        if (dialog != null && currentHost != null && currentHost != activity) {
            dismissDialogSilently();
        }
        hostRef = new WeakReference<>(activity);
    }

    private static void ensureDialog(Activity activity) {
        if (dialog != null) {
            return;
        }

        dialog = new Dialog(activity, android.R.style.Theme_Black_NoTitleBar_Fullscreen);
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE);
        dialog.setContentView(R.layout.spawn_selection_layout);
        dialog.setCancelable(true);
        dialog.setCanceledOnTouchOutside(false);
        dialog.setOnDismissListener(dialogInterface -> {
            if (!suppressHideCallback) {
                dispatchHideIfNeeded();
            }
            clearDialogRefs();
        });

        Window window = dialog.getWindow();
        if (window != null) {
            window.setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
            window.setLayout(WindowManager.LayoutParams.MATCH_PARENT, WindowManager.LayoutParams.MATCH_PARENT);
            window.addFlags(WindowManager.LayoutParams.FLAG_FULLSCREEN);
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                WindowManager.LayoutParams attrs = window.getAttributes();
                attrs.layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES;
                window.setAttributes(attrs);
            }
            applyImmersive(window);
        }

        spawnsRc = dialog.findViewById(R.id.spawns_rc);
        enterButton = dialog.findViewById(R.id.enter_button);

        if (spawnsRc != null) {
            LinearLayoutManager layoutManager = new LinearLayoutManager(activity, LinearLayoutManager.HORIZONTAL, false) {
                @Override
                public boolean canScrollHorizontally() {
                    return false;
                }
            };
            spawnsRc.setLayoutManager(layoutManager);
            spawnsRc.setOverScrollMode(View.OVER_SCROLL_NEVER);
            adapter = new SpawnAdapter(spawns, spawnData -> {
                selectedSpawnId = spawnData.getSpawnId();
                if (adapter != null) {
                    adapter.setSelectedSpawnId(selectedSpawnId);
                }
            });
            spawnsRc.setAdapter(adapter);
        }

        if (enterButton != null) {
            enterButton.setOnClickListener(v -> {
                if (selectedSpawnId < 0 && !spawns.isEmpty()) {
                    selectedSpawnId = spawns.get(0).getSpawnId();
                }
                v.animate().scaleX(0.96f).scaleY(0.96f).setDuration(70L).withEndAction(() ->
                        v.animate().scaleX(1.0f).scaleY(1.0f).setDuration(90L).withEndAction(() ->
                                nativeSendSpawnSelect(selectedSpawnId)
                        ).start()
                ).start();
            });
        }
    }

    private static void applyData(int newSelectedSpawnId, int[] spawnIds, String[] titles, boolean[] availability, String[] reasons) {
        spawns.clear();

        int[] safeIds = normalizeSpawnIds(spawnIds, titles);
        String[] safeTitles = normalizeTitles(safeIds, titles);
        boolean[] safeAvailability = normalizeAvailability(safeIds, availability);
        String[] safeReasons = normalizeReasons(safeIds, reasons, safeAvailability);

        if (newSelectedSpawnId < 0 && safeIds.length > 0) {
            selectedSpawnId = safeIds[0];
        } else {
            selectedSpawnId = newSelectedSpawnId;
        }

        for (int i = 0; i < safeIds.length; i++) {
            int spawnId = safeIds[i];
            String normalizedTitle = SpawnData.normalizeTitle(spawnId, safeTitles[i]);
            String description = SpawnData.resolveDescription(spawnId, safeReasons[i], safeAvailability[i]);

            spawns.add(new SpawnData(
                    spawnId,
                    normalizedTitle,
                    description,
                    resolveBackgroundResId(spawnId),
                    safeAvailability[i],
                    safeAvailability[i] ? "" : safeReasons[i]
            ));
        }

        if (adapter != null) {
            adapter.replaceData(new ArrayList<>(spawns));
            adapter.setSelectedSpawnId(selectedSpawnId);
        }
    }

    private static int[] normalizeSpawnIds(int[] spawnIds, String[] titles) {
        if (spawnIds != null && spawnIds.length > 0) {
            int count = Math.min(spawnIds.length, 5);
            int[] trimmed = new int[count];
            System.arraycopy(spawnIds, 0, trimmed, 0, count);
            return trimmed;
        }

        int titleCount = titles != null ? Math.min(titles.length, 5) : 0;
        if (titleCount > 0) {
            int[] ids = new int[titleCount];
            for (int i = 0; i < titleCount; i++) {
                ids[i] = i;
            }
            return ids;
        }

        return new int[] {
                SpawnData.SPAWN_STATION,
                SpawnData.SPAWN_HOME,
                SpawnData.SPAWN_FACTION,
                SpawnData.SPAWN_FAMILY,
                SpawnData.SPAWN_LAST_PLACE
        };
    }

    private static String[] normalizeTitles(int[] spawnIds, String[] titles) {
        String[] safeTitles = new String[spawnIds.length];
        for (int i = 0; i < spawnIds.length; i++) {
            String title = (titles != null && i < titles.length) ? titles[i] : null;
            safeTitles[i] = SpawnData.normalizeTitle(spawnIds[i], title);
        }
        return safeTitles;
    }

    private static boolean[] normalizeAvailability(int[] spawnIds, boolean[] availability) {
        boolean[] safe = new boolean[spawnIds.length];
        for (int i = 0; i < spawnIds.length; i++) {
            safe[i] = availability == null || i >= availability.length || availability[i];
        }
        return safe;
    }

    private static String[] normalizeReasons(int[] spawnIds, String[] reasons, boolean[] availability) {
        String[] safe = new String[spawnIds.length];
        for (int i = 0; i < spawnIds.length; i++) {
            String reason = (reasons != null && i < reasons.length) ? reasons[i] : null;
            safe[i] = SpawnData.resolveDescription(spawnIds[i], reason, availability[i]);
        }
        return safe;
    }

    private static int resolveBackgroundResId(int spawnId) {
        switch (spawnId) {
            case SpawnData.SPAWN_STATION:
                return R.drawable.spawn_selection_railway_bg;
            case SpawnData.SPAWN_HOME:
                return R.drawable.spawn_selection_house_bg;
            case SpawnData.SPAWN_FACTION:
                return R.drawable.spawn_selection_org_bg;
            case SpawnData.SPAWN_FAMILY:
                return R.drawable.spawn_selection_family_bg;
            case SpawnData.SPAWN_LAST_PLACE:
                return R.drawable.spawn_selection_last_entry_bg;
            default:
                return R.drawable.spawn_selection_house_bg;
        }
    }

    private static void dispatchHideIfNeeded() {
        if (!suppressHideCallback) {
            nativeSendSpawnHide();
        }
    }

    private static void dismissDialogSilently() {
        if (dialog == null) {
            clearDialogRefs();
            return;
        }

        suppressHideCallback = true;
        try {
            if (dialog.isShowing()) {
                dialog.dismiss();
            } else {
                clearDialogRefs();
            }
        } finally {
            suppressHideCallback = false;
        }
    }

    private static void clearDialogRefs() {
        dialog = null;
        spawnsRc = null;
        adapter = null;
        enterButton = null;
    }

    private static void applyImmersive(Window window) {
        if (window == null) {
            return;
        }

        View decorView = window.getDecorView();
        if (decorView == null) {
            return;
        }

        int flags = View.SYSTEM_UI_FLAG_LAYOUT_STABLE
                | View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN
                | View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION
                | View.SYSTEM_UI_FLAG_FULLSCREEN
                | View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
                | View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY;

        decorView.setSystemUiVisibility(flags);
    }

    public static native void nativeSendSpawnSelect(int spawnId);
    public static native void nativeSendSpawnHide();
}
