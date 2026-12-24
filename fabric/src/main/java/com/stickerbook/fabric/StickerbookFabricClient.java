package com.stickerbook.fabric;

import com.stickerbook.album.ClientAlbumCache;
import com.stickerbook.client.StickerbookClient;
import com.stickerbook.client.StickerbookScreen;
import com.stickerbook.network.ModNetwork;
import com.stickerbook.registry.ModMenus;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.gui.screens.MenuScreens;

/** Fabric client entrypoint: registers screen, keybind, client tick, and S2C sync receivers. */
public final class StickerbookFabricClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        MenuScreens.register(ModMenus.STICKERBOOK.get(), StickerbookScreen::new);
        KeyMappingHelper.registerKeyMapping(StickerbookClient.OPEN_BOOK_KEY);
        ClientTickEvents.END_CLIENT_TICK.register(StickerbookClient::onClientTick);

        ClientPlayNetworking.registerGlobalReceiver(ModNetwork.SyncDataPayload.TYPE, (payload, ctx) ->
                ctx.client().execute(() -> ModNetwork.handleSyncData(payload)));
        ClientPlayNetworking.registerGlobalReceiver(ModNetwork.SyncAlbumPayload.TYPE, (payload, ctx) ->
                ctx.client().execute(() -> ModNetwork.handleSyncAlbum(payload)));
        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> ClientAlbumCache.clear());
    }
}
