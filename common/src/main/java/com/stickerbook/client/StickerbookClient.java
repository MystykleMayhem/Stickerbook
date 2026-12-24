package com.stickerbook.client;

import com.mojang.blaze3d.platform.InputConstants;
import com.stickerbook.network.ModNetwork;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;

/** Common client keybind definition and tick handler (registered by Fabric & NeoForge client entrypoints). */
public final class StickerbookClient {
    public static final KeyMapping OPEN_BOOK_KEY = new KeyMapping(
            "key.stickerbook.open",
            InputConstants.KEY_RBRACKET,
            KeyMapping.Category.INVENTORY);

    private StickerbookClient() {}

    /** Handles client end-of-tick keybind checks. */
    public static void onClientTick(Minecraft minecraft) {
        while (OPEN_BOOK_KEY.consumeClick()) {
            if (minecraft.player != null) {
                ModNetwork.sendOpenCarriedBook();
            }
        }
    }
}
