package com.stickerbook.client;

import static com.stickerbook.client.StickerbookTheme.*;

import com.stickerbook.album.AlbumData;
import com.stickerbook.bonus.BonusRegistry;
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
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;

/**
 * Renders and handles clicks for the Album tab:
 * left page species spotlight + 3D preview, right page 4x2 variant/baby grid + footer controls.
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
        renderRightSlots(g, font, mc, x + RIGHT_X, y, set, entry, entries.size(), album, tiers);
    }

    private void renderLeftSpotlight(GuiGraphicsExtractor g, Font font, Minecraft mc, int lx, int y,
                                     StickerSet set, StickerEntry entry, AlbumData album, StickerTiers tiers,
                                     int mouseX, int mouseY) {
        StickerKey baseKey = new StickerKey(set.id(), entry.id(), entry.variantsOrDefault().get(0).id(), false, false);
        String header = String.format(Locale.ROOT, "#%03d %s", set.number(entry.id()), StickerText.speciesName(baseKey).getString());
        g.text(font, truncate(header, 15), lx, y + 34, INK, false);

        String cat = entry.category().toUpperCase(Locale.ROOT);
        int bw = font.width(cat) + 6;
        bevel(g, lx + PAGE_W - bw, y + 32, bw, 12, categoryColor(entry.category()), PAPER_LT, LEATHER_DK);
        g.text(font, cat, lx + PAGE_W - bw + 3, y + 34, PAPER_LT, false);

        int fx = lx + 12, fy = y + 48, fw = 112, fh = 68;
        bevel(g, fx, fy, fw, fh, PAPER_SHAD, SLOT_DK, PAPER_LT);
        g.fill(fx + 2, fy + 2, fx + fw - 2, fy + fh - 2, 0xFFE2D4B6);

        List<StickerVariant> variants = tiers.variants()
                ? entry.variantsOrDefault()
                : List.of(entry.variantsOrDefault().get(0));
        selectedVariantIndex = Math.clamp(selectedVariantIndex, 0, variants.size() - 1);
        StickerVariant previewVar = variants.get(selectedVariantIndex);
        previews.render(g, mc, entry, previewVar, selectedBaby && entry.baby(),
                fx + 4, fy + 4, fx + fw - 4, fy + fh - 12, 12f, 28f, 34f, mouseX, mouseY);

        String label = selectedBaby && entry.baby() ? "Baby" : (previewVar.isDefault() ? "Default" : previewVar.name().orElse(previewVar.id()));
        if (showShiny) label = "* " + label;
        g.text(font, label, fx + (fw - font.width(label)) / 2, fy + fh - 10, INK_MUTED, false);

        // Normal / Shiny toggles
        bevel(g, lx + 4, y + 121, 61, 14, !showShiny ? BTN_HL : BTN_BG, !showShiny ? GOLD : PAPER_LT, SLOT_DK);
        g.text(font, "Normal", lx + 16, y + 124, INK, false);
        bevel(g, lx + 71, y + 121, 61, 14, showShiny ? BTN_HL : BTN_BG, showShiny ? GOLD : PAPER_LT, SLOT_DK);
        g.text(font, "Shiny *", lx + 82, y + 124, showShiny ? GOLD_DK : INK, false);

        // Progress bar + related bonus hint
        List<StickerKey> allKeys = set.stickers(entry, tiers);
        long owned = allKeys.stream().filter(album::has).count();
        g.text(font, "Progress: " + owned + " / " + allKeys.size(), lx, y + 141, INK, false);
        drawProgressBar(g, lx, y + 152, PAGE_W, 8, owned, allKeys.size(), owned == allKeys.size() ? GOLD : GREEN);

        BonusRegistry.all().values().stream()
                .filter(b -> b.entries().contains(entry.id()))
                .findFirst()
                .ifPresent(b -> {
                    List<StickerKey> req = b.requiredStickers(tiers);
                    long have = req.stream().filter(album::has).count();
                    g.text(font, truncate(b.name() + " (" + have + "/" + req.size() + ")", 22), lx, y + 166, INK_MUTED, false);
                });
    }

    private void renderRightSlots(GuiGraphicsExtractor g, Font font, Minecraft mc, int rx, int y,
                                  StickerSet set, StickerEntry entry, int totalEntries, AlbumData album, StickerTiers tiers) {
        List<StickerKey> pageSlots = displaySlots(set, entry, tiers);
        int totalSubPages = Math.max(1, (pageSlots.size() + VARIANTS_PER_PAGE - 1) / VARIANTS_PER_PAGE);
        variantPage = Math.clamp(variantPage, 0, totalSubPages - 1);

        String varHeader = (showShiny ? "SHINY " : "") + "SLOTS (" + (variantPage + 1) + "/" + totalSubPages + ")";
        g.text(font, varHeader, rx, y + 34, showShiny ? GOLD_DK : INK, false);
        String counter = (speciesIndex + 1) + "/" + totalEntries;
        g.text(font, counter, rx + PAGE_W - font.width(counter), y + 34, INK_MUTED, false);

        int start = variantPage * VARIANTS_PER_PAGE;
        int end = Math.min(pageSlots.size(), start + VARIANTS_PER_PAGE);
        for (int i = start; i < end; i++) {
            renderVariantSlot(g, font, mc, entry, pageSlots.get(i), album,
                    rx + ((i - start) % 4) * 34, y + 48 + ((i - start) / 4) * 42);
        }

        if (totalSubPages > 1) {
            bevel(g, rx + 42, y + 134, 22, 12, BTN_BG, PAPER_LT, SLOT_DK);
            g.text(font, "<<", rx + 47, y + 136, INK, false);
            bevel(g, rx + 70, y + 134, 22, 12, BTN_BG, PAPER_LT, SLOT_DK);
            g.text(font, ">>", rx + 75, y + 136, INK, false);
        }

        bevel(g, rx, y + 149, 20, 15, BTN_BG, PAPER_LT, SLOT_DK);
        g.text(font, "<", rx + 7, y + 153, INK, false);
        bevel(g, rx + 23, y + 149, 90, 15, BTN_HL, PAPER_LT, SLOT_DK);
        g.text(font, "Deposit Dupes", rx + 32, y + 153, INK, false);
        bevel(g, rx + 116, y + 149, 20, 15, BTN_BG, PAPER_LT, SLOT_DK);
        g.text(font, ">", rx + 123, y + 153, INK, false);

        g.text(font, "Dupes: " + album.duplicateCount() + "  (Shift-click)", rx, y + 168, INK_MUTED, false);
    }

    private void renderVariantSlot(GuiGraphicsExtractor g, Font font, Minecraft mc, StickerEntry entry,
                                   StickerKey key, AlbumData album, int sx, int sy) {
        boolean owned = album.has(key);
        int tl = key.shiny() ? GOLD : SLOT_DK;
        int br = key.shiny() ? GOLD_DK : SLOT_LT;
        bevel(g, sx, sy, 31, 38, owned ? PAPER_LT : SLOT_BG, tl, br);

        if (owned) {
            g.fill(sx + 2, sy + 2, sx + 29, sy + 26, key.shiny() ? 0xFFF6E39A : 0xFFE5D5B5);
            StickerVariant slotVar = entry.variant(key.variant()).orElse(StickerVariant.DEFAULT);
            previews.render(g, mc, entry, slotVar, key.baby(),
                    sx + 2, sy + 2, sx + 29, sy + 26, 6f, 13f, 15f, sx + 24f, sy + 10f);
        } else {
            g.fill(sx + 4, sy + 4, sx + 27, sy + 24, SILHOUETTE);
            g.text(font, "?", sx + 13, sy + 10, PAPER_SHAD, false);
        }

        String label = key.baby() ? "Baby" : (key.variant().equals("default") ? "Base" : capitalize(key.variant()));
        if (label.length() > 5) label = label.substring(0, 5);
        g.text(font, label, sx + 2, sy + 28, owned ? INK : INK_MUTED, false);
    }

    boolean handleClick(double mx, double my, int x, int y, StickerSet set, List<StickerEntry> entries) {
        int lx = x + LEFT_X;
        if (hit(mx, my, lx + 4, y + 121, 61, 14)) { showShiny = false; return true; }
        if (hit(mx, my, lx + 71, y + 121, 61, 14)) { showShiny = true; return true; }

        int rx = x + RIGHT_X;
        if (hit(mx, my, rx, y + 149, 20, 15)) { stepSpecies(set, entries, -1); return true; }
        if (hit(mx, my, rx + 23, y + 149, 90, 15)) { ModNetwork.sendDepositAllDupes(); return true; }
        if (hit(mx, my, rx + 116, y + 149, 20, 15)) { stepSpecies(set, entries, 1); return true; }
        if (hit(mx, my, rx + 42, y + 134, 22, 12)) { variantPage = Math.max(0, variantPage - 1); return true; }
        if (hit(mx, my, rx + 70, y + 134, 22, 12)) { variantPage++; return true; }

        return handleVariantSlotClick(mx, my, rx, y, set, entries);
    }

    private boolean handleVariantSlotClick(double mx, double my, int rx, int y, StickerSet set, List<StickerEntry> entries) {
        if (entries.isEmpty()) return false;
        StickerEntry entry = entries.get(Math.min(speciesIndex, entries.size() - 1));
        List<StickerKey> slots = displaySlots(set, entry, StickerbookConfig.get().tiers());
        int start = variantPage * VARIANTS_PER_PAGE;
        int end = Math.min(slots.size(), start + VARIANTS_PER_PAGE);
        for (int i = start; i < end; i++) {
            int sx = rx + ((i - start) % 4) * 34;
            int sy = y + 48 + ((i - start) / 4) * 42;
            if (!hit(mx, my, sx, sy, 31, 38)) continue;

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
}
