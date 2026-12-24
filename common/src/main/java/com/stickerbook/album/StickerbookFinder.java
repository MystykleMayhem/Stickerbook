package com.stickerbook.album;

import com.stickerbook.registry.ModComponents;
import com.stickerbook.registry.ModItems;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/**
 * Locates all Stickerbooks currently carried by a player across main inventory, offhand,
 * and (when installed) Curios, Trinkets, or Accessories slots via zero-dependency reflection hooks.
 */
public final class StickerbookFinder {
    private static volatile boolean hooksInitialized = false;
    private static Method curiosInventory;
    private static Method trinketsComponent;
    private static Method accessoriesCapability;

    private StickerbookFinder() {}

    /** Returns true if the player has at least one Stickerbook in inventory, offhand, or an accessory slot. */
    public static boolean hasCarriedBook(Player player) {
        return !findCarriedBooks(player).isEmpty();
    }

    /** Returns every Stickerbook stack carried by the player (inventory + optional accessory slots). */
    public static List<ItemStack> findCarriedBooks(Player player) {
        List<ItemStack> books = new ArrayList<>();
        Item bookItem = ModItems.STICKERBOOK.get();

        Inventory inv = player.getInventory();
        for (int i = 0; i < inv.getContainerSize(); i++) {
            ItemStack stack = inv.getItem(i);
            if (stack.is(bookItem)) books.add(stack);
        }

        initHooksOnce();
        collectReflected(unwrapOptional(invokeQuiet(curiosInventory, null, player)), "findCurios", "stack", bookItem, books);
        collectReflected(unwrapOptional(invokeQuiet(trinketsComponent, null, player)), "getEquipped", "getB", bookItem, books);
        collectReflected(invokeQuiet(accessoriesCapability, null, player), "getEquipped", "stack", bookItem, books);
        return books;
    }

    /** Returns the {@link AlbumData} for every Stickerbook carried by the player. */
    public static List<AlbumData> findCarriedAlbums(Player player) {
        List<ItemStack> books = findCarriedBooks(player);
        if (books.isEmpty()) return List.of();
        List<AlbumData> albums = new ArrayList<>(books.size());
        for (ItemStack stack : books) {
            albums.add(stack.getOrDefault(ModComponents.ALBUM_DATA.get(), AlbumData.EMPTY));
        }
        return albums;
    }

    private static void initHooksOnce() {
        if (hooksInitialized) return;
        synchronized (StickerbookFinder.class) {
            if (hooksInitialized) return;
            curiosInventory = lookupMethod("top.theillusivec4.curios.api.CuriosApi", "getCuriosInventory", LivingEntity.class);
            trinketsComponent = lookupMethod("dev.emi.trinkets.api.TrinketsApi", "getTrinketComponent", LivingEntity.class);
            accessoriesCapability = lookupMethod("io.wispforest.accessories.api.AccessoriesCapability", "get", LivingEntity.class);
            hooksInitialized = true;
        }
    }

    /** Shared reflection walker for Curios/Trinkets/Accessories equipped-item lists. */
    private static void collectReflected(Object handler, String listMethod, String stackMethod,
                                         Item bookItem, List<ItemStack> out) {
        if (handler == null) return;
        Object list = invokeQuiet(lookupMethod(handler.getClass(), listMethod, Item.class), handler, bookItem);
        if (!(list instanceof Iterable<?> entries)) return;
        for (Object entry : entries) {
            Object raw = invokeQuiet(lookupMethod(entry.getClass(), stackMethod), entry);
            if (raw instanceof ItemStack stack && stack.is(bookItem)) out.add(stack);
        }
    }

    private static Object unwrapOptional(Object maybeOpt) {
        return maybeOpt instanceof Optional<?> opt ? opt.orElse(null) : null;
    }

    private static Method lookupMethod(String className, String methodName, Class<?>... params) {
        try {
            return Class.forName(className).getMethod(methodName, params);
        } catch (Throwable ignored) {
            return null;
        }
    }

    private static Method lookupMethod(Class<?> type, String methodName, Class<?>... params) {
        try {
            return type.getMethod(methodName, params);
        } catch (Throwable ignored) {
            return null;
        }
    }

    private static Object invokeQuiet(Method method, Object target, Object... args) {
        if (method == null) return null;
        try {
            return method.invoke(target, args);
        } catch (Throwable ignored) {
            return null;
        }
    }
}
