package com.stickerbook.client;

import static com.stickerbook.client.StickerbookTheme.*;

import com.stickerbook.album.AlbumData;
import com.stickerbook.config.StickerbookConfig;
import com.stickerbook.network.ModNetwork;
import com.stickerbook.sticker.StickerEntry;
import com.stickerbook.sticker.StickerKey;
import com.stickerbook.sticker.StickerSet;
import com.stickerbook.sticker.StickerText;
import com.stickerbook.sticker.StickerTiers;
import com.stickerbook.sticker.StickerVariant;
import java.util.List;
import java.util.Locale;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;

/**
 * Renders and handles clicks for the Album tab:
 * <ul>
 *   <li>Left page: mob name, category pill, 3D mob spotlight, Normal/Shiny toggle, progress bar, bottom-left {@code <} arrow.</li>
 *   <li>Right page: clean 4x2 visual sticker tiles (full variant name + status on hover), variant sub-page arrows, bottom-right {@code >} arrow.</li>
 * </ul>
 */
final class AlbumTabRenderer {
    private static final int VARIANTS_PER_PAGE = 8;

    private final EntityPreviewCache previews = new EntityPreviewCache();
    int speciesIndex = 0;
    int variantPage = 0;
    boolean showShiny = false;
    int selectedVariantIndex = 0;
    boolean selectedBaby = false;

    void resetSelection() {
        speciesIndex = 0;
        variantPage = 0;
        selectedVariantIndex = 0;
        selectedBaby = false;
    }

    /** Jumps directly to the given species index (used when shift-clicking a new sticker into the album). */
    void jumpToSpecies(int index) {
        speciesIndex = Math.max(0, index);
        variantPage = 0;
        selectedVariantIndex = 0;
        selectedBaby = false;
    }

    void render(GuiGraphicsExtractor g, Font font, Minecraft mc, int x, int y,
                StickerSet set, List<StickerEntry> entries, AlbumData album, int mouseX, int mouseY) {
        if (entries.isEmpty()) {
            g.text(font, "No matching mobs", x + LEFT_X, y + 40, INK_MUTED, false);
            return;
        }
        speciesIndex = Math.clamp(speciesIndex, 0, entries.size() - 1);
        StickerEntry entry = entries.get(speciesIndex);
        StickerTiers tiers = StickerbookConfig.get().tiers();

        renderLeftSpotlight(g, font, mc, x + LEFT_X, y, set, entry, album, tiers, mouseX, mouseY);
        renderRightSlots(g, font, mc, x + RIGHT_X, y, set, entry, entries.size(), album, tiers, mouseX, mouseY);
    }

    private void renderLeftSpotlight(GuiGraphicsExtractor g, Font font, Minecraft mc, int lx, int y,
                                     StickerSet set, StickerEntry entry, AlbumData album, StickerTiers tiers,
                                     int mouseX, int mouseY) {
        // Mob name (no #000 number so long names like "Ender Dragon" fit without truncation) + Category pill
        StickerKey baseKey = new StickerKey(set.id(), entry.id(), entry.variantsOrDefault().get(0).id(), false, false);
        String speciesName = StickerText.speciesName(baseKey).getString();
        String cat = entry.category().toUpperCase(Locale.ROOT);
        int bw = font.width(cat) + 6;

        g.text(font, speciesName, lx, y + 32, INK, false);
        int pillY = (font.width(speciesName) + bw + 4 <= LEFT_PAGE_W) ? y + 30 : y + 42;
        int pillX = (pillY == y + 30) ? lx + LEFT_PAGE_W - bw : lx;
        bevel(g, pillX, pillY, bw, 11, categoryColor(entry.category()), PAPER_LT, LEATHER_DK);
        g.text(font, cat, pillX + 3, pillY + 2, PAPER_LT, false);

        // 3D Spotlight frame (shifted down slightly only if the pill wrapped to line 2)
        int fy = (pillY == y + 30) ? y + 46 : y + 55;
        int fh = (pillY == y + 30) ? 70 : 61;
        int fx = lx + 9, fw = 112;
        bevel(g, fx, fy, fw, fh, PAPER_SHAD, SLOT_DK, PAPER_LT);
        g.fill(fx + 2, fy + 2, fx + fw - 2, fy + fh - 2, 0xFFE2D4B6);

        List<StickerVariant> variants = tiers.variants()
                ? entry.variantsOrDefault()
                : List.of(entry.variantsOrDefault().get(0));
        selectedVariantIndex = Math.clamp(selectedVariantIndex, 0, variants.size() - 1);
        StickerVariant previewVar = variants.get(selectedVariantIndex);
        previews.render(g, mc, entry, previewVar, selectedBaby && entry.baby(),
                fx + 4, fy + 4, fx + fw - 4, fy + fh - 12, 3f, 28f, 34f, mouseX, mouseY);

        String previewLabel = variantDisplayName(entry, previewVar, selectedBaby && entry.baby());
        g.text(font, previewLabel, fx + (fw - font.width(previewLabel)) / 2, fy + fh - 10, INK_MUTED, false);

        // Normal / Shiny toggle pills (clean text, no '*')
        bevel(g, lx + 2, y + 121, 60, 14, !showShiny ? BTN_HL : BTN_BG, !showShiny ? GOLD : PAPER_LT, SLOT_DK);
        g.text(font, "Normal", lx + 14, y + 124, INK, false);
        bevel(g, lx + 68, y + 121, 60, 14, showShiny ? BTN_HL : BTN_BG, showShiny ? GOLD : PAPER_LT, SLOT_DK);
        g.text(font, "Shiny", lx + 84, y + 124, showShiny ? GOLD_DK : INK, false);

        // Progress title + bar
        List<StickerKey> allKeys = set.stickers(entry, tiers);
        long owned = allKeys.stream().filter(album::has).count();
        g.text(font, "Progress: " + owned + " / " + allKeys.size(), lx, y + 140, INK, false);
        drawProgressBar(g, lx, y + 151, LEFT_PAGE_W, 8, owned, allKeys.size(), owned == allKeys.size() ? GOLD : GREEN);

        // Bottom-left Prev page arrow
        bevel(g, lx, y + 165, 18, 14, BTN_BG, PAPER_LT, SLOT_DK);
        g.text(font, "<", lx + 6, y + 168, INK, false);
    }

