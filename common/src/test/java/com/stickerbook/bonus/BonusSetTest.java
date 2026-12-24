package com.stickerbook.bonus;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonParser;
import com.mojang.serialization.JsonOps;
import com.stickerbook.album.AlbumData;
import com.stickerbook.sticker.StickerKey;
import com.stickerbook.sticker.StickerRegistry;
import com.stickerbook.sticker.StickerSet;
import com.stickerbook.sticker.StickerSetFile;
import com.stickerbook.sticker.StickerSetMerger;
import com.stickerbook.sticker.StickerTiers;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.SharedConstants;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.Bootstrap;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/** Validates AlbumData and all shipped sticker_bonuses/*.json against Minecraft 26.3's registries. */
class BonusSetTest {
    private static final Identifier VANILLA_SET = Identifier.parse("stickerbook:vanilla_mobs");
    private static final List<String> SHIPPED_BONUSES = List.of(
            "ghast_family", "ocean_life", "nether_denizens", "feline_friends", "cave_dwellers", "boss_slayers");

    private static Map<Identifier, BonusSet> bonuses;

    @BeforeAll
    static void load() throws Exception {
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
        try (Reader r = new InputStreamReader(BonusSetTest.class.getResourceAsStream(
                "/data/stickerbook/sticker_sets/vanilla_mobs.json"), StandardCharsets.UTF_8)) {
            StickerSetFile file = StickerSetFile.CODEC.parse(JsonOps.INSTANCE, JsonParser.parseReader(r)).getOrThrow();
            StickerRegistry.replace(StickerSetMerger.merge(List.of(new StickerSetMerger.Source(VANILLA_SET, file))));
        }
        bonuses = new LinkedHashMap<>();
        for (String name : SHIPPED_BONUSES) {
            Identifier id = Identifier.fromNamespaceAndPath("stickerbook", name);
            String path = "/data/stickerbook/sticker_bonuses/" + name + ".json";
            try (Reader r = new InputStreamReader(BonusSetTest.class.getResourceAsStream(path), StandardCharsets.UTF_8)) {
                BonusSet.Definition def = BonusSet.Definition.CODEC
                        .parse(JsonOps.INSTANCE, JsonParser.parseReader(r)).getOrThrow();
                bonuses.put(id, def.withId(id));
            }
        }
        BonusRegistry.replace(bonuses);
    }

    @Test
    void allShippedBonusesReferenceValidEntriesAndEffects() {
        StickerSet set = StickerRegistry.set(VANILLA_SET).orElseThrow();
        for (BonusSet b : bonuses.values()) {
            assertFalse(b.entries().isEmpty(), b.id() + " has no entries");
            assertFalse(b.perks().isEmpty(), b.id() + " has no perks");
            for (Identifier entryId : b.entries()) {
                assertTrue(set.entry(entryId).isPresent(), b.id() + " references unknown entry " + entryId);
            }
            for (BonusPerk perk : b.perks()) {
                if (perk instanceof BonusPerk.MobEffectPerk effect) {
                    assertTrue(BuiltInRegistries.MOB_EFFECT.containsKey(effect.effect()),
                            b.id() + " references unknown mob effect " + effect.effect());
                }
            }
        }
    }

    @Test
    void ghastFamilyRequiresAllThreeAndGrantsFlight() {
        BonusSet ghast = bonuses.get(Identifier.parse("stickerbook:ghast_family"));
        List<StickerKey> required = ghast.requiredStickers(StickerTiers.ALL);
        // ghast + happy_ghast + baby happy_ghast (non-shiny)
        assertEquals(3, required.size());
        assertTrue(ghast.perks().stream().anyMatch(p -> p instanceof BonusPerk.CreativeFlight));

        AlbumData partial = AlbumData.EMPTY.withCollected(required.get(0)).withCollected(required.get(1));
        assertFalse(ghast.isCompletedBy(partial, StickerTiers.ALL));

        AlbumData complete = partial.withCollected(required.get(2));
        assertTrue(ghast.isCompletedBy(complete, StickerTiers.ALL));
        assertEquals(List.of(ghast), BonusRegistry.completedBy(complete, StickerTiers.ALL));
    }

    @Test
    void bossSlayersAddsOnePercentDropBonus() {
        BonusSet bosses = bonuses.get(Identifier.parse("stickerbook:boss_slayers"));
        AlbumData album = AlbumData.EMPTY;
        for (StickerKey k : bosses.requiredStickers(StickerTiers.ALL)) {
            album = album.withCollected(k);
        }
        List<BonusSet> active = BonusRegistry.completedBy(album, StickerTiers.ALL);
        assertEquals(0.01, BonusEffectManager.dropBonus(active), 1e-9);
    }

    @Test
    void albumDataRoundTripsCodecAndTracksDuplicates() {
        StickerKey k = new StickerKey(VANILLA_SET, Identifier.parse("minecraft:ghast"), "default", false, true);
        AlbumData data = AlbumData.EMPTY
                .withCollected(k)
                .withDuplicatesAdded(142)
                .withDuplicatesSpent(100)
                .withPage(VANILLA_SET, 5);
        assertEquals(42, data.duplicateCount());
        assertTrue(data.has(k));
        assertThrows(IllegalArgumentException.class, () -> data.withDuplicatesSpent(50));

        var encoded = AlbumData.CODEC.encodeStart(JsonOps.INSTANCE, data).getOrThrow();
        AlbumData decoded = AlbumData.CODEC.parse(JsonOps.INSTANCE, encoded).getOrThrow();
        assertEquals(data, decoded);
    }
}
