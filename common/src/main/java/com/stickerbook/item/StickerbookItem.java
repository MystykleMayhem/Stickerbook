package com.stickerbook.item;

import com.stickerbook.album.AlbumData;
import com.stickerbook.bonus.BonusRegistry;
import com.stickerbook.bonus.BonusSet;
import com.stickerbook.config.StickerbookConfig;
import com.stickerbook.menu.StickerbookMenu;
import com.stickerbook.registry.ModComponents;
import com.stickerbook.sticker.StickerRegistry;
import com.stickerbook.sticker.StickerTiers;
import java.util.List;
import java.util.function.Consumer;
import java.util.stream.Collectors;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.level.Level;

/** The Stickerbook album item; holds collected stickers, duplicate pool, and active set bonuses. */
public class StickerbookItem extends Item {
    public StickerbookItem(Properties properties) {
        super(properties);
    }

    public static AlbumData getAlbum(ItemStack stack) {
        return stack.getOrDefault(ModComponents.ALBUM_DATA.get(), AlbumData.EMPTY);
    }

    public static void setAlbum(ItemStack stack, AlbumData data) {
        stack.set(ModComponents.ALBUM_DATA.get(), data);
    }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        if (!level.isClientSide() && player instanceof ServerPlayer serverPlayer) {
            int source = hand == InteractionHand.MAIN_HAND ? StickerbookMenu.SOURCE_MAIN_HAND : StickerbookMenu.SOURCE_OFF_HAND;
            StickerbookMenu.openFor(serverPlayer, source);
        }
        return InteractionResult.SUCCESS;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display,
                                Consumer<Component> tooltip, TooltipFlag flag) {
        AlbumData album = getAlbum(stack);
        StickerTiers tiers = StickerbookConfig.get().tiers();
        int total = StickerRegistry.allStickers(tiers).size();

        tooltip.accept(Component.translatable("tooltip.stickerbook.collected", album.collected().size(), total)
                .withStyle(ChatFormatting.GRAY));
        tooltip.accept(Component.translatable("tooltip.stickerbook.duplicates", album.duplicateCount())
                .withStyle(ChatFormatting.GRAY));
        tooltip.accept(Component.translatable("tooltip.stickerbook.hotkey",
                Component.keybind("key.stickerbook.open").withStyle(ChatFormatting.WHITE))
                .withStyle(ChatFormatting.GRAY));

        List<BonusSet> active = BonusRegistry.completedBy(album, tiers);
        if (!active.isEmpty()) {
            String names = active.stream().map(BonusSet::name).collect(Collectors.joining(", "));
            tooltip.accept(Component.translatable("tooltip.stickerbook.bonuses", names)
                    .withStyle(ChatFormatting.GOLD));
        }
    }
}
