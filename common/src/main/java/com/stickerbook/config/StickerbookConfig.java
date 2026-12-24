package com.stickerbook.config;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.stickerbook.Stickerbook;
import com.stickerbook.sticker.StickerTiers;
import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

/**
 * Server config, stored as {@code config/stickerbook-common.json}. Missing fields fall back to defaults,
 * and the file is rewritten on load so new options appear automatically. See docs/DROP_RATES.md.
 */
public final class StickerbookConfig {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().disableHtmlEscaping().create();
    private static volatile StickerbookConfig instance = new StickerbookConfig();

    // --- mob drops (one roll per kill: own sticker, else random sticker, else nothing) ---
    /** Chance a killed mob drops its own sticker (matching variant / baby). Entries may override via "drop_chance". */
    public double ownStickerChance = 0.02;
    /** Additional chance a killed mob drops a random sticker from any set. */
    public double randomStickerChance = 0.01;
    /** Only player kills drop stickers (regulates mob farms). */
    public boolean requirePlayerKill = true;
    /** Flat bonus added to own-sticker drop chance per level of Looting (0.005 = +0.5% per level). */
    public double lootingBonusPerLevel = 0.005;
    /** Guaranteed random sticker after this many valid player kills with no drop (0 disables pity). */
    public int pityKills = 50;

    // --- chests ---
    /** Chance a generated chest from {@link #chestLootTables} contains stickers. */
    public double chestStickerChance = 0.10;
    public int chestMinDrops = 1;
    public int chestMaxDrops = 1;
    public List<String> chestLootTables = new ArrayList<>(List.of(
            "minecraft:chests/abandoned_mineshaft",
            "minecraft:chests/simple_dungeon",
            "minecraft:chests/desert_pyramid",
            "minecraft:chests/jungle_temple",
            "minecraft:chests/woodland_mansion",
            "minecraft:chests/nether_bridge",
            "minecraft:chests/bastion_treasure",
            "minecraft:chests/bastion_other",
            "minecraft:chests/bastion_bridge",
            "minecraft:chests/bastion_hoglin_stable",
            "minecraft:chests/stronghold_corridor",
            "minecraft:chests/stronghold_crossing",
            "minecraft:chests/stronghold_library",
            "minecraft:chests/end_city_treasure",
            "minecraft:chests/shipwreck_map",
            "minecraft:chests/shipwreck_supply",
            "minecraft:chests/shipwreck_treasure",
            "minecraft:chests/ancient_city",
            "minecraft:chests/ancient_city_ice_box",
            "minecraft:chests/trial_chambers/corridor",
            "minecraft:chests/trial_chambers/entrance",
            "minecraft:chests/trial_chambers/intersection",
            "minecraft:chests/trial_chambers/intersection_barrel",
            "minecraft:chests/trial_chambers/supply"));

    // --- rarity ---
    /** Chance that any dropped sticker is shiny (if its set/entry allows shinies). */
    public double shinyChance = 0.05;

    // --- which stickers exist ---
    public boolean includeVariants = true;
    public boolean includeBabies = true;
    public boolean includeShiny = true;

    // --- economy ---
    public int duplicatesPerVoucher = 100;

    public static StickerbookConfig get() {
        return instance;
    }

    public StickerTiers tiers() {
        return new StickerTiers(includeVariants, includeBabies, includeShiny);
    }

    /** Loads (or creates) the config file. Never throws; falls back to defaults on error. */
    public static StickerbookConfig load(Path file) {
        StickerbookConfig cfg = new StickerbookConfig();
        try {
            if (Files.exists(file)) {
                try (Reader r = Files.newBufferedReader(file)) {
                    StickerbookConfig parsed = GSON.fromJson(r, StickerbookConfig.class);
                    if (parsed != null) cfg = parsed;
                }
            }
            cfg.sanitize();
            Files.createDirectories(file.getParent());
            try (Writer w = Files.newBufferedWriter(file)) {
                GSON.toJson(cfg, w);
            }
        } catch (Exception e) {
            Stickerbook.LOGGER.error("Failed to load {}, using defaults", file, e);
            cfg = new StickerbookConfig();
        }
        instance = cfg;
        return cfg;
    }

    void sanitize() {
        ownStickerChance = clamp01(ownStickerChance);
        randomStickerChance = clamp01(randomStickerChance);
        lootingBonusPerLevel = clamp01(lootingBonusPerLevel);
        pityKills = Math.max(0, pityKills);
        chestStickerChance = clamp01(chestStickerChance);
        shinyChance = clamp01(shinyChance);
        chestMinDrops = Math.max(1, chestMinDrops);
        chestMaxDrops = Math.max(chestMinDrops, chestMaxDrops);
        duplicatesPerVoucher = Math.max(1, duplicatesPerVoucher);
        if (chestLootTables == null) chestLootTables = new ArrayList<>();
    }

    private static double clamp01(double v) {
        return Double.isNaN(v) ? 0 : Math.max(0, Math.min(1, v));
    }
}
