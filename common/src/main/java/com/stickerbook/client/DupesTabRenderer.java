package com.stickerbook.client;

import static com.stickerbook.client.StickerbookTheme.*;

import com.stickerbook.album.AlbumData;
import com.stickerbook.config.StickerbookConfig;
import com.stickerbook.menu.StickerbookMenu;
import com.stickerbook.network.ModNetwork;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.world.item.ItemStack;

/**
 * Renders and handles clicks for the Dupes tab:
 * <ul>
 *   <li>Left page: {@code Dupes} summary box, {@code Drop to Deposit} drag-and-drop slot, and {@code Deposit All} button.</li>
 *   <li>Right page: {@code Voucher Store} with all 6 vouchers and one-click {@code Buy} buttons.</li>
 * </ul>
 */
final class DupesTabRenderer {

    void render(GuiGraphicsExtractor g, Font font, int x, int y, AlbumData album) {
        int cost = StickerbookConfig.get().duplicatesPerVoucher;
        int dupes = album.duplicateCount();

        // Left page: Dupes summary + drag-and-drop deposit slot + Deposit All button
        int lx = x + LEFT_X;
        g.text(font, "Dupes", lx, y + 32, INK, false);

        bevel(g, lx, y + 46, LEFT_PAGE_W, 42, PAPER_LT, GOLD_DK, PAPER_EDGE);
        String totalLine = "Total: " + dupes + " Dupes";
        g.text(font, totalLine, lx + (LEFT_PAGE_W - font.width(totalLine)) / 2, y + 54, INK, false);
        String costLine = "Vouchers cost " + cost + " Dupes";
        g.text(font, costLine, lx + (LEFT_PAGE_W - font.width(costLine)) / 2, y + 70, INK_MUTED, false);

        // Drag-and-drop duplicate slot (backed by Slot 0 in StickerbookMenu)
        String dropLabel = "Drop to Deposit";
        g.text(font, dropLabel, lx + (LEFT_PAGE_W - font.width(dropLabel)) / 2, y + 112, INK_MUTED, false);
        bevel(g, x + StickerbookMenu.DUPE_SLOT_X - 1, y + StickerbookMenu.DUPE_SLOT_Y - 1,
                18, 18, SLOT_BG, SLOT_DK, SLOT_LT);

        bevel(g, lx + 12, y + 152, LEFT_PAGE_W - 24, 18, BTN_HL, PAPER_LT, SLOT_DK);
        String depositLabel = "Deposit All";
        g.text(font, depositLabel, lx + (LEFT_PAGE_W - font.width(depositLabel)) / 2, y + 157, INK, false);

        // Right page: Voucher Store
        int rx = x + RIGHT_X;
        g.text(font, "Voucher Store", rx, y + 32, INK, false);
        boolean canAfford = dupes >= cost;
        for (int i = 0; i < StickerbookMenu.VOUCHERS.size(); i++) {
            int vy = y + 45 + i * 22;
            ItemStack icon = new ItemStack(StickerbookMenu.VOUCHERS.get(i).get());
            bevel(g, rx, vy, RIGHT_PAGE_W, 20, PAPER_LT, SLOT_DK, SLOT_LT);
            g.item(icon, rx + 2, vy + 2);
            g.text(font, icon.getHoverName().getString().replace(" Voucher", ""), rx + 21, vy + 6, INK, false);

            int bx = rx + RIGHT_PAGE_W - 28;
            bevel(g, bx, vy + 2, 25, 15, canAfford ? GREEN : SLOT_BG, canAfford ? GREEN_LT : SLOT_DK, LEATHER_DK);
            g.text(font, "Buy", bx + 4, vy + 6, canAfford ? PAPER_LT : INK_MUTED, false);
        }
    }

    boolean handleClick(double mx, double my, int x, int y) {
        if (hit(mx, my, x + LEFT_X + 12, y + 152, LEFT_PAGE_W - 24, 18)) {
            ModNetwork.sendDepositAllDupes();
            return true;
        }
        int bx = x + RIGHT_X + RIGHT_PAGE_W - 28;
        for (int i = 0; i < StickerbookMenu.VOUCHERS.size(); i++) {
            if (hit(mx, my, bx, y + 45 + i * 22 + 2, 25, 15)) {
                ModNetwork.sendMintVoucher(i);
                return true;
            }
        }
        return false;
    }
}
