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
 * Caches client-side {@link LivingEntity} instances for 3D rendering inside the Stickerbook UI.
 * Assigns unique negative entity IDs (required by Minecraft 26.3's {@code Entity.getId()}) and
 * scales dynamically down to fit giant mobs like the Ender Dragon and Ghast inside the preview frame.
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
        // Account for both width and height (and wide wingspans like Ender Dragon / Ghast)
        float maxDim = Math.max(entity.getBbHeight(), entity.getBbWidth() * 1.15f);
        float scale = Math.clamp(targetSize / Math.max(0.4f, maxDim), minScale, maxScale);
        try {
            InventoryScreen.extractEntityInInventoryFollowsMouse(
                    g, x1, y1, x2, y2, Math.max(1, (int) scale), 0.0625f, lookX, lookY, entity);
        } catch (Throwable ignored) {
            // Never crash the GUI if a vanilla or modded entity renderer expects live world state.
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
