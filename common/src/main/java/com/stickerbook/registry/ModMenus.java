package com.stickerbook.registry;

import com.stickerbook.menu.StickerbookMenu;
import com.stickerbook.platform.PlatformServices;
import java.util.function.Supplier;
import net.minecraft.world.inventory.MenuType;

/** Registers container menu types shared across Fabric and NeoForge. */
public final class ModMenus {
    public static final Supplier<MenuType<StickerbookMenu>> STICKERBOOK =
            PlatformServices.INSTANCE.registerStickerbookMenu("stickerbook");

    private ModMenus() {}

    public static void register() {
        // Triggers static field initialization.
    }
}
