package com.brevo.mobile.game.ui.spawn;

public class SpawnData {
    public static final int SPAWN_STATION = 0;
    public static final int SPAWN_HOME = 1;
    public static final int SPAWN_FACTION = 2;
    public static final int SPAWN_FAMILY = 3;
    public static final int SPAWN_LAST_PLACE = 4;

    private final int spawnId;
    private final String title;
    private final String description;
    private final int backgroundResId;
    private final boolean available;
    private final String unavailableReason;

    public SpawnData(int spawnId, String title, String description, int backgroundResId, boolean available, String unavailableReason) {
        this.spawnId = spawnId;
        this.title = title;
        this.description = description;
        this.backgroundResId = backgroundResId;
        this.available = available;
        this.unavailableReason = unavailableReason == null ? "" : unavailableReason;
    }

    public int getSpawnId() { return spawnId; }
    public String getTitle() { return title; }
    public String getDescription() { return description; }
    public int getBackgroundResId() { return backgroundResId; }
    public boolean isAvailable() { return available; }
    public String getUnavailableReason() { return unavailableReason; }

    public static String getDefaultTitle(int spawnId) {
        switch (spawnId) {
            case SPAWN_STATION: return "VOKZAL";
            case SPAWN_HOME: return "DOM";
            case SPAWN_FACTION: return "FRAKTsIYa";
            case SPAWN_FAMILY: return "SEMYa";
            case SPAWN_LAST_PLACE: return "POSLEDNEE MESTO";
            default: return "TOChKA VYKhODA";
        }
    }

    public static String getDefaultDescription(int spawnId) {
        switch (spawnId) {
            case SPAWN_STATION: return "Text";
            case SPAWN_HOME: return "Text";
            case SPAWN_FACTION: return "Text";
            case SPAWN_FAMILY: return "Text";
            case SPAWN_LAST_PLACE: return "Text";
            default: return "Text";
        }
    }

    public static boolean isKnownSpawnId(int spawnId) {
        return spawnId >= SPAWN_STATION && spawnId <= SPAWN_LAST_PLACE;
    }

    public static String normalizeTitle(int spawnId, String rawTitle) {
        if (rawTitle == null) {
            return getDefaultTitle(spawnId);
        }

        String normalized = rawTitle.trim();
        if (normalized.isEmpty()) {
            return getDefaultTitle(spawnId);
        }

        return normalized;
    }

    public static String resolveDescription(int spawnId, String reason, boolean available) {
        String normalizedReason = reason == null ? "" : reason.trim();
        if (!normalizedReason.isEmpty()) {
            return normalizedReason;
        }
        return getDefaultDescription(spawnId);
    }
}
