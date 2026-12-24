package com.stickerbook.loot;

import com.stickerbook.sticker.StickerEntry;
import com.stickerbook.sticker.StickerVariant;
import java.util.Locale;
import java.util.Optional;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.animal.equine.Horse;
import net.minecraft.world.entity.animal.panda.Panda;
import net.minecraft.world.level.storage.TagValueOutput;

/**
 * Resolves which {@link StickerVariant} of a {@link StickerEntry} matches a live killed entity.
 * Uses built-in resolvers for compound-state mobs (Horse coat, Panda gene) and falls back to
 * subset NBT matching against each variant's merged SNBT.
 */
public final class VariantResolver {
    private VariantResolver() {}

    public static Optional<String> resolve(LivingEntity entity, StickerEntry entry) {
        if (entry.variants().isEmpty()) return Optional.of(StickerVariant.DEFAULT.id());

        Optional<String> builtIn = resolveBuiltIn(entity).filter(id -> entry.variant(id).isPresent());
        if (builtIn.isPresent()) return builtIn;

        TagValueOutput out = TagValueOutput.createWithContext(ProblemReporter.DISCARDING, entity.registryAccess());
        entity.saveWithoutId(out);
        CompoundTag saved = out.buildResult();

        for (StickerVariant variant : entry.variants()) {
            CompoundTag expected = entry.buildNbt(variant);
            if (expected != null && !expected.isEmpty() && NbtUtils.compareNbt(expected, saved, true)) {
                return Optional.of(variant.id());
            }
        }
        return Optional.empty();
    }

    private static Optional<String> resolveBuiltIn(LivingEntity entity) {
        if (entity instanceof Horse horse) return Optional.of(horse.getVariant().getSerializedName());
        if (entity instanceof Panda panda) return Optional.of(panda.getVariant().getSerializedName().toLowerCase(Locale.ROOT));
        return Optional.empty();
    }
}
