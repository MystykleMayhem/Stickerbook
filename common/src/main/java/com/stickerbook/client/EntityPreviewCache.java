package com.stickerbook.client;

import com.stickerbook.sticker.StickerEntry;
import com.stickerbook.sticker.StickerVariant;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.storage.TagValueInput;

/**
 * Caches client-side {@link LivingEntity} instances for 3D rendering inside the Stickerbook UI
 * so entity creation and NBT loading happen once per species/variant/baby combination.
 */
final class EntityPreviewCache {
    private static int nextPreviewId = -1;
    private final Map<String, LivingEntity> cache = new HashMap<>();

    /** Renders a scaled 3D preview of the given mob inside the rectangle [x1..x2, y1..y2]. */
    void render(GuiGraphicsExtractor g, Minecraft mc, StickerEntry entry, StickerVariant variant, boolean baby,
                int x1, int y1, int x2, int y2, float minScale, float maxScale, float targetSize,
                float lookX, float lookY) {
        LivingEntity entity = getOrCreate(mc, entry, variant, baby);
        if (entity == null) return;
        float dim = Math.max(entity.getBbHeight(), entity.getBbWidth());
        float scale = Math.max(minScale, Math.min(maxScale, targetSize / Math.max(0.1f, dim)));
        try {
            InventoryScreen.extractEntityInInventoryFollowsMouse(
                    g, x1, y1, x2, y2, (int) scale, 0.0625f, lookX, lookY, entity);
        } catch (Throwable ignored) {
            // Never crash the GUI if a vanilla or modded entity renderer expects world state.
        }
    }

    private LivingEntity getOrCreate(Minecraft mc, StickerEntry entry, StickerVariant variant, boolean baby) {
        if (mc == null || mc.level == null) return null;
        String key = entry.id() + "/" + variant.id() + "/" + baby;
        return cache.computeIfAbsent(key, k -> createEntity(mc, entry, variant, baby));
    }

    private static LivingEntity createEntity(Minecraft mc, StickerEntry entry, StickerVariant variant, boolean baby) {
        EntityType<?> type = BuiltInRegistries.ENTITY_TYPE.getOptional(entry.entityId()).orElse(null);
        if (type == null) return null;
        Entity raw = type.create(mc.level, EntitySpawnReason.LOAD);
        if (!(raw instanceof LivingEntity living)) return null;
        // Minecraft 26.3 throws if Entity.getId() is read before an ID is assigned (e.g. during item-in-hand rendering).
        living.setId(nextPreviewId--);

        CompoundTag tag = entry.buildNbt(variant);
        if (tag != null && !tag.isEmpty()) {
            living.load(TagValueInput.create(ProblemReporter.DISCARDING, mc.level.registryAccess(), tag));
        }
        if (baby && living instanceof AgeableMob ageable) {
            ageable.setAge(-24000);
        }
        return living;
    }
}
