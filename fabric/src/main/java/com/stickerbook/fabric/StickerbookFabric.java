package com.stickerbook.fabric;

import com.stickerbook.Stickerbook;
import com.stickerbook.bonus.BonusEffectManager;
import com.stickerbook.bonus.BonusSetLoader;
import com.stickerbook.command.StickerbookCommands;
import com.stickerbook.loot.ChestStickerLoot;
import com.stickerbook.loot.MobStickerDrops;
import com.stickerbook.network.ModNetwork;
import com.stickerbook.sticker.StickerSetLoader;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.loot.v3.LootTableEvents;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.fabricmc.fabric.api.resource.v1.ResourceLoader;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.packs.PackType;

/** Fabric main entrypoint: registers common content and binds Fabric API events & networking. */
public final class StickerbookFabric implements ModInitializer {
    @Override
    public void onInitialize() {
        Stickerbook.init();

        ResourceLoader serverData = ResourceLoader.get(PackType.SERVER_DATA);
        serverData.registerReloadListener(
                Identifier.fromNamespaceAndPath(Stickerbook.MOD_ID, StickerSetLoader.DIRECTORY),
                new StickerSetLoader());
        serverData.registerReloadListener(
                Identifier.fromNamespaceAndPath(Stickerbook.MOD_ID, BonusSetLoader.DIRECTORY),
                new BonusSetLoader());

        // Networking payload types (registered exactly once) & C2S handler
        PayloadTypeRegistry.serverboundPlay().register(ModNetwork.AlbumActionPayload.TYPE, ModNetwork.AlbumActionPayload.STREAM_CODEC);
        PayloadTypeRegistry.clientboundPlay().register(ModNetwork.SyncDataPayload.TYPE, ModNetwork.SyncDataPayload.STREAM_CODEC);
        PayloadTypeRegistry.clientboundPlay().register(ModNetwork.SyncAlbumPayload.TYPE, ModNetwork.SyncAlbumPayload.STREAM_CODEC);
        ServerPlayNetworking.registerGlobalReceiver(ModNetwork.AlbumActionPayload.TYPE, (payload, ctx) ->
                ctx.server().execute(() -> ModNetwork.handleAlbumAction(ctx.player(), payload)));

        // Lifecycle & gameplay events
        ServerLifecycleEvents.SERVER_STARTED.register(ModNetwork::setActiveServer);
        ServerLifecycleEvents.SERVER_STOPPED.register(server -> ModNetwork.setActiveServer(null));
        ServerLivingEntityEvents.AFTER_DEATH.register(MobStickerDrops::onEntityDeath);
        LootTableEvents.MODIFY.register((key, tableBuilder, source, registries) -> {
            if (source.isBuiltin()) {
                ChestStickerLoot.buildPoolIfTarget(key.identifier()).ifPresent(tableBuilder::withPool);
            }
        });
        ServerTickEvents.END_SERVER_TICK.register(server -> {
            for (ServerPlayer player : server.getPlayerList().getPlayers()) {
                BonusEffectManager.onPlayerTick(player);
            }
        });
        ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> ModNetwork.syncAllToPlayer(handler.player));
        ServerPlayConnectionEvents.DISCONNECT.register((handler, server) ->
                BonusEffectManager.clearFlightTracking(handler.player.getUUID()));
        ServerPlayerEvents.AFTER_RESPAWN.register((oldPlayer, newPlayer, alive) ->
                BonusEffectManager.clearFlightTracking(newPlayer.getUUID()));
        CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, env) ->
                StickerbookCommands.register(dispatcher));
    }
}
