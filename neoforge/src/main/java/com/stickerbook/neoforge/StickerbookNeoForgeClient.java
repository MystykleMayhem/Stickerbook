package com.stickerbook.neoforge;

import com.stickerbook.Stickerbook;
import com.stickerbook.album.ClientAlbumCache;
import com.stickerbook.client.StickerbookClient;
import com.stickerbook.client.StickerbookScreen;
import com.stickerbook.registry.ModMenus;
import net.minecraft.client.Minecraft;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.client.event.RegisterMenuScreensEvent;
import net.neoforged.neoforge.common.NeoForge;

/** NeoForge client entrypoint: registers screen, keybind, client tick, and disconnect cleanup. */
@Mod(value = Stickerbook.MOD_ID, dist = Dist.CLIENT)
public final class StickerbookNeoForgeClient {
    public StickerbookNeoForgeClient(IEventBus modBus) {
        modBus.addListener(this::onRegisterScreens);
        modBus.addListener(this::onRegisterKeys);
        NeoForge.EVENT_BUS.addListener(this::onClientTick);
        NeoForge.EVENT_BUS.addListener(this::onLoggingOut);
    }

    private void onRegisterScreens(RegisterMenuScreensEvent event) {
        event.register(ModMenus.STICKERBOOK.get(), StickerbookScreen::new);
    }

    private void onRegisterKeys(RegisterKeyMappingsEvent event) {
        event.register(StickerbookClient.OPEN_BOOK_KEY);
    }

    private void onClientTick(ClientTickEvent.Post event) {
        StickerbookClient.onClientTick(Minecraft.getInstance());
    }

    private void onLoggingOut(ClientPlayerNetworkEvent.LoggingOut event) {
        ClientAlbumCache.clear();
    }
}
