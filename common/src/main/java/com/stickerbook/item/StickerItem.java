package com.stickerbook.item;

import com.stickerbook.registry.ModComponents;
import com.stickerbook.sticker.StickerKey;
import com.stickerbook.sticker.StickerText;
import java.util.function.Consumer;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;

/** The single sticker item; which sticker it is lives in the {@code stickerbook:sticker} component. */
public class StickerItem extends Item {
    public StickerItem(Properties properties) {
        super(properties);
    }

    public static ItemStack create(StickerKey key) {
        ItemStack stack = new ItemStack(com.stickerbook.registry.ModItems.STICKER.get());
        stack.set(ModComponents.STICKER.get(), key);
        return stack;
    }

    @Override
    public Component getName(ItemStack stack) {
        StickerKey key = stack.get(ModComponents.STICKER.get());
        return key == null ? super.getName(stack) : StickerText.itemName(key);
    }

    @Override
    public boolean isFoil(ItemStack stack) {
        StickerKey key = stack.get(ModComponents.STICKER.get());
        return key != null && key.shiny();
    }

    @Override
    @SuppressWarnings("deprecation") // Handles both blank (component-less) and populated sticker tooltips
    public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display,
                                Consumer<Component> tooltip, TooltipFlag flag) {
        StickerKey key = stack.get(ModComponents.STICKER.get());
        if (key == null) {
            tooltip.accept(Component.translatable("tooltip.stickerbook.blank").withStyle(ChatFormatting.GRAY));
            return;
        }
        StickerText.tooltip(key, tooltip, flag.isAdvanced());
    }
}
