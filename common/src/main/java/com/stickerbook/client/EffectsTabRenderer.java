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
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;

/**
 * Renders the Effects tab: clean cards showing each bonus set's name and progress bar,
 * with the full {@code "Grants the player ..."} perk description shown in a hover tooltip.
 */
final class EffectsTabRenderer {
    private static final int PER_SPREAD = 6;
    private int page = 0;

    void render(GuiGraphicsExtractor g, Font font, int x, int y, AlbumData album, int mouseX, int mouseY) {
        List<BonusSet> all = new ArrayList<>(BonusRegistry.all().values());
        StickerTiers tiers = StickerbookConfig.get().tiers();

        int totalPages = Math.max(1, (all.size() + PER_SPREAD - 1) / PER_SPREAD);
        page = Math.clamp(page, 0, totalPages - 1);
        int start = page * PER_SPREAD;
        int end = Math.min(all.size(), start + PER_SPREAD);

        for (int i = start; i < end; i++) {
            boolean leftPage = (i - start) < 3;
            int px = leftPage ? x + LEFT_X : x + RIGHT_X;
            int pw = leftPage ? LEFT_PAGE_W : RIGHT_PAGE_W;
            int py = y + 36 + ((i - start) % 3) * 44;
            renderCard(g, font, all.get(i), album, tiers, px, py, pw, mouseX, mouseY);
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
                                   StickerTiers tiers, int px, int py, int pw, int mouseX, int mouseY) {
        List<StickerKey> req = bonus.requiredStickers(tiers);
        long have = req.stream().filter(album::has).count();
        boolean done = !req.isEmpty() && have == req.size();

        bevel(g, px, py, pw, 36, done ? PAPER_LT : PAPER_SHAD, done ? GOLD : SLOT_DK, done ? GOLD_DK : SLOT_LT);
        g.text(font, bonus.name(), px + 6, py + 6, done ? GOLD_DK : INK, false);
        String count = have + "/" + req.size();
        g.text(font, count, px + pw - font.width(count) - 6, py + 6, done ? GOLD_DK : INK_MUTED, false);

        drawProgressBar(g, px + 6, py + 21, pw - 12, 8, have, req.size(), done ? GOLD : GREEN);

        if (hit(mouseX, mouseY, px, py, pw, 36)) {
            List<Component> lines = List.of(
                    Component.literal(bonus.name()).withStyle(done ? ChatFormatting.GOLD : ChatFormatting.WHITE),
                    Component.literal(grantsTooltip(bonus)).withStyle(ChatFormatting.GRAY));
            g.setComponentTooltipForNextFrame(font, lines, mouseX, mouseY);
        }
    }

    /** Formats a bonus set's perks as a clean "Grants the player ..." sentence. */
    static String grantsTooltip(BonusSet set) {
        List<String> parts = new ArrayList<>();
        for (BonusPerk p : set.perks()) {
            if (p instanceof BonusPerk.CreativeFlight) {
                parts.add("Flight");
            } else if (p instanceof BonusPerk.MobEffectPerk e) {
                parts.add(formatEffectName(e.effect().getPath()));
            } else if (p instanceof BonusPerk.DropBonus d) {
                double pct = d.amount() * 100.0;
                String num = (pct == Math.floor(pct))
                        ? String.format(Locale.ROOT, "%.0f", pct)
                        : String.format(Locale.ROOT, "%.1f", pct);
                parts.add("a +" + num + "% sticker drop increase");
            }
        }
        return "Grants the player " + joinEnglish(parts);
    }

    private static String formatEffectName(String path) {
        if (path.equals("dolphins_grace")) return "Dolphin's Grace";
        StringBuilder sb = new StringBuilder();
        for (String word : path.split("_")) {
            if (word.isEmpty()) continue;
            if (!sb.isEmpty()) sb.append(' ');
            sb.append(capitalize(word));
        }
        return sb.toString();
    }

    private static String joinEnglish(List<String> items) {
        if (items.isEmpty()) return "nothing";
        if (items.size() == 1) return items.get(0);
        if (items.size() == 2) return items.get(0) + " and " + items.get(1);
        return String.join(", ", items.subList(0, items.size() - 1)) + ", and " + items.get(items.size() - 1);
    }
}
