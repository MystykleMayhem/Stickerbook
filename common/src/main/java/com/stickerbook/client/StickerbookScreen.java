package com.stickerbook.client;

import static com.stickerbook.client.StickerbookTheme.*;

import com.mojang.blaze3d.platform.InputConstants;
import com.stickerbook.album.AlbumData;
import com.stickerbook.config.StickerbookConfig;
import com.stickerbook.menu.StickerbookMenu;
import com.stickerbook.sticker.StickerEntry;
import com.stickerbook.sticker.StickerRegistry;
import com.stickerbook.sticker.StickerSet;
import com.stickerbook.sticker.StickerTiers;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;

/**
 * Top-level Stickerbook screen: manages the 3 tabs ({@code Album}, {@code Dupes}, {@code Effects}),
 * search/filter bar, textured book shell, inventory tray, Escape handling, and auto-turning to newly slotted mobs.
 */
public class StickerbookScreen extends AbstractContainerScreen<StickerbookMenu> {
    private static final String[] FILTERS = {"all", "passive", "neutral", "hostile", "boss", "missing"};

    private enum Tab { ALBUM, DUPES, EFFECTS }

    private final AlbumTabRenderer albumTab = new AlbumTabRenderer();
    private final DupesTabRenderer dupesTab = new DupesTabRenderer();
    private final EffectsTabRenderer effectsTab = new EffectsTabRenderer();

    private Tab activeTab = Tab.ALBUM;
    private int filterIndex = 0;
    private int lastCollectedCount = -1;
    private EditBox searchBox;

    public StickerbookScreen(StickerbookMenu menu, Inventory inv, Component title) {
        super(menu, inv, title, StickerbookMenu.GUI_WIDTH, StickerbookMenu.GUI_HEIGHT);
    }

    @Override
    protected void init() {
        super.init();
        AlbumData album = menu.getAlbumData();
        albumTab.speciesIndex = album.lastPage();
        lastCollectedCount = album.collected().size();
        menu.setDupeSlotVisible(activeTab == Tab.DUPES);

        searchBox = new EditBox(font, leftPos + 206, topPos + 3, 86, 13, Component.literal("Search"));
        searchBox.setMaxLength(40);
        searchBox.setHint(Component.literal("Search..."));
        searchBox.setResponder(text -> albumTab.resetSelection());
        addRenderableWidget(searchBox);
    }

    @Override
    protected void containerTick() {
        super.containerTick();
        // When a sticker is shift-clicked into the album, jump straight to that mob's page on the Album tab.
        AlbumData album = menu.getAlbumData();
        int nowCollected = album.collected().size();
        if (lastCollectedCount >= 0 && nowCollected > lastCollectedCount) {
            setActiveTab(Tab.ALBUM);
            filterIndex = 0;
            if (searchBox != null && !searchBox.getValue().isEmpty()) {
                searchBox.setValue("");
            }
            albumTab.jumpToSpecies(album.lastPage());
        }
        lastCollectedCount = nowCollected;
    }

    private void setActiveTab(Tab tab) {
        activeTab = tab;
        menu.setDupeSlotVisible(tab == Tab.DUPES);
        if (tab != Tab.ALBUM && searchBox != null) {
            searchBox.setFocused(false);
        }
    }

    @Override
    protected void extractLabels(GuiGraphicsExtractor g, int mouseX, int mouseY) {
        // Page titles are rendered by each tab inside extractBackground.
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor g, int mouseX, int mouseY, float partialTick) {
        int x = leftPos;
        int y = topPos;

        // Compact top tabs: Album | Dupes | Effects
        drawTab(g, font, x + 10, y + 2, 42, "Album", activeTab == Tab.ALBUM);
        drawTab(g, font, x + 55, y + 2, 42, "Dupes", activeTab == Tab.DUPES);
        drawTab(g, font, x + 100, y + 2, 48, "Effects", activeTab == Tab.EFFECTS);

        if (searchBox != null) searchBox.visible = (activeTab == Tab.ALBUM);
        if (activeTab == Tab.ALBUM) {
            bevel(g, x + 296, y + 3, 56, 13, BTN_BG, PAPER_LT, SLOT_DK);
            String label = capitalize(FILTERS[filterIndex]);
            g.text(font, label, x + 296 + (56 - font.width(label)) / 2, y + 6, INK, false);
        }

        // Textured open leather-and-parchment book + bottom inventory tray
        g.blit(RenderPipelines.GUI_TEXTURED, BOOK_BG, x + 4, y + 18, 0f, 0f, 352, 178, 352, 178);
        drawInventoryTray(g, x, y);

        AlbumData album = menu.getAlbumData();
        switch (activeTab) {
            case ALBUM -> currentSet().ifPresentOrElse(
                    set -> albumTab.render(g, font, minecraft, x, y, set, filteredEntries(set, album), album, mouseX, mouseY),
                    () -> g.text(font, "No sticker sets loaded", x + LEFT_X, y + 40, INK, false));
            case DUPES -> dupesTab.render(g, font, x, y, album);
            case EFFECTS -> effectsTab.render(g, font, x, y, album, mouseX, mouseY);
        }
    }