    private void renderRightSlots(GuiGraphicsExtractor g, Font font, Minecraft mc, int rx, int y,
                                  StickerSet set, StickerEntry entry, int totalEntries, AlbumData album,
                                  StickerTiers tiers, int mouseX, int mouseY) {
        List<StickerKey> pageSlots = displaySlots(set, entry, tiers);
        int totalSubPages = Math.max(1, (pageSlots.size() + VARIANTS_PER_PAGE - 1) / VARIANTS_PER_PAGE);
        variantPage = Math.clamp(variantPage, 0, totalSubPages - 1);

        String counter = (speciesIndex + 1) + " / " + totalEntries;
        g.text(font, counter, rx + RIGHT_PAGE_W - font.width(counter), y + 32, INK_MUTED, false);

        int start = variantPage * VARIANTS_PER_PAGE;
        int end = Math.min(pageSlots.size(), start + VARIANTS_PER_PAGE);
        for (int i = start; i < end; i++) {
            StickerKey key = pageSlots.get(i);
            int sx = rx + ((i - start) % 4) * 34;
            int sy = y + 48 + ((i - start) / 4) * 42;
            renderVariantTile(g, font, mc, entry, key, album, sx, sy, mouseX, mouseY);
        }

        if (totalSubPages > 1) {
            bevel(g, rx + 42, y + 136, 22, 12, BTN_BG, PAPER_LT, SLOT_DK);
            g.text(font, "<<", rx + 47, y + 138, INK, false);
            bevel(g, rx + 70, y + 136, 22, 12, BTN_BG, PAPER_LT, SLOT_DK);
            g.text(font, ">>", rx + 75, y + 138, INK, false);
        }

        // Bottom-right Next page arrow
        bevel(g, rx + RIGHT_PAGE_W - 18, y + 165, 18, 14, BTN_BG, PAPER_LT, SLOT_DK);
        g.text(font, ">", rx + RIGHT_PAGE_W - 11, y + 168, INK, false);
    }

