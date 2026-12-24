package com.stickerbook.loot;

import com.stickerbook.config.StickerbookConfig;
import com.stickerbook.registry.ModItems;
import java.util.Optional;
import net.minecraft.core.Holder;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.storage.loot.LootPool;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.entries.LootItem;
import net.minecraft.world.level.storage.loot.entries.NestedLootTable;
import net.minecraft.world.level.storage.loot.predicates.LootItemRandomChanceCondition;
import net.minecraft.world.level.storage.loot.providers.number.ints.ContextIntProvider;
import net.minecraft.world.level.storage.loot.providers.number.ints.ContextIntProviders;

/**
 * Builds the sticker loot pool for configured structure chests:
 * one {@code chestStickerChance} roll per chest; on success, {@code chestMinDrops..chestMaxDrops}
 * independently rolled random stickers.
 */
public final class ChestStickerLoot {
    private ChestStickerLoot() {}

    /** Returns a sticker {@link LootPool.Builder} if {@code tableId} is a configured chest table. */
    public static Optional<LootPool.Builder> buildPoolIfTarget(Identifier tableId) {
        StickerbookConfig cfg = StickerbookConfig.get();
        if (cfg.chestStickerChance <= 0 || !cfg.chestLootTables.contains(tableId.toString())) {
            return Optional.empty();
        }
        Holder<ContextIntProvider> count = cfg.chestMinDrops == cfg.chestMaxDrops
                ? ContextIntProviders.exactly(cfg.chestMinDrops)
                : ContextIntProviders.between(cfg.chestMinDrops, cfg.chestMaxDrops);
        LootTable stickers = LootTable.lootTable().withPool(LootPool.lootPool()
                .setRolls(count)
                .add(LootItem.lootTableItem(ModItems.STICKER.get()).apply(RandomStickerFunction.randomSticker())))
                .build();

        return Optional.of(LootPool.lootPool()
                .setRolls(ContextIntProviders.exactly(1))
                .when(LootItemRandomChanceCondition.randomChance((float) cfg.chestStickerChance))
                .add(NestedLootTable.inlineLootTable(stickers)));
    }
}
