package com.stickerbook.loot;

import com.stickerbook.album.PlayerAlbumStorage;
import com.stickerbook.bonus.BonusEffectManager;
import com.stickerbook.config.StickerbookConfig;
import com.stickerbook.item.StickerItem;
import com.stickerbook.sticker.StickerKey;
import com.stickerbook.sticker.StickerRegistry;
import com.stickerbook.sticker.StickerRegistry.SetEntry;
import java.util.List;
import java.util.Optional;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.gamerules.GameRules;

/**
 * Drops stickers when living mobs die:
 * applies own-sticker chance (+ Looting bonus), random-sticker chance (+ set bonus),
 * and the per-player pity counter ({@link PlayerAlbumStorage}).
 */
public final class MobStickerDrops {
    private MobStickerDrops() {}

    public static void onEntityDeath(LivingEntity entity, DamageSource source) {
        if (!(entity.level() instanceof ServerLevel level) || entity instanceof Player) return;
        if (!level.getGameRules().get(GameRules.MOB_DROPS)) return;

        StickerbookConfig cfg = StickerbookConfig.get();
        Player killer = source.getEntity() instanceof Player p ? p : null;
        if (cfg.requirePlayerKill && killer == null) return;

        StickerRoller.Rates rates = rates(cfg);
        double dropBonus = killer != null ? BonusEffectManager.dropBonus(killer) : 0;
        int looting = killer != null ? lootingLevel(level, killer) : 0;

        List<SetEntry> own = StickerRegistry.forEntity(BuiltInRegistries.ENTITY_TYPE.getKey(entity.getType()));
        SetEntry ownEntry = own.isEmpty() ? null : own.get(entity.getRandom().nextInt(own.size()));
        double ownChance = ownEntry == null ? 0
                : Math.min(1.0, StickerRoller.ownChance(ownEntry, rates) + looting * cfg.lootingBonusPerLevel);
        double randomChance = rates.randomChance() + dropBonus;

        Optional<StickerKey> key = switch (StickerRoller.rollKill(entity.getRandom(), ownChance, randomChance)) {
            case OWN -> Optional.of(StickerRoller.ownSticker(ownEntry,
                    VariantResolver.resolve(entity, ownEntry.entry()), entity.isBaby(), entity.getRandom(), rates.tiers()));
            case RANDOM -> StickerRoller.randomSticker(StickerRegistry.sets().values(), entity.getRandom(), rates.tiers());
            case NONE -> Optional.empty();
        };

        if (key.isPresent()) {
            if (killer instanceof ServerPlayer sp) PlayerAlbumStorage.resetPity(sp);
        } else if (killer instanceof ServerPlayer sp && PlayerAlbumStorage.recordDryKill(sp, cfg.pityKills)) {
            key = StickerRoller.randomSticker(StickerRegistry.sets().values(), entity.getRandom(), rates.tiers());
        }

        key.map(k -> StickerRoller.maybeShiny(k, entity.getRandom(), rates))
                .ifPresent(k -> entity.spawnAtLocation(level, StickerItem.create(k)));
    }

    private static int lootingLevel(ServerLevel level, Player killer) {
        return level.registryAccess().lookup(Registries.ENCHANTMENT)
                .flatMap(reg -> reg.get(Enchantments.LOOTING))
                .map(holder -> EnchantmentHelper.getEnchantmentLevel(holder, killer))
                .orElse(0);
    }

    public static StickerRoller.Rates rates(StickerbookConfig cfg) {
        return new StickerRoller.Rates(cfg.ownStickerChance, cfg.randomStickerChance, cfg.shinyChance, cfg.tiers());
    }
}
