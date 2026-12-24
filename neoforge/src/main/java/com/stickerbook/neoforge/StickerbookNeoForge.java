package com.stickerbook.neoforge;

import com.stickerbook.Stickerbook;
import com.stickerbook.bonus.BonusEffectManager;
import com.stickerbook.bonus.BonusSetLoader;
import com.stickerbook.command.StickerbookCommands;
import com.stickerbook.loot.ChestStickerLoot;
import com.stickerbook.loot.MobStickerDrops;
import com.stickerbook.network.ModNetwork;
import com.stickerbook.sticker.StickerSetLoader;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.AddServerReloadListenersEvent;
import net.neoforged.neoforge.event.LootTableLoadEvent;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.server.ServerStartedEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;

/** NeoForge main entrypoint: registers common content and binds NeoForge events & networking. */
@Mod(Stickerbook.MOD_ID)
public final class StickerbookNeoForge {
    public StickerbookNeoForge(IEventBus modBus) {
        Stickerbook.init();
        NeoForgePlatformServices.attachRegisters(modBus);
        modBus.addListener(this::onRegisterPayloads);

        IEventBus gameBus = NeoForge.EVENT_BUS;
        gameBus.addListener(this::onServerStarted);
        gameBus.addListener(this::onServerStopped);
        gameBus.addListener(this::onAddReloadListeners);
        gameBus.addListener(this::onLivingDeath);
        gameBus.addListener(this::onLootTableLoad);
        gameBus.addListener(this::onPlayerTick);
        gameBus.addListener(this::onPlayerLogin);
        gameBus.addListener(this::onPlayerLogout);
        gameBus.addListener(this::onPlayerRespawn);
        gameBus.addListener(this::onRegisterCommands);
    }

    private void onServerStarted(ServerStartedEvent event) {
        ModNetwork.setActiveServer(event.getServer());
    }

    private void onServerStopped(ServerStoppedEvent event) {
        ModNetwork.setActiveServer(null);
    }

    private void onRegisterCommands(RegisterCommandsEvent event) {
        StickerbookCommands.register(event.getDispatcher());
    }

    private void onRegisterPayloads(RegisterPayloadHandlersEvent event) {
        PayloadRegistrar registrar = event.registrar("1");
        registrar.playToServer(ModNetwork.AlbumActionPayload.TYPE, ModNetwork.AlbumActionPayload.STREAM_CODEC,
                (payload, ctx) -> ctx.enqueueWork(() -> {
                    if (ctx.player() instanceof ServerPlayer sp) ModNetwork.handleAlbumAction(sp, payload);
                }));
        registrar.playToClient(ModNetwork.SyncDataPayload.TYPE, ModNetwork.SyncDataPayload.STREAM_CODEC,
                (payload, ctx) -> ctx.enqueueWork(() -> ModNetwork.handleSyncData(payload)));
        registrar.playToClient(ModNetwork.SyncAlbumPayload.TYPE, ModNetwork.SyncAlbumPayload.STREAM_CODEC,
                (payload, ctx) -> ctx.enqueueWork(() -> ModNetwork.handleSyncAlbum(payload)));
    }

    private void onAddReloadListeners(AddServerReloadListenersEvent event) {
        event.addListener(Identifier.fromNamespaceAndPath(Stickerbook.MOD_ID, StickerSetLoader.DIRECTORY),
                new StickerSetLoader());
        event.addListener(Identifier.fromNamespaceAndPath(Stickerbook.MOD_ID, BonusSetLoader.DIRECTORY),
                new BonusSetLoader());
    }

    private void onLivingDeath(LivingDeathEvent event) {
        MobStickerDrops.onEntityDeath(event.getEntity(), event.getSource());
    }

    private void onLootTableLoad(LootTableLoadEvent event) {
        ChestStickerLoot.buildPoolIfTarget(event.getName())
                .ifPresent(pool -> event.getTable().addPool(pool.build()));
    }

    private void onPlayerTick(PlayerTickEvent.Post event) {
        if (event.getEntity() instanceof ServerPlayer sp) {
            BonusEffectManager.onPlayerTick(sp);
        }
    }

    private void onPlayerLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer sp) {
            ModNetwork.syncAllToPlayer(sp);
        }
    }

    private void onPlayerLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        BonusEffectManager.clearFlightTracking(event.getEntity().getUUID());
    }

    private void onPlayerRespawn(PlayerEvent.PlayerRespawnEvent event) {
        BonusEffectManager.clearFlightTracking(event.getEntity().getUUID());
    }
}
