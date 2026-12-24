package com.stickerbook.sticker;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.fail;

import com.google.gson.JsonParser;
import com.mojang.serialization.JsonOps;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.SharedConstants;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.TagParser;
import net.minecraft.resources.Identifier;
import net.minecraft.server.Bootstrap;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.animal.fish.TropicalFish;
import net.minecraft.world.entity.npc.villager.VillagerData;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/** Validates the shipped vanilla_mobs.json against Minecraft 26.3's own registries. */
class VanillaMobsSetTest {
    private static final Identifier SET_ID = Identifier.parse("stickerbook:vanilla_mobs");
    private static StickerSet set;

    @BeforeAll
    static void load() throws Exception {
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
        String path = "/data/stickerbook/sticker_sets/vanilla_mobs.json";
        try (Reader r = new InputStreamReader(VanillaMobsSetTest.class.getResourceAsStream(path), StandardCharsets.UTF_8)) {
            StickerSetFile file = StickerSetFile.CODEC.parse(JsonOps.INSTANCE, JsonParser.parseReader(r)).getOrThrow();
            set = StickerSetMerger.merge(List.of(new StickerSetMerger.Source(SET_ID, file))).get(SET_ID);
        }
        assertNotNull(set);
    }

    @Test
    void stickerKeysAreUnique() {
        List<StickerKey> all = set.stickers(StickerTiers.ALL);
        assertEquals(all.size(), new HashSet<>(all).size());
    }

    @Test
    void everyEntityExists() {
        for (StickerEntry e : set.entries()) {
            assertTrue(BuiltInRegistries.ENTITY_TYPE.containsKey(e.entityId()), "unknown entity " + e.entityId());
        }
    }

    @Test
    void everyEntityIsCoveredExceptKnownExclusions() {
        Set<Identifier> inSet = new HashSet<>();
        set.entries().forEach(e -> inSet.add(e.entityId()));
        Set<String> excluded = Set.of("player", "armor_stand", "giant", "illusioner");
        List<Identifier> missing = new ArrayList<>();
        BuiltInRegistries.ENTITY_TYPE.entrySet().forEach(entry -> {
            var type = entry.getValue();
            Identifier id = entry.getKey().identifier();
            boolean living = type.getCategory() != MobCategory.MISC
                    || Set.of("villager", "iron_golem", "snow_golem", "copper_golem").contains(id.getPath());
            if (living && !excluded.contains(id.getPath()) && !inSet.contains(id)) {
                missing.add(id);
            }
        });
        if (!missing.isEmpty()) {
            fail("Mobs not in vanilla set: " + missing);
        }
    }

    @Test
    void allNbtParses() throws Exception {
        for (StickerEntry e : set.entries()) {
            if (e.nbt().isPresent()) TagParser.parseCompoundFully(e.nbt().get());
            for (StickerVariant v : e.variants()) {
                if (v.nbt().isPresent()) TagParser.parseCompoundFully(v.nbt().get());
            }
        }
    }

    @Test
    void villagerVariantsExist() throws Exception {
        StickerEntry villager = set.entry(Identifier.parse("minecraft:villager")).orElseThrow();
        assertEquals(BuiltInRegistries.VILLAGER_TYPE.size(), villager.variants().size());
        for (StickerVariant v : villager.variants()) {
            CompoundTag data = TagParser.parseCompoundFully(v.nbt().orElseThrow()).getCompoundOrEmpty("VillagerData");
            Identifier typeId = Identifier.parse(data.getStringOr("type", ""));
            assertTrue(BuiltInRegistries.VILLAGER_TYPE.containsKey(typeId));
            VillagerData decoded = VillagerData.CODEC.parse(NbtOps.INSTANCE, data).getOrThrow();
            assertEquals(typeId, decoded.type().unwrapKey().orElseThrow().identifier());
        }
    }

    @Test
    void tropicalFishMatchesPredefinedVariants() throws Exception {
        StickerEntry fish = set.entry(Identifier.parse("minecraft:tropical_fish")).orElseThrow();
        List<TropicalFish.Variant> expected = TropicalFish.COMMON_VARIANTS;
        assertEquals(expected.size(), fish.variants().size());
        for (int i = 0; i < expected.size(); i++) {
            int packed = TagParser.parseCompoundFully(fish.variants().get(i).nbt().orElseThrow()).getIntOr("Variant", -1);
            assertEquals(expected.get(i).getPackedId(), packed, "fish #" + i + " " + fish.variants().get(i).id());
        }
    }
}
