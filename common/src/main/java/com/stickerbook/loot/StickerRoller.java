package com.stickerbook.loot;

import com.stickerbook.sticker.StickerEntry;
import com.stickerbook.sticker.StickerKey;
import com.stickerbook.sticker.StickerRegistry.SetEntry;
import com.stickerbook.sticker.StickerSet;
import com.stickerbook.sticker.StickerTiers;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import net.minecraft.util.RandomSource;

/**
 * Pure drop-roll logic (no world access), so it can be unit tested.
 */
public final class StickerRoller {

    /** Drop settings, decoupled from the config class for testing. */
    public record Rates(double ownChance, double randomChance, double shinyChance, StickerTiers tiers) {}

    public enum Outcome { NONE, OWN, RANDOM }

    private StickerRoller() {}

    /** Decides what a kill drops. {@code ownChance} is the effective chance for this mob (entry override applied). */
    public static Outcome rollKill(RandomSource random, double ownChance, double randomChance) {
        double r = random.nextDouble();
        if (r < ownChance) return Outcome.OWN;
        if (r < ownChance + randomChance) return Outcome.RANDOM;
        return Outcome.NONE;
    }

    public static double ownChance(SetEntry entry, Rates rates) {
        return entry.entry().dropChance().orElse(rates.ownChance());
    }

    /** The killed mob's own sticker (non-shiny; call {@link #maybeShiny} after). */
    public static StickerKey ownSticker(SetEntry se, Optional<String> variantId, boolean isBaby,
                                        RandomSource random, StickerTiers tiers) {
        StickerSet set = se.set();
        StickerEntry entry = se.entry();
        List<StickerKey> candidates = nonShiny(set.stickers(entry, tiers));
        if (isBaby && entry.baby() && tiers.babies()) {
            for (StickerKey k : candidates) if (k.baby()) return k;
        }
        List<StickerKey> adults = candidates.stream().filter(k -> !k.baby()).toList();
        if (variantId.isPresent()) {
            for (StickerKey k : adults) if (k.variant().equals(variantId.get())) return k;
        }
        return adults.get(random.nextInt(adults.size()));
    }

    /** A random sticker: pick an entry weighted by {@code weight}, then a uniform non-shiny sticker of that entry. */
    public static Optional<StickerKey> randomSticker(Collection<StickerSet> sets, RandomSource random, StickerTiers tiers) {
        List<SetEntry> pool = new ArrayList<>();
        long total = 0;
        for (StickerSet s : sets) {
            for (StickerEntry e : s.entries()) {
                if (e.weight() > 0) {
                    pool.add(new SetEntry(s, e));
                    total += e.weight();
                }
            }
        }
        if (total <= 0) return Optional.empty();
        long pick = (long) (random.nextDouble() * total);
        for (SetEntry se : pool) {
            pick -= se.entry().weight();
            if (pick < 0) {
                List<StickerKey> keys = nonShiny(se.set().stickers(se.entry(), tiers));
                return Optional.of(keys.get(random.nextInt(keys.size())));
            }
        }
        return Optional.empty();
    }

    /** Upgrades the key to shiny with {@code shinyChance}, if a shiny version exists under these tiers. */
    public static StickerKey maybeShiny(StickerKey key, RandomSource random, Rates rates) {
        if (rates.shinyChance() <= 0 || random.nextDouble() >= rates.shinyChance()) return key;
        StickerKey shiny = key.asShiny();
        return com.stickerbook.sticker.StickerRegistry.set(key.set())
                .flatMap(s -> s.entry(key.entry()).map(e -> s.stickers(e, rates.tiers()).contains(shiny)))
                .orElse(false) ? shiny : key;
    }

    private static List<StickerKey> nonShiny(List<StickerKey> keys) {
        return keys.stream().filter(k -> !k.shiny()).toList();
    }
}
