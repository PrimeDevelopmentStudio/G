package com.brevo.mobile.game.ui.spawn;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.brevo.mobile.game.R;

import java.util.ArrayList;
import java.util.List;

public class SpawnSelectionActivity extends AppCompatActivity {

    public static final String EXTRA_SELECTED_SPAWN_ID = "spawn_selected_id";
    public static final String EXTRA_SPAWN_IDS = "spawn_ids";
    public static final String EXTRA_SPAWN_TITLES = "spawn_titles";
    public static final String EXTRA_SPAWN_AVAILABILITY = "spawn_availability";
    public static final String EXTRA_SPAWN_REASONS = "spawn_reasons";

    private final List<SpawnData> spawns = new ArrayList<>();
    private RecyclerView spawnsRc;
    private SpawnAdapter adapter;
    private TextView enterButton;
    private int selectedSpawnId = -1;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        applyImmersive();
        setContentView(R.layout.spawn_selection_layout);

        spawnsRc = findViewById(R.id.spawns_rc);
        enterButton = findViewById(R.id.enter_button);

        LinearLayoutManager layoutManager = new LinearLayoutManager(this, LinearLayoutManager.HORIZONTAL, false) {
            @Override
            public boolean canScrollHorizontally() {
                return false;
            }
        };
        spawnsRc.setLayoutManager(layoutManager);
        spawnsRc.setOverScrollMode(View.OVER_SCROLL_NEVER);

        adapter = new SpawnAdapter(spawns, spawnData -> {
            selectedSpawnId = spawnData.getSpawnId();
            adapter.setSelectedSpawnId(selectedSpawnId);
        });
        spawnsRc.setAdapter(adapter);

        if (enterButton != null) {
            enterButton.setOnClickListener(v -> SpawnBridge.nativeSendSpawnSelect(selectedSpawnId));
        }

        applyIntent(getIntent());
    }

    @Override
    protected void onResume() {
        super.onResume();
        applyImmersive();
    }

    @Override
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        setIntent(intent);
        applyIntent(intent);
    }

    @Override
    public void onBackPressed() {
        SpawnBridge.nativeSendSpawnHide();
        super.onBackPressed();
    }

    private int resolveBackgroundResId(int spawnId) {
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

    private void applyIntent(Intent intent) {
        if (intent == null) {
            return;
        }

        selectedSpawnId = intent.getIntExtra(EXTRA_SELECTED_SPAWN_ID, -1);
        int[] spawnIds = intent.getIntArrayExtra(EXTRA_SPAWN_IDS);
        String[] titles = intent.getStringArrayExtra(EXTRA_SPAWN_TITLES);
        boolean[] availability = intent.getBooleanArrayExtra(EXTRA_SPAWN_AVAILABILITY);
        String[] reasons = intent.getStringArrayExtra(EXTRA_SPAWN_REASONS);

        int[] safeIds;
        if (spawnIds != null && spawnIds.length > 0) {
            int count = Math.min(spawnIds.length, 5);
            safeIds = new int[count];
            System.arraycopy(spawnIds, 0, safeIds, 0, count);
        } else {
            safeIds = new int[] {
                    SpawnData.SPAWN_STATION,
                    SpawnData.SPAWN_HOME,
                    SpawnData.SPAWN_FACTION,
                    SpawnData.SPAWN_FAMILY,
                    SpawnData.SPAWN_LAST_PLACE
            };
        }

        if (selectedSpawnId < 0 && safeIds.length > 0) {
            selectedSpawnId = safeIds[0];
        }

        spawns.clear();

        for (int i = 0; i < safeIds.length; i++) {
            int spawnId = safeIds[i];
            String rawTitle = (titles != null && i < titles.length) ? titles[i] : null;
            boolean available = availability == null || i >= availability.length || availability[i];
            String reason = (reasons != null && i < reasons.length) ? reasons[i] : null;

            spawns.add(new SpawnData(
                    spawnId,
                    SpawnData.normalizeTitle(spawnId, rawTitle),
                    SpawnData.resolveDescription(spawnId, reason, available),
                    resolveBackgroundResId(spawnId),
                    available,
                    available ? "" : (reason == null ? "" : reason)
            ));
        }

        adapter.replaceData(new ArrayList<>(spawns));
        adapter.setSelectedSpawnId(selectedSpawnId);
    }

    private void applyImmersive() {
        int flags = View.SYSTEM_UI_FLAG_LAYOUT_STABLE
                | View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN
                | View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION
                | View.SYSTEM_UI_FLAG_FULLSCREEN
                | View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
                | View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY;
        getWindow().getDecorView().setSystemUiVisibility(flags);
    }
}
