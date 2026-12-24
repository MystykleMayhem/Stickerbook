package com.stickerbook.item;

import com.stickerbook.album.AlbumData;
import com.stickerbook.album.ClientAlbumCache;
import com.stickerbook.album.PlayerAlbumStorage;
import com.stickerbook.bonus.BonusRegistry;
import com.stickerbook.bonus.BonusSet;
import com.stickerbook.menu.StickerbookMenu;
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

/**
 * The Stickerbook item: acts as a personal viewer/key to the player's own persistent album progress.
 * Carrying or equipping a Stickerbook activates the player's unlocked set effects.
 */
public class StickerbookItem extends Item {
    public StickerbookItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        if (!level.isClientSide() && player instanceof ServerPlayer serverPlayer) {
            PlayerAlbumStorage.migrateLegacyBook(serverPlayer, player.getItemInHand(hand));
            int source = hand == InteractionHand.MAIN_HAND ? StickerbookMenu.SOURCE_MAIN_HAND : StickerbookMenu.SOURCE_OFF_HAND;
            StickerbookMenu.openFor(serverPlayer, source);
        }
        return InteractionResult.SUCCESS;
    }

    @Override
    @SuppressWarnings("deprecation") // Dynamic client-cache & keybind tooltip; MC 26.3 still invokes appendHoverText
    public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display,
                                Consumer<Component> tooltip, TooltipFlag flag) {
        AlbumData album = ClientAlbumCache.getAlbum();
        StickerTiers tiers = ClientAlbumCache.tiers();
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
