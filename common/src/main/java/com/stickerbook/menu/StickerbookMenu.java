package com.stickerbook.menu;

import com.stickerbook.album.AlbumData;
import com.stickerbook.album.ClientAlbumCache;
import com.stickerbook.album.PlayerAlbumStorage;
import com.stickerbook.album.StickerbookFinder;
import com.stickerbook.config.StickerbookConfig;
import com.stickerbook.platform.PlatformServices;
import com.stickerbook.registry.ModComponents;
import com.stickerbook.registry.ModItems;
import com.stickerbook.registry.ModMenus;
import com.stickerbook.sticker.StickerKey;
import com.stickerbook.sticker.StickerRegistry;
import com.stickerbook.sticker.StickerSet;
import java.util.List;
import java.util.Optional;
import java.util.function.Supplier;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/**
 * Container menu for the Stickerbook screen.
 * <ul>
 *   <li>Shift-clicking an unowned sticker adds 1 to the album and turns to that mob's page (never auto-recycles dupes).</li>
 *   <li>Dragging an already-owned sticker into the Dupes tab's {@code Drop to Deposit} slot recycles it into the dupe pool.</li>
 *   <li>Supports books opened from either hand or a Curios/Trinkets/Accessories/inventory slot via keybind.</li>
 * </ul>
 */
public class StickerbookMenu extends AbstractContainerMenu {
    public static final int GUI_WIDTH = 360;
    public static final int GUI_HEIGHT = 292;
    public static final int INV_X = (GUI_WIDTH - 9 * 18) / 2 + 1;
    public static final int INV_Y = 206;
    public static final int HOTBAR_Y = 264;

    /** Position of the drag-and-drop "Drop to Deposit" slot on the Dupes tab (centered above Deposit All). */
    public static final int DUPE_SLOT_X = 89;
    public static final int DUPE_SLOT_Y = 126;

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
    private final SimpleContainer dupeDepositContainer = new SimpleContainer(1);
    private boolean dupeSlotVisible = false;

    /** Opens the Stickerbook screen for the given player, migrating any legacy item-stored data first. */
    public static void openFor(ServerPlayer player, int sourceMode) {
        StickerbookFinder.findCarriedBooks(player).forEach(book -> PlayerAlbumStorage.migrateLegacyBook(player, book));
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

        // Slot 0: Drag-and-drop duplicate deposit slot (shown only on the Dupes tab)
        addSlot(new Slot(dupeDepositContainer, 0, DUPE_SLOT_X, DUPE_SLOT_Y) {
            @Override
            public boolean isActive() {
                return dupeSlotVisible;
            }

            @Override
            public boolean mayPlace(ItemStack stack) {
                return isDuplicateSticker(stack);
            }

            @Override
            public void set(ItemStack stack) {
                if (!stack.isEmpty() && isDuplicateSticker(stack)) {
                    saveAlbumData(getAlbumData().withDuplicatesAdded(stack.getCount()));
                    super.set(ItemStack.EMPTY);
                } else {
                    super.set(stack);
                }
            }
        });

        // Slots 1..27: Player main inventory (3x9)
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                addSlot(new Slot(playerInv, col + row * 9 + 9, INV_X + col * 18, INV_Y + row * 18));
            }
        }
        // Slots 28..36: Player hotbar (1x9)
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

    /** Toggles whether the drag-and-drop dupe slot is active/visible (true only on the Dupes tab). */
    public void setDupeSlotVisible(boolean visible) {
        this.dupeSlotVisible = visible;
    }

    public ItemStack getBookStack() {
        if (sourceMode == SOURCE_MAIN_HAND) return player.getMainHandItem();
        if (sourceMode == SOURCE_OFF_HAND) return player.getOffhandItem();
        List<ItemStack> carried = StickerbookFinder.findCarriedBooks(player);
        return carried.isEmpty() ? ItemStack.EMPTY : carried.get(0);
    }

    /** Returns the player's own album (server-side persistent storage or client-side synced cache). */
    public AlbumData getAlbumData() {
        if (player instanceof ServerPlayer serverPlayer) {
            return PlayerAlbumStorage.getAlbum(serverPlayer);
        }
        return ClientAlbumCache.getAlbum();
    }

    private void saveAlbumData(AlbumData data) {
        if (player instanceof ServerPlayer serverPlayer) {
            PlayerAlbumStorage.setAlbum(serverPlayer, data);
        } else {
            ClientAlbumCache.setAlbum(data);
        }
    }

    private boolean isDuplicateSticker(ItemStack stack) {
        if (!stack.is(ModItems.STICKER.get())) return false;
        StickerKey key = stack.get(ModComponents.STICKER.get());
        return key != null && getAlbumData().has(key);
    }

    @Override
    public boolean stillValid(Player player) {
        return getBookStack().is(ModItems.STICKERBOOK.get());
    }

    /**
     * Shift-click on an unowned sticker: adds 1 to the album and updates {@code lastPage} to that mob's page.
     * Already-owned stickers are NOT recycled by shift-click (use the Dupes tab's Drop to Deposit slot or Deposit All).
     */
    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        if (index <= 0 || index >= slots.size()) return ItemStack.EMPTY;
        Slot slot = slots.get(index);
        if (!slot.hasItem()) return ItemStack.EMPTY;

        ItemStack stack = slot.getItem();
        if (!stack.is(ModItems.STICKER.get())) return ItemStack.EMPTY;
        StickerKey key = stack.get(ModComponents.STICKER.get());
        if (key == null) return ItemStack.EMPTY;

        AlbumData album = getAlbumData();
        if (album.has(key) || !StickerRegistry.isValid(key, StickerbookConfig.get().tiers())) {
            return ItemStack.EMPTY;
        }

        AlbumData next = album.withCollected(key);
        Optional<StickerSet> set = StickerRegistry.set(key.set());
        if (set.isPresent()) {
            int entryIndex = set.get().number(key.entry()) - 1;
            if (entryIndex >= 0) {
                next = next.withPage(key.set(), entryIndex);
            }
        }
        stack.shrink(1);
        saveAlbumData(next);
        slot.setChanged();
        return ItemStack.EMPTY;
    }

    /** Scans the player's inventory for all already-owned stickers and recycles them into the duplicate pool. */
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

    /** Spends {@code duplicatesPerVoucher} dupes and gives the player 1 of the chosen voucher. */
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
