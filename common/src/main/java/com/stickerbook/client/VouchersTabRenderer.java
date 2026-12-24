package com.stickerbook.client;

import static com.stickerbook.client.StickerbookTheme.*;

import com.stickerbook.album.AlbumData;
import com.stickerbook.config.StickerbookConfig;
import com.stickerbook.menu.StickerbookMenu;
import com.stickerbook.network.ModNetwork;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.world.item.ItemStack;

/** Renders and handles clicks for the Vouchers tab: duplicate pool + 100-dupe voucher minting. */
final class VouchersTabRenderer {

    void render(GuiGraphicsExtractor g, Font font, int x, int y, AlbumData album) {
        int cost = StickerbookConfig.get().duplicatesPerVoucher;
        int dupes = album.duplicateCount();

        // Left page: Duplicate Pool summary
        int lx = x + LEFT_X;
        g.text(font, "DUPLICATE POOL", lx, y + 36, INK, false);
        bevel(g, lx, y + 52, PAGE_W, 40, PAPER_LT, GOLD_DK, PAPER_EDGE);
        g.text(font, dupes + " Duplicates", lx + 28, y + 60, INK, false);
        g.text(font, "Cost: " + cost + " per Voucher", lx + 12, y + 75, INK_MUTED, false);

        bevel(g, lx, y + 102, PAGE_W, 20, BTN_HL, PAPER_LT, SLOT_DK);
        g.text(font, "Deposit All Dupes", lx + 22, y + 108, INK, false);

        String openKey = StickerbookClient.OPEN_BOOK_KEY.getTranslatedKeyMessage().getString();
        g.text(font, "Press [" + openKey + "] anytime to", lx, y + 134, INK_MUTED, false);
        g.text(font, "open from Curio slot!", lx, y + 146, INK_MUTED, false);

        // Right page: 6 voucher mint rows
        int rx = x + RIGHT_X;
        g.text(font, "MINT VOUCHER (" + cost + ")", rx, y + 32, INK, false);
        boolean canAfford = dupes >= cost;
        for (int i = 0; i < StickerbookMenu.VOUCHERS.size(); i++) {
            int vy = y + 45 + i * 22;
            ItemStack icon = new ItemStack(StickerbookMenu.VOUCHERS.get(i).get());
            bevel(g, rx, vy, PAGE_W, 20, PAPER_LT, SLOT_DK, SLOT_LT);
            g.item(icon, rx + 2, vy + 2);
            g.text(font, icon.getHoverName().getString().replace(" Voucher", ""), rx + 21, vy + 6, INK, false);

            int bx = rx + PAGE_W - 30;
            bevel(g, bx, vy + 2, 27, 15, canAfford ? GREEN : SLOT_BG, canAfford ? GREEN_LT : SLOT_DK, LEATHER_DK);
            g.text(font, "Mint", bx + 4, vy + 6, canAfford ? PAPER_LT : INK_MUTED, false);
        }
    }

    boolean handleClick(double mx, double my, int x, int y) {
        if (hit(mx, my, x + LEFT_X, y + 102, PAGE_W, 20)) {
            ModNetwork.sendDepositAllDupes();
            return true;
        }
        int bx = x + RIGHT_X + PAGE_W - 30;
        for (int i = 0; i < StickerbookMenu.VOUCHERS.size(); i++) {
            if (hit(mx, my, bx, y + 45 + i * 22 + 2, 27, 15)) {
                ModNetwork.sendMintVoucher(i);
                return true;
            }
        }
        return false;
    }
}
