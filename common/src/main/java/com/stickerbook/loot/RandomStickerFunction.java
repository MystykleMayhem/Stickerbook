package com.stickerbook.loot;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.stickerbook.config.StickerbookConfig;
import com.stickerbook.registry.ModComponents;
import com.stickerbook.sticker.StickerRegistry;
import java.util.Optional;
import net.minecraft.core.Holder;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.functions.LootItemConditionalFunction;
import net.minecraft.world.level.storage.loot.predicates.LootItemCondition;

/**
 * Loot function {@code stickerbook:random_sticker}: turns the stack into a random sticker from the loaded
 * sets (weighted by entry, shiny roll applied). Usable from any data-pack loot table:
 * <pre>{"function": "stickerbook:random_sticker"}</pre>
 */
public final class RandomStickerFunction extends LootItemConditionalFunction {
    public static final MapCodec<RandomStickerFunction> CODEC = RecordCodecBuilder.mapCodec(i ->
            commonFields(i).apply(i, RandomStickerFunction::new));

    public RandomStickerFunction(Optional<Holder<LootItemCondition>> condition) {
        super(condition);
    }

    public static Builder<?> randomSticker() {
        return simpleBuilder(RandomStickerFunction::new);
    }

    @Override
    public MapCodec<RandomStickerFunction> codec() {
        return CODEC;
    }

    @Override
    protected ItemStack run(ItemStack stack, LootContext context) {
        StickerRoller.Rates rates = MobStickerDrops.rates(StickerbookConfig.get());
        return StickerRoller.randomSticker(StickerRegistry.sets().values(), context.getRandom(), rates.tiers())
                .map(k -> StickerRoller.maybeShiny(k, context.getRandom(), rates))
                .map(k -> {
                    stack.set(ModComponents.STICKER.get(), k);
                    return stack;
                })
                .orElse(ItemStack.EMPTY);
    }
}
