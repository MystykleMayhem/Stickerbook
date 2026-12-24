package com.stickerbook.loot;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonParser;
import com.mojang.serialization.JsonOps;
import com.stickerbook.config.StickerbookConfig;
import com.stickerbook.sticker.StickerKey;
import com.stickerbook.sticker.StickerRegistry;
import com.stickerbook.sticker.StickerRegistry.SetEntry;
import com.stickerbook.sticker.StickerSet;
import com.stickerbook.sticker.StickerSetFile;
import com.stickerbook.sticker.StickerSetMerger;
import com.stickerbook.sticker.StickerTiers;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import net.minecraft.resources.Identifier;
import net.minecraft.util.RandomSource;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

class StickerRollerTest {
    private static final Identifier SET_ID = Identifier.parse("stickerbook:vanilla_mobs");
    private static final int N = 1_000_000;
    private static StickerSet set;
    private static final StickerbookConfig CFG = new StickerbookConfig();
    private static final StickerRoller.Rates RATES = MobStickerDrops.rates(CFG);

    @BeforeAll
    static void load() throws Exception {
        try (Reader r = new InputStreamReader(StickerRollerTest.class.getResourceAsStream(
                "/data/stickerbook/sticker_sets/vanilla_mobs.json"), StandardCharsets.UTF_8)) {
            StickerSetFile file = StickerSetFile.CODEC.parse(JsonOps.INSTANCE, JsonParser.parseReader(r)).getOrThrow();
            StickerRegistry.replace(StickerSetMerger.merge(List.of(new StickerSetMerger.Source(SET_ID, file))));
        }
        set = StickerRegistry.set(SET_ID).orElseThrow();
    }

    private static SetEntry entry(String id) {
        return StickerRegistry.forEntity(Identifier.parse(id)).get(0);
    }

    @Test
    void defaultsMatchRequestedRates() {
        assertEquals(0.02, CFG.ownStickerChance);
        assertEquals(0.01, CFG.randomStickerChance);
        assertEquals(0.10, CFG.chestStickerChance);
        assertEquals(0.05, CFG.shinyChance);
        assertEquals(50, CFG.pityKills);
        assertEquals(0.005, CFG.lootingBonusPerLevel);
    }

    @Test
    void pityTriggersOnFiftiethDryKillAndResetsOnDrop() {
        java.util.UUID player = java.util.UUID.randomUUID();
        try {
            for (int i = 1; i < 50; i++) {
                assertFalse(PityTracker.recordDryKill(player, 50), "Should not trigger on kill " + i);
                assertEquals(i, PityTracker.killsSinceDrop(player));
            }
            assertTrue(PityTracker.recordDryKill(player, 50), "Must trigger on 50th dry kill");
            assertEquals(0, PityTracker.killsSinceDrop(player));

            PityTracker.recordDryKill(player, 50);
            PityTracker.recordDryKill(player, 50);
            assertEquals(2, PityTracker.killsSinceDrop(player));
            PityTracker.reset(player);
            assertEquals(0, PityTracker.killsSinceDrop(player));

            assertFalse(PityTracker.recordDryKill(player, 0), "0 disables pity");
        } finally {
            PityTracker.clear(player);
        }
    }

    @Test
    void killRollIsTwoPercentOwnOnePercentRandom() {
        RandomSource rnd = RandomSource.create(1);
        int own = 0, random = 0;
        for (int i = 0; i < N; i++) {
            switch (StickerRoller.rollKill(rnd, 0.02, 0.01)) {
                case OWN -> own++;
                case RANDOM -> random++;
                default -> {}
            }
        }
        assertEquals(0.02, own / (double) N, 0.001);
        assertEquals(0.01, random / (double) N, 0.001);
    }

    @Test
    void bossOverridesApply() {
        assertEquals(1.0, StickerRoller.ownChance(entry("minecraft:ender_dragon"), RATES));
        assertEquals(0.25, StickerRoller.ownChance(entry("minecraft:wither"), RATES));
        assertEquals(0.02, StickerRoller.ownChance(entry("minecraft:zombie"), RATES));
    }

    @Test
    void ownStickerMatchesVariantAndBaby() {
        RandomSource rnd = RandomSource.create(2);
        SetEntry cat = entry("minecraft:cat");
        assertEquals("calico", StickerRoller.ownSticker(cat, Optional.of("calico"), false, rnd, StickerTiers.ALL).variant());
        StickerKey baby = StickerRoller.ownSticker(cat, Optional.of("calico"), true, rnd, StickerTiers.ALL);
        assertTrue(baby.baby());
        assertFalse(baby.shiny());
        StickerKey noBabies = StickerRoller.ownSticker(cat, Optional.of("calico"), true, rnd, new StickerTiers(true, false, true));
        assertFalse(noBabies.baby());
        assertEquals("calico", noBabies.variant());
        assertFalse(StickerRoller.ownSticker(entry("minecraft:creeper"), Optional.of("default"), true, rnd, StickerTiers.ALL).baby());
    }

    @Test
    void unmatchedVariantFallsBackToRandomVariantOfSameMob() {
        RandomSource rnd = RandomSource.create(3);
        SetEntry fish = entry("minecraft:tropical_fish");
        Map<String, Integer> seen = new HashMap<>();
        for (int i = 0; i < 5000; i++) {
            StickerKey k = StickerRoller.ownSticker(fish, Optional.empty(), false, rnd, StickerTiers.ALL);
            assertEquals(fish.entry().id(), k.entry());
            seen.merge(k.variant(), 1, Integer::sum);
        }
        assertEquals(22, seen.size());
    }

    @Test
    void randomStickerIsUniformPerMobNotPerVariant() {
        RandomSource rnd = RandomSource.create(4);
        Map<Identifier, Integer> perEntry = new HashMap<>();
        int samples = 400_000;
        for (int i = 0; i < samples; i++) {
            StickerKey k = StickerRoller.randomSticker(List.of(set), rnd, StickerTiers.ALL).orElseThrow();
            assertFalse(k.shiny());
            perEntry.merge(k.entry(), 1, Integer::sum);
        }
        int entryCount = set.entries().size();
        assertEquals(entryCount, perEntry.size());
        double expected = samples / (double) entryCount;
        assertEquals(expected, perEntry.get(Identifier.parse("minecraft:tropical_fish")), expected * 0.05);
        assertEquals(expected, perEntry.get(Identifier.parse("minecraft:creeper")), expected * 0.05);
    }

    @Test
    void shinyRateIsFivePercentAndRespectsTiers() {
        RandomSource rnd = RandomSource.create(5);
        StickerKey creeper = new StickerKey(SET_ID, Identifier.parse("minecraft:creeper"), "default", false, false);
        int shiny = 0;
        for (int i = 0; i < N; i++) if (StickerRoller.maybeShiny(creeper, rnd, RATES).shiny()) shiny++;
        assertEquals(0.05, shiny / (double) N, 0.001);

        StickerRoller.Rates noShiny = new StickerRoller.Rates(0.02, 0.01, 1.0, new StickerTiers(true, true, false));
        assertFalse(StickerRoller.maybeShiny(creeper, rnd, noShiny).shiny());
    }
}
