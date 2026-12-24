package com.stickerbook.client;

import static com.stickerbook.client.StickerbookTheme.*;

import com.stickerbook.album.AlbumData;
import com.stickerbook.bonus.BonusPerk;
import com.stickerbook.bonus.BonusRegistry;
import com.stickerbook.bonus.BonusSet;
import com.stickerbook.config.StickerbookConfig;
import com.stickerbook.sticker.StickerKey;
import com.stickerbook.sticker.StickerTiers;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;

/** Renders the Bonuses tab: JSON-defined bonus sets across both pages with progress bars and pagination. */
final class BonusesTabRenderer {
    private static final int PER_SPREAD = 6;
    private int page = 0;

    void render(GuiGraphicsExtractor g, Font font, int x, int y, AlbumData album) {
        List<BonusSet> all = new ArrayList<>(BonusRegistry.all().values());
        StickerTiers tiers = StickerbookConfig.get().tiers();

        int totalPages = Math.max(1, (all.size() + PER_SPREAD - 1) / PER_SPREAD);
        page = Math.clamp(page, 0, totalPages - 1);
        int start = page * PER_SPREAD;
        int end = Math.min(all.size(), start + PER_SPREAD);

        for (int i = start; i < end; i++) {
            renderCard(g, font, all.get(i), album, tiers,
                    (i - start) < 3 ? x + LEFT_X : x + RIGHT_X,
                    y + 34 + ((i - start) % 3) * 44);
        }

        if (totalPages > 1) {
            int rx = x + RIGHT_X;
            bevel(g, rx + 42, y + 168, 22, 12, BTN_BG, PAPER_LT, SLOT_DK);
            g.text(font, "<<", rx + 47, y + 170, INK, false);
            bevel(g, rx + 70, y + 168, 22, 12, BTN_BG, PAPER_LT, SLOT_DK);
            g.text(font, ">>", rx + 75, y + 170, INK, false);
        }
    }

    boolean handleClick(double mx, double my, int x, int y) {
        int rx = x + RIGHT_X;
        if (hit(mx, my, rx + 42, y + 168, 22, 12)) { page = Math.max(0, page - 1); return true; }
        if (hit(mx, my, rx + 70, y + 168, 22, 12)) { page++; return true; }
        return false;
    }

    private static void renderCard(GuiGraphicsExtractor g, Font font, BonusSet bonus, AlbumData album,
                                   StickerTiers tiers, int px, int py) {
        List<StickerKey> req = bonus.requiredStickers(tiers);
        long have = req.stream().filter(album::has).count();
        boolean done = !req.isEmpty() && have == req.size();

        bevel(g, px, py, PAGE_W, 40, done ? PAPER_LT : PAPER_SHAD, done ? GOLD : SLOT_DK, done ? GOLD_DK : SLOT_LT);
        g.text(font, bonus.name() + (done ? " [ON]" : ""), px + 5, py + 4, done ? GOLD_DK : INK, false);
        g.text(font, truncate(perkSummary(bonus), 21), px + 5, py + 15, INK_MUTED, false);

        int barW = PAGE_W - 42;
        drawProgressBar(g, px + 5, py + 27, barW, 7, have, req.size(), done ? GOLD : GREEN);
        g.text(font, have + "/" + req.size(), px + barW + 9, py + 26, INK, false);
    }

    private static String perkSummary(BonusSet set) {
        List<String> parts = new ArrayList<>();
        for (BonusPerk p : set.perks()) {
            if (p instanceof BonusPerk.CreativeFlight) parts.add("Creative Flight");
            else if (p instanceof BonusPerk.MobEffectPerk e) parts.add(capitalize(e.effect().getPath().replace('_', ' ')));
            else if (p instanceof BonusPerk.DropBonus d) parts.add(String.format(Locale.ROOT, "+%.1f%% Drops", d.amount() * 100));
        }
        return String.join(", ", parts);
    }
}
