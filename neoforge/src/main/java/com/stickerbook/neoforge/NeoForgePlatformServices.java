package com.stickerbook.neoforge;

import com.stickerbook.Stickerbook;
import com.stickerbook.menu.StickerbookMenu;
import com.stickerbook.platform.PlatformServices;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.loading.FMLPaths;
import net.neoforged.neoforge.client.network.ClientPacketDistributor;
import net.neoforged.neoforge.common.extensions.IMenuTypeExtension;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.registries.DeferredRegister;

/** NeoForge implementation of {@link PlatformServices} with zero third-party runtime dependencies. */
public final class NeoForgePlatformServices implements PlatformServices {
    private static final Map<ResourceKey<? extends Registry<?>>, DeferredRegister<?>> REGISTERS = new LinkedHashMap<>();

    @Override
    public Path configDir() {
        return FMLPaths.CONFIGDIR.get();
    }

    @Override
    @SuppressWarnings("unchecked")
    public <R, T extends R> Supplier<T> register(ResourceKey<? extends Registry<R>> registryKey, String name, Supplier<T> factory) {
        DeferredRegister<R> dr = (DeferredRegister<R>) REGISTERS.computeIfAbsent(
                registryKey, key -> DeferredRegister.create((ResourceKey<? extends Registry<Object>>) key, Stickerbook.MOD_ID));
        return dr.register(name, factory);
    }

    @Override
    public Supplier<CreativeModeTab> registerCreativeTab(String name, Component title,
                                                         Supplier<ItemStack> icon, Supplier<List<ItemStack>> items) {
        return register(Registries.CREATIVE_MODE_TAB, name, () -> CreativeModeTab.builder()
                .title(title)
                .icon(icon)
                .displayItems((params, output) -> items.get().forEach(output::accept))
                .build());
    }

    @Override
    public Supplier<MenuType<StickerbookMenu>> registerStickerbookMenu(String name) {
        return register(Registries.MENU, name, () ->
                IMenuTypeExtension.create((id, inv, buf) -> new StickerbookMenu(id, inv, buf.readVarInt())));
    }

    @Override
    public void openStickerbookMenu(ServerPlayer player, int sourceMode) {
        player.openMenu(
                new SimpleMenuProvider(
                        (id, inv, p) -> new StickerbookMenu(id, inv, sourceMode),
                        Component.translatable("item.stickerbook.stickerbook")),
                buf -> buf.writeVarInt(sourceMode));
    }

    @Override
    public void sendToPlayer(ServerPlayer player, CustomPacketPayload payload) {
        PacketDistributor.sendToPlayer(player, payload);
    }

    @Override
    public void sendToServer(CustomPacketPayload payload) {
        ClientPacketDistributor.sendToServer(payload);
    }

    /** Attaches all collected DeferredRegisters to the NeoForge mod event bus. */
    static void attachRegisters(IEventBus modBus) {
        REGISTERS.values().forEach(dr -> dr.register(modBus));
    }
}
