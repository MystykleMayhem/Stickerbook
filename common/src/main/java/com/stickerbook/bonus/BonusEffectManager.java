package com.stickerbook.bonus;

import com.stickerbook.album.AlbumData;
import com.stickerbook.album.PlayerAlbumStorage;
import com.stickerbook.album.StickerbookFinder;
import com.stickerbook.config.StickerbookConfig;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.player.Player;

/**
 * Applies passive perks from the player's own completed {@link BonusSet}s — ONLY while the player
 * carries a Stickerbook in their inventory, offhand, or a Curios/Trinkets/Accessories slot.
 */
public final class BonusEffectManager {
    private static final int CHECK_INTERVAL_TICKS = 20;
    private static final int EFFECT_DURATION_TICKS = 60;

    /** Players who currently have flight granted specifically by Stickerbook. */
    private static final Set<UUID> FLIGHT_GRANTED = ConcurrentHashMap.newKeySet();

    private BonusEffectManager() {}

    /** Called every server tick for each player by the Fabric/NeoForge platform listener. */
    public static void onPlayerTick(ServerPlayer serverPlayer) {
        if ((serverPlayer.tickCount % CHECK_INTERVAL_TICKS) != 0) return;

        // Player must have a Stickerbook on them or equipped in an accessory slot to receive effects.
        if (!StickerbookFinder.hasCarriedBook(serverPlayer)) {
            updateFlight(serverPlayer, false);
            return;
        }

        AlbumData album = PlayerAlbumStorage.getAlbum(serverPlayer);
        List<BonusSet> active = BonusRegistry.completedBy(album, StickerbookConfig.get().tiers());

        boolean wantsFlight = false;
        for (BonusSet set : active) {
            for (BonusPerk perk : set.perks()) {
                if (perk instanceof BonusPerk.CreativeFlight) {
                    wantsFlight = true;
                } else if (perk instanceof BonusPerk.MobEffectPerk effectPerk) {
                    applyEffect(serverPlayer, effectPerk);
                }
            }
        }
        updateFlight(serverPlayer, wantsFlight);
    }

    /** Clears flight tracking on logout or respawn so stale UUIDs never linger. */
    public static void clearFlightTracking(UUID playerId) {
        FLIGHT_GRANTED.remove(playerId);
    }

    private static void applyEffect(ServerPlayer player, BonusPerk.MobEffectPerk perk) {
        BuiltInRegistries.MOB_EFFECT.get(perk.effect()).ifPresent(holder -> {
            Holder<MobEffect> effectHolder = holder;
            player.addEffect(new MobEffectInstance(effectHolder, EFFECT_DURATION_TICKS, perk.amplifier(), true, false, true));
        });
    }

    private static void updateFlight(ServerPlayer player, boolean wantsFlight) {
        UUID id = player.getUUID();
        if (player.isCreative() || player.isSpectator()) {
            FLIGHT_GRANTED.remove(id);
            return;
        }
        if (wantsFlight) {
            if (!player.getAbilities().mayfly) {
                player.getAbilities().mayfly = true;
                player.onUpdateAbilities();
            }
            FLIGHT_GRANTED.add(id);
        } else if (FLIGHT_GRANTED.remove(id)) {
            player.getAbilities().mayfly = false;
            player.getAbilities().flying = false;
            player.onUpdateAbilities();
        }
    }

    /** Total flat sticker drop bonus (e.g. 0.01 = +1%) if carrying a book with drop-bonus sets completed. */
    public static double dropBonus(Player player) {
        if (!(player instanceof ServerPlayer serverPlayer) || !StickerbookFinder.hasCarriedBook(serverPlayer)) {
            return 0;
        }
        AlbumData album = PlayerAlbumStorage.getAlbum(serverPlayer);
        return dropBonus(BonusRegistry.completedBy(album, StickerbookConfig.get().tiers()));
    }

    /** Pure helper for unit testing. */
    public static double dropBonus(List<BonusSet> activeSets) {
        double total = 0;
        for (BonusSet set : activeSets) {
            for (BonusPerk perk : set.perks()) {
                if (perk instanceof BonusPerk.DropBonus db) total += db.amount();
            }
        }
        return total;
    }
}