    private void drawInventoryTray(GuiGraphicsExtractor g, int x, int y) {
        bevel(g, x + 4, y + 198, imageWidth - 8, 92, LEATHER, LEATHER_LT, LEATHER_DK);
        bevel(g, x + 9, y + 202, imageWidth - 18, 84, PAPER_SHAD, PAPER_EDGE, PAPER_LT);
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                bevel(g, x + StickerbookMenu.INV_X - 1 + col * 18, y + StickerbookMenu.INV_Y - 1 + row * 18,
                        18, 18, SLOT_BG, SLOT_DK, SLOT_LT);
            }
        }
        for (int col = 0; col < 9; col++) {
            bevel(g, x + StickerbookMenu.INV_X - 1 + col * 18, y + StickerbookMenu.HOTBAR_Y - 1,
                    18, 18, SLOT_BG, SLOT_DK, SLOT_LT);
        }
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        double mx = event.x();
        double my = event.y();
        int x = leftPos;
        int y = topPos;

        if (hit(mx, my, x + 10, y + 2, 42, 16)) { setActiveTab(Tab.ALBUM); return true; }
        if (hit(mx, my, x + 55, y + 2, 42, 16)) { setActiveTab(Tab.DUPES); return true; }
        if (hit(mx, my, x + 100, y + 2, 48, 16)) { setActiveTab(Tab.EFFECTS); return true; }

        if (activeTab == Tab.ALBUM) {
            if (hit(mx, my, x + 296, y + 3, 56, 13)) {
                filterIndex = (filterIndex + 1) % FILTERS.length;
                albumTab.resetSelection();
                return true;
            }
            Optional<StickerSet> set = currentSet();
            if (set.isPresent() && albumTab.handleClick(mx, my, x, y, set.get(), filteredEntries(set.get(), menu.getAlbumData()))) {
                return true;
            }
        } else if (activeTab == Tab.DUPES && dupesTab.handleClick(mx, my, x, y)) {
            return true;
        } else if (activeTab == Tab.EFFECTS && effectsTab.handleClick(mx, my, x, y)) {
            return true;
        }
        return super.mouseClicked(event, doubleClick);
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        // Always allow Escape to close the book, even when the search box has keyboard focus.
        if (event.key() == InputConstants.KEY_ESCAPE) {
            onClose();
            return true;
        }
        if (searchBox != null && searchBox.isFocused()) {
            searchBox.keyPressed(event);
            return true; // Swallow inventory/movement hotkeys while typing in Search
        }
        return super.keyPressed(event);
    }

    private Optional<StickerSet> currentSet() {
        AlbumData album = menu.getAlbumData();
        if (album.activeSet().isPresent()) {
            Optional<StickerSet> s = StickerRegistry.set(album.activeSet().get());
            if (s.isPresent()) return s;
        }
        return StickerRegistry.sets().values().stream().findFirst();
    }

    private List<StickerEntry> filteredEntries(StickerSet set, AlbumData album) {
        String q = searchBox == null ? "" : searchBox.getValue().trim().toLowerCase(Locale.ROOT);
        String filter = FILTERS[filterIndex];
        StickerTiers tiers = StickerbookConfig.get().tiers();

        List<StickerEntry> out = new ArrayList<>();
        for (StickerEntry e : set.entries()) {
            if (matchesFilter(set, e, album, tiers, filter, q)) out.add(e);
        }
        return out;
    }

    private static boolean matchesFilter(StickerSet set, StickerEntry e, AlbumData album,
                                         StickerTiers tiers, String filter, String query) {
        if (filter.equals("missing")) {
            if (set.stickers(e, tiers).stream().allMatch(album::has)) return false;
        } else if (!filter.equals("all") && !e.category().equalsIgnoreCase(filter)) {
            return false;
        }
        if (query.isEmpty()) return true;
        String name = e.name().orElse(e.id().getPath().replace('_', ' ')).toLowerCase(Locale.ROOT);
        return name.contains(query)
                || e.category().toLowerCase(Locale.ROOT).contains(query)
                || String.valueOf(set.number(e.id())).contains(query);
    }
}
