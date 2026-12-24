package com.stickerbook.album;

import com.stickerbook.Stickerbook;
import com.stickerbook.registry.ModComponents;
import com.stickerbook.registry.ModItems;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.function.Predicate;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.SlotAccess;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/**
 * Locates all Stickerbooks currently carried by a player across main inventory, offhand,
 * and (when installed) Curios, Trinkets (including Trinkets Updated / forks), or Accessories slots
 * via zero-dependency reflection hooks.
 */
public final class StickerbookFinder {
    private static final String[] STACK_ACCESSORS = {"stack", "getStack", "getB", "getRight", "second", "getValue"};

    private static volatile boolean hooksInitialized = false;
    private static Method curiosInventory;
    private static Method trinketsUpdatedAttachment;
    private static Method trinketsUpdatedEquipped;
    private static Method trinketsLegacyComponent;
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
        collectEquipped(unwrapOptional(invokeQuiet(curiosInventory, null, player)), "findCurios", bookItem, books);
        collectTrinketsUpdated(invokeQuiet(trinketsUpdatedAttachment, null, player), bookItem, books);
        collectEquipped(unwrapOptional(invokeQuiet(trinketsLegacyComponent, null, player)), "getEquipped", bookItem, books);
        collectEquipped(invokeQuiet(accessoriesCapability, null, player), "getEquipped", bookItem, books);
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
            trinketsUpdatedAttachment = lookupMethod("eu.pb4.trinkets.api.TrinketsApi", "getAttachment", LivingEntity.class);
            if (trinketsUpdatedAttachment != null) {
                trinketsUpdatedEquipped = lookupMethod(trinketsUpdatedAttachment.getReturnType(), "equipped", Item.class, boolean.class);
            }
            trinketsLegacyComponent = lookupMethod("dev.emi.trinkets.api.TrinketsApi", "getTrinketComponent", LivingEntity.class);
            accessoriesCapability = lookupMethod("io.wispforest.accessories.api.AccessoriesCapability", "get", LivingEntity.class);
            if (curiosInventory != null) Stickerbook.LOGGER.info("Stickerbook detected Curios API");
            if (trinketsUpdatedEquipped != null) Stickerbook.LOGGER.info("Stickerbook detected Trinkets Updated API");
            if (trinketsLegacyComponent != null) Stickerbook.LOGGER.info("Stickerbook detected legacy Trinkets API");
            if (accessoriesCapability != null) Stickerbook.LOGGER.info("Stickerbook detected Accessories API");
            hooksInitialized = true;
        }
    }

    /** Queries Trinkets Updated 4.x ({@code eu.pb4.trinkets.api.TrinketAttachment#equipped(Item, boolean)}). */
    private static void collectTrinketsUpdated(Object attachment, Item bookItem, List<ItemStack> out) {
        if (attachment == null || trinketsUpdatedEquipped == null) return;
        Object list = invokeQuiet(trinketsUpdatedEquipped, attachment, bookItem, true);
        if (!(list instanceof Iterable<?> entries)) return;
        for (Object entry : entries) {
            ItemStack stack = extractStack(entry);
            if (stack != null && stack.is(bookItem)) {
                out.add(stack);
            }
        }
    }

    /**
     * Queries an accessory handler via {@code methodName(Item)}, falling back to {@code methodName(Predicate)}
     * and {@code getAllEquipped()}, then extracts matching {@link ItemStack}s regardless of wrapper type
     * ({@code Tuple}, {@code Pair}, {@code SlotResult}, {@code TrinketSlotAccess}, etc.).
     */
    private static void collectEquipped(Object handler, String methodName, Item bookItem, List<ItemStack> out) {
        if (handler == null) return;
        Class<?> cls = handler.getClass();
        Object list = null;

        Method byItem = lookupMethod(cls, methodName, Item.class);
        if (byItem != null) {
            list = invokeQuiet(byItem, handler, bookItem);
        }
        if (list == null) {
            Method byPredicate = lookupMethod(cls, methodName, Predicate.class);
            if (byPredicate != null) {
                Predicate<ItemStack> match = s -> s.is(bookItem);
                list = invokeQuiet(byPredicate, handler, match);
            }
        }
        if (list == null) {
            Method all = lookupMethod(cls, "getAllEquipped");
            if (all != null) {
                list = invokeQuiet(all, handler);
            }
        }
        if (!(list instanceof Iterable<?> entries)) return;

        for (Object entry : entries) {
            ItemStack stack = extractStack(entry);
            if (stack != null && stack.is(bookItem)) {
                out.add(stack);
            }
        }
    }

    private static ItemStack extractStack(Object entry) {
        if (entry == null) return null;
        if (entry instanceof ItemStack s) return s;
        if (entry instanceof SlotAccess access) return access.get();
        Class<?> cls = entry.getClass();
        for (String name : STACK_ACCESSORS) {
            Method m = lookupMethod(cls, name);
            if (m != null && invokeQuiet(m, entry) instanceof ItemStack s) {
                return s;
            }
        }
        return null;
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