    /** Renders one clean visual sticker tile (no cramped text below; full name + status on hover). */
    private void renderVariantTile(GuiGraphicsExtractor g, Font font, Minecraft mc, StickerEntry entry,
                                   StickerKey key, AlbumData album, int sx, int sy, int mouseX, int mouseY) {
        boolean owned = album.has(key);
        int tl = key.shiny() ? GOLD : SLOT_DK;
        int br = key.shiny() ? GOLD_DK : SLOT_LT;
        bevel(g, sx, sy, 31, 36, owned ? PAPER_LT : SLOT_BG, tl, br);

        if (owned) {
            g.fill(sx + 2, sy + 2, sx + 29, sy + 34, key.shiny() ? 0xFFF6E39A : 0xFFE5D5B5);
            StickerVariant slotVar = entry.variant(key.variant()).orElse(StickerVariant.DEFAULT);
            previews.render(g, mc, entry, slotVar, key.baby(),
                    sx + 2, sy + 2, sx + 29, sy + 34, 2f, 14f, 16f, sx + 24f, sy + 14f);
        } else {
            g.fill(sx + 4, sy + 4, sx + 27, sy + 32, SILHOUETTE);
            g.text(font, "?", sx + 13, sy + 14, PAPER_SHAD, false);
        }

        if (hit(mouseX, mouseY, sx, sy, 31, 36)) {
            StickerVariant slotVar = entry.variant(key.variant()).orElse(StickerVariant.DEFAULT);
            String fullName = variantDisplayName(entry, slotVar, key.baby());
            if (key.shiny()) fullName = "Shiny " + fullName;
            Component status = Component.literal(owned ? "Collected" : "Missing")
                    .withStyle(owned ? ChatFormatting.GREEN : ChatFormatting.GRAY);
            g.setComponentTooltipForNextFrame(font, List.of(
                    Component.literal(fullName).withStyle(key.shiny() ? ChatFormatting.GOLD : ChatFormatting.WHITE),
                    status), mouseX, mouseY);
        }
    }

    boolean handleClick(double mx, double my, int x, int y, StickerSet set, List<StickerEntry> entries) {
        int lx = x + LEFT_X;
        if (hit(mx, my, lx + 2, y + 121, 60, 14)) { showShiny = false; return true; }
        if (hit(mx, my, lx + 68, y + 121, 60, 14)) { showShiny = true; return true; }
        if (hit(mx, my, lx, y + 165, 18, 14)) { stepSpecies(set, entries, -1); return true; }

        int rx = x + RIGHT_X;
        if (hit(mx, my, rx + RIGHT_PAGE_W - 18, y + 165, 18, 14)) { stepSpecies(set, entries, 1); return true; }
        if (hit(mx, my, rx + 42, y + 136, 22, 12)) { variantPage = Math.max(0, variantPage - 1); return true; }
        if (hit(mx, my, rx + 70, y + 136, 22, 12)) { variantPage++; return true; }

        return handleVariantTileClick(mx, my, rx, y, set, entries);
    }

    private boolean handleVariantTileClick(double mx, double my, int rx, int y, StickerSet set, List<StickerEntry> entries) {
        if (entries.isEmpty()) return false;
        StickerEntry entry = entries.get(Math.min(speciesIndex, entries.size() - 1));
        List<StickerKey> slots = displaySlots(set, entry, StickerbookConfig.get().tiers());
        int start = variantPage * VARIANTS_PER_PAGE;
        int end = Math.min(slots.size(), start + VARIANTS_PER_PAGE);
        for (int i = start; i < end; i++) {
            int sx = rx + ((i - start) % 4) * 34;
            int sy = y + 48 + ((i - start) / 4) * 42;
            if (!hit(mx, my, sx, sy, 31, 36)) continue;

            StickerKey clicked = slots.get(i);
            selectedBaby = clicked.baby();
            List<StickerVariant> vars = entry.variantsOrDefault();
            for (int vi = 0; vi < vars.size(); vi++) {
                if (vars.get(vi).id().equals(clicked.variant())) {
                    selectedVariantIndex = vi;
                    break;
                }
            }
            return true;
        }
        return false;
    }

    private void stepSpecies(StickerSet set, List<StickerEntry> entries, int delta) {
        if (entries.isEmpty()) return;
        speciesIndex = Math.floorMod(speciesIndex + delta, entries.size());
        variantPage = 0;
        selectedVariantIndex = 0;
        selectedBaby = false;
        ModNetwork.sendSetPage(set.id(), speciesIndex);
    }

    private List<StickerKey> displaySlots(StickerSet set, StickerEntry entry, StickerTiers tiers) {
        List<StickerKey> all = set.stickers(entry, tiers);
        List<StickerKey> filtered = all.stream().filter(k -> k.shiny() == showShiny).toList();
        return filtered.isEmpty() ? all : filtered;
    }

    private static String variantDisplayName(StickerEntry entry, StickerVariant variant, boolean baby) {
        if (baby) return "Baby";
        if (variant.isDefault()) return "Default";
        if (variant.nameKey().isPresent()) return Component.translatable(variant.nameKey().get()).getString();
        return variant.name().orElse(capitalize(variant.id().replace('_', ' ')));
    }
}
