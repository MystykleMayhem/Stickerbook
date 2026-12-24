package com.stickerbook.sticker;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonParser;
import com.mojang.serialization.JsonOps;
import java.util.List;
import java.util.Map;
import net.minecraft.resources.Identifier;
import org.junit.jupiter.api.Test;

class StickerSetMergerTest {
    private static final Identifier SET = Identifier.parse("stickerbook:test");

    private static StickerSetMerger.Source src(String fileId, String json) {
        StickerSetFile file = StickerSetFile.CODEC.parse(JsonOps.INSTANCE, JsonParser.parseString(json)).getOrThrow();
        return new StickerSetMerger.Source(Identifier.parse(fileId), file);
    }

    private static List<String> ids(StickerSet set) {
        return set.entries().stream().map(e -> e.id().toString()).toList();
    }

    @Test
    void secondPackAppendsToSameSet() {
        Map<Identifier, StickerSet> sets = StickerSetMerger.merge(List.of(
                src("stickerbook:test", "{\"name\":\"Test\",\"entries\":[{\"id\":\"minecraft:pig\"},{\"id\":\"minecraft:cow\"}]}"),
                src("stickerbook:test", "{\"entries\":[{\"id\":\"mymod:bear\"}]}")));
        StickerSet set = sets.get(SET);
        assertEquals(List.of("minecraft:pig", "minecraft:cow", "mymod:bear"), ids(set));
        assertEquals("Test", set.name());
        assertEquals(3, set.number(Identifier.parse("mymod:bear")));
    }

    @Test
    void separateFileCanTargetSetById() {
        Map<Identifier, StickerSet> sets = StickerSetMerger.merge(List.of(
                src("stickerbook:test", "{\"entries\":[{\"id\":\"minecraft:pig\"}]}"),
                src("mymod:addon", "{\"set\":\"stickerbook:test\",\"entries\":[{\"id\":\"mymod:bear\"}]}")));
        assertEquals(1, sets.size());
        assertEquals(List.of("minecraft:pig", "mymod:bear"), ids(sets.get(SET)));
    }

    @Test
    void redefiningEntryReplacesInPlace() {
        StickerSet set = StickerSetMerger.merge(List.of(
                src("stickerbook:test", "{\"entries\":[{\"id\":\"minecraft:pig\"},{\"id\":\"minecraft:cow\"}]}"),
                src("stickerbook:test", "{\"entries\":[{\"id\":\"minecraft:pig\",\"baby\":true}]}"))).get(SET);
        assertEquals(List.of("minecraft:pig", "minecraft:cow"), ids(set));
        assertTrue(set.entries().get(0).baby());
    }

    @Test
    void removeAndReplace() {
        StickerSet removed = StickerSetMerger.merge(List.of(
                src("stickerbook:test", "{\"entries\":[{\"id\":\"minecraft:pig\"},{\"id\":\"minecraft:cow\"}]}"),
                src("stickerbook:test", "{\"remove\":[\"minecraft:pig\"]}"))).get(SET);
        assertEquals(List.of("minecraft:cow"), ids(removed));

        StickerSet replaced = StickerSetMerger.merge(List.of(
                src("stickerbook:test", "{\"name\":\"Old\",\"entries\":[{\"id\":\"minecraft:pig\"}]}"),
                src("stickerbook:test", "{\"replace\":true,\"entries\":[{\"id\":\"minecraft:cow\"}]}"))).get(SET);
        assertEquals(List.of("minecraft:cow"), ids(replaced));
        assertEquals("stickerbook:test", replaced.name());
    }

    @Test
    void tierExpansionRespectsShinyOptOut() {
        StickerSet set = StickerSetMerger.merge(List.of(src("stickerbook:test", """
                {"entries":[
                  {"id":"minecraft:cat","baby":true,"variants":[{"id":"tabby"},{"id":"black"}]},
                  {"id":"minecraft:wither","shiny":false}
                ]}"""))).get(SET);
        assertEquals(7, set.stickers(StickerTiers.ALL).size());
        assertEquals(2, set.stickers(StickerTiers.BASE).size());
        StickerKey babyShiny = new StickerKey(SET, Identifier.parse("minecraft:cat"), "tabby", true, true);
        assertTrue(set.stickers(StickerTiers.ALL).contains(babyShiny));
        assertFalse(set.stickers(StickerTiers.ALL).contains(
                new StickerKey(SET, Identifier.parse("minecraft:wither"), "default", false, true)));
    }

    @Test
    void duplicateVariantIdsAreRejected() {
        var result = StickerSetFile.CODEC.parse(JsonOps.INSTANCE, JsonParser.parseString(
                "{\"entries\":[{\"id\":\"minecraft:cat\",\"variants\":[{\"id\":\"a\"},{\"id\":\"a\"}]}]}"));
        assertTrue(result.error().isPresent());
    }
}
