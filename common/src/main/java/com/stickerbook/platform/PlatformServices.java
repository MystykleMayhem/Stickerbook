package com.stickerbook.platform;

import com.stickerbook.menu.StickerbookMenu;
import java.nio.file.Path;
import java.util.List;
import java.util.ServiceLoader;
import java.util.function.Supplier;
import net.minecraft.core.Registry;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;

/**
 * Loader-agnostic service bridge implemented once in {@code fabric/} and once in {@code neoforge/},
 * eliminating any third-party runtime library dependency (such as Architectury API).
 */
public interface PlatformServices {
    PlatformServices INSTANCE = ServiceLoader.load(PlatformServices.class)
            .findFirst()
            .orElseThrow(() -> new IllegalStateException("No PlatformServices implementation found"));

    /** Returns the loader's {@code config/} directory. */
    Path configDir();

    /** Registers an entry into a built-in Minecraft registry (items, data components, loot functions). */
    <R, T extends R> Supplier<T> register(ResourceKey<? extends Registry<R>> registryKey, String name, Supplier<T> factory);

    /** Registers a custom creative mode tab with the given title, icon, and display items. */
    Supplier<CreativeModeTab> registerCreativeTab(String name, Component title,
                                                  Supplier<ItemStack> icon, Supplier<List<ItemStack>> items);

    /** Registers the extended {@link StickerbookMenu} type. */
    Supplier<MenuType<StickerbookMenu>> registerStickerbookMenu(String name);

    /** Opens the {@link StickerbookMenu} on the server and syncs its {@code sourceMode} to the client. */
    void openStickerbookMenu(ServerPlayer player, int sourceMode);

    /** Sends an S2C payload to the given player. */
    void sendToPlayer(ServerPlayer player, CustomPacketPayload payload);

    /** Sends a C2S payload from the local client to the server. */
    void sendToServer(CustomPacketPayload payload);
}
