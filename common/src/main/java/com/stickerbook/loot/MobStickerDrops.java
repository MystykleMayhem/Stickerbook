package com.stickerbook.loot;

import com.stickerbook.bonus.BonusEffectManager;
import com.stickerbook.config.StickerbookConfig;
import com.stickerbook.item.StickerItem;
import com.stickerbook.sticker.StickerKey;
import com.stickerbook.sticker.StickerRegistry;
import com.stickerbook.sticker.StickerRegistry.SetEntry;
import java.util.List;
import java.util.Optional;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.gamerules.GameRules;

/** Drops stickers when living mobs die. Invoked by Fabric/NeoForge death-event listeners. */
public final class MobStickerDrops {
    private MobStickerDrops() {}

    public static void onEntityDeath(LivingEntity entity, DamageSource source) {
        if (!(entity.level() instanceof ServerLevel level) || entity instanceof Player) return;
        if (!level.getGameRules().get(GameRules.MOB_DROPS)) return;

        StickerbookConfig cfg = StickerbookConfig.get();
        if (cfg.requirePlayerKill && !(source.getEntity() instanceof Player)) return;

        StickerRoller.Rates rates = rates(cfg);
        double bonus = source.getEntity() instanceof Player killer ? BonusEffectManager.dropBonus(killer) : 0;
        List<SetEntry> own = StickerRegistry.forEntity(BuiltInRegistries.ENTITY_TYPE.getKey(entity.getType()));
        SetEntry ownEntry = own.isEmpty() ? null : own.get(entity.getRandom().nextInt(own.size()));
        double ownChance = ownEntry == null ? 0 : StickerRoller.ownChance(ownEntry, rates);
        double randomChance = rates.randomChance() + bonus;

        Optional<StickerKey> key = switch (StickerRoller.rollKill(entity.getRandom(), ownChance, randomChance)) {
            case OWN -> Optional.of(StickerRoller.ownSticker(ownEntry,
                    VariantResolver.resolve(entity, ownEntry.entry()), entity.isBaby(), entity.getRandom(), rates.tiers()));
            case RANDOM -> StickerRoller.randomSticker(StickerRegistry.sets().values(), entity.getRandom(), rates.tiers());
            case NONE -> Optional.empty();
        };
        key.map(k -> StickerRoller.maybeShiny(k, entity.getRandom(), rates))
                .ifPresent(k -> entity.spawnAtLocation(level, StickerItem.create(k)));
    }

    public static StickerRoller.Rates rates(StickerbookConfig cfg) {
        return new StickerRoller.Rates(cfg.ownStickerChance, cfg.randomStickerChance, cfg.shinyChance, cfg.tiers());
    }
}
