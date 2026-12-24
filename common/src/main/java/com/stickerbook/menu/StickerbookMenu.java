package com.stickerbook.menu;

import com.stickerbook.album.AlbumData;
import com.stickerbook.album.StickerbookFinder;
import com.stickerbook.config.StickerbookConfig;
import com.stickerbook.item.StickerbookItem;
import com.stickerbook.platform.PlatformServices;
import com.stickerbook.registry.ModComponents;
import com.stickerbook.registry.ModItems;
import com.stickerbook.registry.ModMenus;
import com.stickerbook.sticker.StickerKey;
import com.stickerbook.sticker.StickerRegistry;
import java.util.List;
import java.util.function.Supplier;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/**
 * Container menu for the Stickerbook screen.
 * Supports books opened from either hand OR directly from a Curios/Trinkets/Accessories/inventory slot via keybind.
 */
public class StickerbookMenu extends AbstractContainerMenu {
    public static final int GUI_WIDTH = 360;
    public static final int GUI_HEIGHT = 292;
    public static final int INV_X = (GUI_WIDTH - 9 * 18) / 2 + 1;
    public static final int INV_Y = 206;
    public static final int HOTBAR_Y = 264;

    public static final int SOURCE_MAIN_HAND = 0;
    public static final int SOURCE_OFF_HAND = 1;
    public static final int SOURCE_CARRIED = 2;

    public static final List<Supplier<Item>> VOUCHERS = List.of(
            ModItems.DIAMOND_VOUCHER,
            ModItems.EMERALD_VOUCHER,
            ModItems.CORAL_VOUCHER,
            ModItems.DRAGONS_BREATH_VOUCHER,
            ModItems.NETHERITE_VOUCHER,
            ModItems.NETHER_STAR_VOUCHER);

    private final Player player;
    private final int sourceMode;
    private final int lockedHotbarSlot;

    /** Opens the Stickerbook screen for the given player via the active loader's extended menu API. */
    public static void openFor(ServerPlayer player, int sourceMode) {
        PlatformServices.INSTANCE.openStickerbookMenu(player, sourceMode);
    }

    public StickerbookMenu(int containerId, Inventory playerInv, Integer sourceMode) {
        this(containerId, playerInv, sourceMode.intValue());
    }

    public StickerbookMenu(int containerId, Inventory playerInv, int sourceMode) {
        super(ModMenus.STICKERBOOK.get(), containerId);
        this.player = playerInv.player;
        this.sourceMode = sourceMode;
        this.lockedHotbarSlot = sourceMode == SOURCE_MAIN_HAND ? playerInv.getSelectedSlot() : -1;

        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                addSlot(new Slot(playerInv, col + row * 9 + 9, INV_X + col * 18, INV_Y + row * 18));
            }
        }
        for (int col = 0; col < 9; col++) {
            final int slotIndex = col;
            addSlot(new Slot(playerInv, col, INV_X + col * 18, HOTBAR_Y) {
                @Override
                public boolean mayPickup(Player p) {
                    return slotIndex != lockedHotbarSlot;
                }
            });
        }
    }

    public ItemStack getBookStack() {
        if (sourceMode == SOURCE_MAIN_HAND) return player.getMainHandItem();
        if (sourceMode == SOURCE_OFF_HAND) return player.getOffhandItem();
        List<ItemStack> carried = StickerbookFinder.findCarriedBooks(player);
        return carried.isEmpty() ? ItemStack.EMPTY : carried.get(0);
    }

    public AlbumData getAlbumData() {
        ItemStack book = getBookStack();
        return book.is(ModItems.STICKERBOOK.get()) ? StickerbookItem.getAlbum(book) : AlbumData.EMPTY;
    }

    private void saveAlbumData(AlbumData data) {
        ItemStack book = getBookStack();
        if (book.is(ModItems.STICKERBOOK.get())) {
            StickerbookItem.setAlbum(book, data);
        }
    }

    @Override
    public boolean stillValid(Player player) {
        return getBookStack().is(ModItems.STICKERBOOK.get());
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        if (index < 0 || index >= slots.size()) return ItemStack.EMPTY;
        Slot slot = slots.get(index);
        if (!slot.hasItem()) return ItemStack.EMPTY;

        ItemStack stack = slot.getItem();
        if (!stack.is(ModItems.STICKER.get())) return ItemStack.EMPTY;
        StickerKey key = stack.get(ModComponents.STICKER.get());
        if (key == null) return ItemStack.EMPTY;

        AlbumData album = getAlbumData();
        if (!album.has(key)) {
            if (!StickerRegistry.isValid(key, StickerbookConfig.get().tiers())) return ItemStack.EMPTY;
            AlbumData next = album.withCollected(key);
            stack.shrink(1);
            if (!stack.isEmpty()) {
                next = next.withDuplicatesAdded(stack.getCount());
                stack.setCount(0);
            }
            saveAlbumData(next);
            slot.setChanged();
            return ItemStack.EMPTY;
        }

        AlbumData next = album.withDuplicatesAdded(stack.getCount());
        stack.setCount(0);
        saveAlbumData(next);
        slot.setChanged();
        return ItemStack.EMPTY;
    }

    public int depositAllDuplicates(Player player) {
        AlbumData album = getAlbumData();
        int added = 0;
        Inventory inv = player.getInventory();
        for (int i = 0; i < inv.getContainerSize(); i++) {
            ItemStack stack = inv.getItem(i);
            if (!stack.is(ModItems.STICKER.get())) continue;
            StickerKey key = stack.get(ModComponents.STICKER.get());
            if (key != null && album.has(key)) {
                added += stack.getCount();
                inv.setItem(i, ItemStack.EMPTY);
            }
        }
        if (added > 0) {
            saveAlbumData(album.withDuplicatesAdded(added));
        }
        return added;
    }

    public boolean mintVoucher(Player player, int voucherIndex) {
        if (voucherIndex < 0 || voucherIndex >= VOUCHERS.size()) return false;
        int cost = StickerbookConfig.get().duplicatesPerVoucher;
        AlbumData album = getAlbumData();
        if (album.duplicateCount() < cost) return false;

        saveAlbumData(album.withDuplicatesSpent(cost));
        ItemStack voucher = new ItemStack(VOUCHERS.get(voucherIndex).get());
        if (!player.getInventory().add(voucher) && player.level() instanceof ServerLevel level) {
            player.spawnAtLocation(level, voucher);
        }
        return true;
    }

    public void setPage(Identifier setId, int page) {
        saveAlbumData(getAlbumData().withPage(setId, page));
    }
}
