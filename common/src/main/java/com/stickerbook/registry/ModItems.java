package com.stickerbook.registry;

import com.stickerbook.Stickerbook;
import com.stickerbook.item.StickerItem;
import com.stickerbook.item.StickerbookItem;
import com.stickerbook.platform.PlatformServices;
import java.util.List;
import java.util.function.Function;
import java.util.function.Supplier;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;

/** Core item and creative tab registry shared by Fabric and NeoForge. */
public final class ModItems {
    public static final Supplier<Item> STICKERBOOK =
            registerItem("stickerbook", props -> new StickerbookItem(props.stacksTo(1)));
    public static final Supplier<Item> STICKER =
            registerItem("sticker", StickerItem::new);

    public static final Supplier<Item> DIAMOND_VOUCHER = voucher("diamond_voucher", Rarity.UNCOMMON);
    public static final Supplier<Item> EMERALD_VOUCHER = voucher("emerald_voucher", Rarity.UNCOMMON);
    public static final Supplier<Item> CORAL_VOUCHER = voucher("coral_voucher", Rarity.UNCOMMON);
    public static final Supplier<Item> DRAGONS_BREATH_VOUCHER = voucher("dragons_breath_voucher", Rarity.RARE);
    public static final Supplier<Item> NETHERITE_VOUCHER = voucher("netherite_voucher", Rarity.EPIC);
    public static final Supplier<Item> NETHER_STAR_VOUCHER = voucher("nether_star_voucher", Rarity.EPIC);

    public static final Supplier<CreativeModeTab> MAIN_TAB = PlatformServices.INSTANCE.registerCreativeTab(
            "main",
            Component.translatable("itemGroup.stickerbook.main"),
            () -> new ItemStack(STICKERBOOK.get()),
            () -> List.of(
                    new ItemStack(STICKERBOOK.get()),
                    new ItemStack(STICKER.get()),
                    new ItemStack(DIAMOND_VOUCHER.get()),
                    new ItemStack(EMERALD_VOUCHER.get()),
                    new ItemStack(CORAL_VOUCHER.get()),
                    new ItemStack(DRAGONS_BREATH_VOUCHER.get()),
                    new ItemStack(NETHERITE_VOUCHER.get()),
                    new ItemStack(NETHER_STAR_VOUCHER.get())));

    private ModItems() {}

    private static Supplier<Item> registerItem(String id, Function<Item.Properties, Item> factory) {
        ResourceKey<Item> key = ResourceKey.create(Registries.ITEM, Identifier.fromNamespaceAndPath(Stickerbook.MOD_ID, id));
        return PlatformServices.INSTANCE.register(Registries.ITEM, id, () -> factory.apply(new Item.Properties().setId(key)));
    }

    private static Supplier<Item> voucher(String id, Rarity rarity) {
        return registerItem(id, props -> new Item(props.rarity(rarity)));
    }

    public static void register() {
        // Triggers static field initialization.
    }
}
