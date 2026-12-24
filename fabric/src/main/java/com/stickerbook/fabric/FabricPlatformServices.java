package com.stickerbook.fabric;

import com.stickerbook.Stickerbook;
import com.stickerbook.menu.StickerbookMenu;
import com.stickerbook.platform.PlatformServices;
import java.nio.file.Path;
import java.util.List;
import java.util.function.Supplier;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.creativetab.v1.FabricCreativeModeTab;
import net.fabricmc.fabric.api.menu.v1.ExtendedMenuProvider;
import net.fabricmc.fabric.api.menu.v1.ExtendedMenuType;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;

/** Fabric implementation of {@link PlatformServices} using only Fabric Loader + Fabric API. */
public final class FabricPlatformServices implements PlatformServices {
    @Override
    public Path configDir() {
        return FabricLoader.getInstance().getConfigDir();
    }

    @Override
    @SuppressWarnings("unchecked")
    public <R, T extends R> Supplier<T> register(ResourceKey<? extends Registry<R>> registryKey, String name, Supplier<T> factory) {
        Registry<R> registry = (Registry<R>) BuiltInRegistries.REGISTRY.getValue(registryKey.identifier());
        if (registry == null) {
            throw new IllegalStateException("Unknown built-in registry: " + registryKey.identifier());
        }
        T value = Registry.register(registry, Identifier.fromNamespaceAndPath(Stickerbook.MOD_ID, name), factory.get());
        return () -> value;
    }

    @Override
    public Supplier<CreativeModeTab> registerCreativeTab(String name, Component title,
                                                         Supplier<ItemStack> icon, Supplier<List<ItemStack>> items) {
        return register(Registries.CREATIVE_MODE_TAB, name, () -> FabricCreativeModeTab.builder()
                .title(title)
                .icon(icon)
                .displayItems((params, output) -> items.get().forEach(output::accept))
                .build());
    }

    @Override
    public Supplier<MenuType<StickerbookMenu>> registerStickerbookMenu(String name) {
        MenuType<StickerbookMenu> type = Registry.register(
                BuiltInRegistries.MENU,
                Identifier.fromNamespaceAndPath(Stickerbook.MOD_ID, name),
                new ExtendedMenuType<>(StickerbookMenu::new, ByteBufCodecs.VAR_INT));
        return () -> type;
    }

    @Override
    public void openStickerbookMenu(ServerPlayer player, int sourceMode) {
        player.openMenu(new ExtendedMenuProvider<Integer>() {
            @Override
            public Integer getScreenOpeningData(ServerPlayer p) {
                return sourceMode;
            }

            @Override
            public Component getDisplayName() {
                return Component.translatable("item.stickerbook.stickerbook");
            }

            @Override
            public AbstractContainerMenu createMenu(int id, Inventory inv, Player p) {
                return new StickerbookMenu(id, inv, sourceMode);
            }
        });
    }

    @Override
    public void sendToPlayer(ServerPlayer player, CustomPacketPayload payload) {
        ServerPlayNetworking.send(player, payload);
    }

    @Override
    public void sendToServer(CustomPacketPayload payload) {
        ClientPlayNetworking.send(payload);
    }
}
