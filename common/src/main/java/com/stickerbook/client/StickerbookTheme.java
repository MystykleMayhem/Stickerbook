package com.stickerbook.client;

import com.stickerbook.Stickerbook;
import java.util.Locale;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.resources.Identifier;

/**
 * Shared visual constants and low-level drawing helpers for the Stickerbook GUI.
 * Keeps palette, safe page margins, and bevel/tab/progress-bar drawing in one place.
 */
final class StickerbookTheme {
    static final Identifier BOOK_BG =
            Identifier.fromNamespaceAndPath(Stickerbook.MOD_ID, "textures/gui/book_background.png");

    // Verified safe inner margins for book_background.png (352x178 drawn at x+4, y+18).
    // Left page is shifted right (+6px) so content sits centered between the left edge and spine.
    static final int LEFT_X = 32;
    static final int LEFT_PAGE_W = 130;
    static final int RIGHT_X = 192;
    static final int RIGHT_PAGE_W = 136;

    // Warm leather & parchment palette
    static final int LEATHER_DK = 0xFF3E2316;
    static final int LEATHER    = 0xFF5E3622;
    static final int LEATHER_LT = 0xFF7E4C30;
    static final int GOLD_DK    = 0xFF9E721C;
    static final int GOLD       = 0xFFE0B238;
    static final int PAPER_EDGE = 0xFFB69870;
    static final int PAPER      = 0xFFECDCBC;
    static final int PAPER_LT   = 0xFFF6EAD0;
    static final int PAPER_SHAD = 0xFFD4C09C;
    static final int INK        = 0xFF3A281C;
    static final int INK_MUTED  = 0xFF786048;
    static final int SLOT_BG    = 0xFFC4B08E;
    static final int SLOT_DK    = 0xFF887254;
    static final int SLOT_LT    = 0xFFF8EEDA;
    static final int SILHOUETTE = 0xFF4E5662;
    static final int GREEN      = 0xFF40883E;
    static final int GREEN_LT   = 0xFF68B860;
    static final int BLUE       = 0xFF3876B0;
    static final int RED        = 0xFFB03E36;
    static final int PURPLE     = 0xFF8644A8;
    static final int BTN_BG     = 0xFFBAA27E;
    static final int BTN_HL     = 0xFFD6C09A;

    private StickerbookTheme() {}

    /** Draws a 1px beveled rectangle (top/left highlight, bottom/right shadow). */
    static void bevel(GuiGraphicsExtractor g, int x, int y, int w, int h, int fill, int tl, int br) {
        g.fill(x, y, x + w, y + h, fill);
        g.fill(x, y, x + w, y + 1, tl);
        g.fill(x, y, x + 1, y + h, tl);
        g.fill(x, y + h - 1, x + w, y + h, br);
        g.fill(x + w - 1, y, x + w, y + h, br);
    }

    /** Draws one compact top navigation tab above the book cover. */
    static void drawTab(GuiGraphicsExtractor g, Font font, int x, int y, int w, String label, boolean active) {
        int labelX = x + (w - font.width(label)) / 2;
        if (active) {
            bevel(g, x, y, w, 17, PAPER_LT, GOLD, LEATHER_DK);
            g.text(font, label, labelX, y + 5, INK, false);
        } else {
            bevel(g, x, y + 3, w, 14, LEATHER_LT, LEATHER_LT, LEATHER_DK);
            g.text(font, label, labelX, y + 6, PAPER, false);
        }
    }

    /** Draws a horizontal progress bar with a beveled frame. */
    static void drawProgressBar(GuiGraphicsExtractor g, int x, int y, int w, int h, long have, long total, int fillCol) {
        bevel(g, x, y, w, h, SLOT_BG, SLOT_DK, SLOT_LT);
        int fillW = total <= 0 ? 0 : (int) ((w - 2) * have / total);
        if (fillW > 0) {
            g.fill(x + 1, y + 1, x + 1 + fillW, y + h - 1, fillCol);
        }
    }

    /** Returns true if the mouse point (mx, my) lies inside the given rectangle. */
    static boolean hit(double mx, double my, int x, int y, int w, int h) {
        return mx >= x && mx < x + w && my >= y && my < y + h;
    }

    /** Maps a mob category name to its badge color. */
    static int categoryColor(String category) {
        return switch (category.toLowerCase(Locale.ROOT)) {
            case "passive" -> GREEN;
            case "neutral" -> BLUE;
            case "hostile" -> RED;
            case "boss" -> PURPLE;
            default -> INK_MUTED;
        };
    }

    static String capitalize(String s) {
        return s.isEmpty() ? s : Character.toUpperCase(s.charAt(0)) + s.substring(1);
    }
}
