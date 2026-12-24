package com.stickerbook.bonus;

import com.stickerbook.album.AlbumData;
import com.stickerbook.sticker.StickerTiers;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import net.minecraft.resources.Identifier;

/** Holds all loaded bonus sets. Replaced wholesale on /reload. */
public final class BonusRegistry {
    private static volatile Map<Identifier, BonusSet> bonuses = Map.of();

    private BonusRegistry() {}

    public static void replace(Map<Identifier, BonusSet> next) {
        bonuses = Map.copyOf(next);
    }

    public static Map<Identifier, BonusSet> all() {
        return bonuses;
    }

    public static Optional<BonusSet> get(Identifier id) {
        return Optional.ofNullable(bonuses.get(id));
    }

    /** All bonus sets completed by a single album. */
    public static List<BonusSet> completedBy(AlbumData album, StickerTiers tiers) {
        List<BonusSet> out = new ArrayList<>();
        for (BonusSet b : bonuses.values()) {
            if (b.isCompletedBy(album, tiers)) out.add(b);
        }
        return out;
    }

    /** All bonus sets completed across any of the carried albums (deduplicated). */
    public static List<BonusSet> completedByAny(List<AlbumData> albums, StickerTiers tiers) {
        if (albums.isEmpty() || bonuses.isEmpty()) return List.of();
        List<BonusSet> out = new ArrayList<>();
        for (BonusSet b : bonuses.values()) {
            for (AlbumData album : albums) {
                if (b.isCompletedBy(album, tiers)) {
                    out.add(b);
                    break;
                }
            }
        }
        return out;
    }
}
