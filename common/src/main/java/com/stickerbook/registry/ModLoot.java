package com.stickerbook.registry;

import com.mojang.serialization.MapCodec;
import com.stickerbook.loot.RandomStickerFunction;
import com.stickerbook.platform.PlatformServices;
import java.util.function.Supplier;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.storage.loot.functions.LootItemFunction;

/** Registers custom loot functions shared across loaders. */
public final class ModLoot {
    public static final Supplier<MapCodec<? extends LootItemFunction>> RANDOM_STICKER =
            PlatformServices.INSTANCE.register(Registries.LOOT_FUNCTION_TYPE, "random_sticker",
                    () -> RandomStickerFunction.CODEC);

    private ModLoot() {}

    public static void register() {
        // Triggers static field initialization.
    }
}
