package com.stickerbook.sticker;

import java.util.Locale;
import java.util.Optional;
import java.util.function.Consumer;
import net.minecraft.ChatFormatting;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;

/**
 * Display text for stickers. Works even when the client has no sticker-set data (falls back to the
 * entity's own name and a prettified variant id).
 */
public final class StickerText {
    private StickerText() {}

    /** e.g. "Shiny Baby Cat (Tabby) Sticker". */
    public static Component itemName(StickerKey key) {
        Component name = speciesName(key);
        Optional<Component> variant = variantName(key);
        if (variant.isPresent()) name = Component.translatable("sticker.stickerbook.variant", name, variant.get());
        if (key.baby()) name = Component.translatable("sticker.stickerbook.baby", name);
        if (key.shiny()) name = Component.translatable("sticker.stickerbook.shiny", name);
        MutableComponent full = Component.translatable("item.stickerbook.sticker.named", name);
        return key.shiny() ? full.withStyle(ChatFormatting.GOLD) : full;
    }

    public static void tooltip(StickerKey key, Consumer<Component> out, boolean advanced) {
        Optional<StickerSet> set = StickerRegistry.set(key.set());
        Optional<StickerEntry> entry = StickerRegistry.entry(key);
        set.ifPresent(s -> out.accept(Component.literal(s.name()).withStyle(ChatFormatting.BLUE)));
        if (set.isPresent() && entry.isPresent()) {
            int number = set.get().number(key.entry());
            out.accept(Component.translatable("tooltip.stickerbook.number",
                    String.format(Locale.ROOT, "%03d", number), pretty(entry.get().category()))
                    .withStyle(ChatFormatting.GRAY));
        }
        if (key.shiny()) out.accept(Component.translatable("tooltip.stickerbook.shiny").withStyle(ChatFormatting.GOLD));
        if (advanced) out.accept(Component.literal(key.toString()).withStyle(ChatFormatting.DARK_GRAY));
    }

    public static Component speciesName(StickerKey key) {
        Optional<StickerEntry> entry = StickerRegistry.entry(key);
        if (entry.isPresent()) {
            StickerEntry e = entry.get();
            if (e.nameKey().isPresent()) return Component.translatable(e.nameKey().get());
            if (e.name().isPresent()) return Component.literal(e.name().get());
            return BuiltInRegistries.ENTITY_TYPE.getOptional(e.entityId())
                    .map(t -> (Component) t.getDescription())
                    .orElse(Component.literal(e.id().toString()));
        }
        return BuiltInRegistries.ENTITY_TYPE.getOptional(key.entry())
                .map(t -> (Component) t.getDescription())
                .orElse(Component.literal(pretty(key.entry().getPath())));
    }

    public static Optional<Component> variantName(StickerKey key) {
        if (key.variant().equals(StickerVariant.DEFAULT.id())) return Optional.empty();
        Optional<StickerVariant> variant = StickerRegistry.entry(key).flatMap(e -> e.variant(key.variant()));
        if (variant.isPresent()) {
            StickerVariant v = variant.get();
            if (v.nameKey().isPresent()) return Optional.of(Component.translatable(v.nameKey().get()));
            if (v.name().isPresent()) return Optional.of(Component.literal(v.name().get()));
        }
        return Optional.of(Component.literal(pretty(key.variant())));
    }

    static String pretty(String id) {
        StringBuilder sb = new StringBuilder();
        for (String part : id.split("_")) {
            if (part.isEmpty()) continue;
            if (!sb.isEmpty()) sb.append(' ');
            sb.append(Character.toUpperCase(part.charAt(0))).append(part.substring(1));
        }
        return sb.toString();
    }
}
