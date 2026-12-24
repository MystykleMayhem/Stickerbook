package com.stickerbook;

import com.stickerbook.config.StickerbookConfig;
import com.stickerbook.registry.ModComponents;
import com.stickerbook.registry.ModItems;
import com.stickerbook.registry.ModLoot;
import com.stickerbook.registry.ModMenus;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import com.stickerbook.platform.PlatformServices;

/** Common mod entrypoint invoked by both Fabric and NeoForge bootstraps. */
public final class Stickerbook {
    public static final String MOD_ID = "stickerbook";
    public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

    private Stickerbook() {}

    /** Loads common config and registers all shared items, components, loot functions, and menus. */
    public static void init() {
        StickerbookConfig.load(PlatformServices.INSTANCE.configDir().resolve(MOD_ID + "-common.json"));

        ModComponents.register();
        ModItems.register();
        ModLoot.register();
        ModMenus.register();
        LOGGER.info("Stickerbook initialized");
    }
}
