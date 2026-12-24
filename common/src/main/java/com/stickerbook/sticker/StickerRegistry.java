package com.stickerbook.sticker;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import net.minecraft.resources.Identifier;

/** Holds the sticker sets loaded from the current data packs. Replaced wholesale on every /reload. */
public final class StickerRegistry {
    /** An entry together with the set it belongs to. */
    public record SetEntry(StickerSet set, StickerEntry entry) {}

    private static volatile Map<Identifier, StickerSet> sets = Map.of();
    private static volatile Map<Identifier, List<SetEntry>> byEntity = Map.of();

    private StickerRegistry() {}

    public static void replace(Map<Identifier, StickerSet> newSets) {
        Map<Identifier, List<SetEntry>> index = new HashMap<>();
        newSets.values().forEach(s -> s.entries().forEach(e ->
                index.computeIfAbsent(e.entityId(), k -> new ArrayList<>()).add(new SetEntry(s, e))));
        index.replaceAll((k, v) -> List.copyOf(v));
        sets = Map.copyOf(newSets);
        byEntity = Map.copyOf(index);
    }

    public static Map<Identifier, StickerSet> sets() {
        return sets;
    }

    public static Optional<StickerSet> set(Identifier id) {
        return Optional.ofNullable(sets.get(id));
    }

    public static Optional<StickerEntry> entry(StickerKey key) {
        return set(key.set()).flatMap(s -> s.entry(key.entry()));
    }

    /** Entries (across all sets) that render the given entity type. Usually zero or one. */
    public static List<SetEntry> forEntity(Identifier entityType) {
        return byEntity.getOrDefault(entityType, List.of());
    }

    /** True if the key refers to a sticker that exists under the given tiers. */
    public static boolean isValid(StickerKey key, StickerTiers tiers) {
        return set(key.set()).map(s -> s.entry(key.entry())
                .map(e -> s.stickers(e, tiers).contains(key))
                .orElse(false)).orElse(false);
    }

    /** All stickers across all loaded sets. */
    public static List<StickerKey> allStickers(StickerTiers tiers) {
        List<StickerKey> out = new ArrayList<>();
        sets.values().forEach(s -> out.addAll(s.stickers(tiers)));
        return out;
    }
}
