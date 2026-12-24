package com.stickerbook.loot;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Tracks per-player dry streaks (valid mob kills since last sticker drop) to guarantee a random
 * sticker once {@code pityKills} is reached. Resets to 0 on any natural or pity drop.
 */
public final class PityTracker {
    private static final Map<UUID, Integer> KILLS_SINCE_DROP = new ConcurrentHashMap<>();

    private PityTracker() {}

    /**
     * Records a kill that did not produce a natural sticker drop.
     *
     * @return {@code true} if the player reached {@code threshold} and should receive a guaranteed pity drop
     */
    public static boolean recordDryKill(UUID playerId, int threshold) {
        if (threshold <= 0) return false;
        int next = KILLS_SINCE_DROP.getOrDefault(playerId, 0) + 1;
        if (next >= threshold) {
            KILLS_SINCE_DROP.put(playerId, 0);
            return true;
        }
        KILLS_SINCE_DROP.put(playerId, next);
        return false;
    }

    /** Resets the player's dry-streak counter after a natural sticker drop. */
    public static void reset(UUID playerId) {
        KILLS_SINCE_DROP.put(playerId, 0);
    }

    /** Returns the player's current kills since their last sticker drop. */
    public static int killsSinceDrop(UUID playerId) {
        return KILLS_SINCE_DROP.getOrDefault(playerId, 0);
    }

    /** Removes tracking for a player (used in tests or cleanup). */
    public static void clear(UUID playerId) {
        KILLS_SINCE_DROP.remove(playerId);
    }
}
