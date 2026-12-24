package com.stickerbook.sticker;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import net.minecraft.resources.Identifier;

/**
 * A fully merged, immutable sticker set. Entry order defines the album order; an entry's
 * album number is its 1-based position.
 */
public record StickerSet(Identifier id, String name, boolean shiny, List<StickerEntry> entries) {

    public StickerSet {
        entries = List.copyOf(entries);
    }

    public Optional<StickerEntry> entry(Identifier entryId) {
        return entries.stream().filter(e -> e.id().equals(entryId)).findFirst();
    }

    /** 1-based album number, or -1 if the entry is not in this set. */
    public int number(Identifier entryId) {
        for (int i = 0; i < entries.size(); i++) {
            if (entries.get(i).id().equals(entryId)) return i + 1;
        }
        return -1;
    }

    /** Every collectible sticker in this set, in album order, for the given tier settings. */
    public List<StickerKey> stickers(StickerTiers tiers) {
        List<StickerKey> out = new ArrayList<>();
        for (StickerEntry entry : entries) {
            out.addAll(stickers(entry, tiers));
        }
        return out;
    }

    /** Every collectible sticker for a single entry. Order: variants, then baby; each followed by its shiny. */
    public List<StickerKey> stickers(StickerEntry entry, StickerTiers tiers) {
        boolean shinies = tiers.shiny() && shiny && entry.shiny().orElse(true);
        List<StickerVariant> variants = entry.variantsOrDefault();
        if (!tiers.variants()) variants = variants.subList(0, 1);

        List<StickerKey> out = new ArrayList<>();
        for (StickerVariant v : variants) {
            addWithShiny(out, new StickerKey(id, entry.id(), v.id(), false, false), shinies);
        }
        if (entry.baby() && tiers.babies()) {
            addWithShiny(out, new StickerKey(id, entry.id(), variants.get(0).id(), true, false), shinies);
        }
        return out;
    }

    private static void addWithShiny(List<StickerKey> out, StickerKey key, boolean shinies) {
        out.add(key);
        if (shinies) out.add(key.asShiny());
    }
}
