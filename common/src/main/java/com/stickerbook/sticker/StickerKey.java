package com.stickerbook.sticker;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.Identifier;

/**
 * Uniquely identifies one collectible sticker: set + entry + variant + baby + shiny.
 * This is what a sticker item stack and an album slot store.
 */
public record StickerKey(Identifier set, Identifier entry, String variant, boolean baby, boolean shiny) {

    public static final Codec<StickerKey> CODEC = RecordCodecBuilder.create(i -> i.group(
            Identifier.CODEC.fieldOf("set").forGetter(StickerKey::set),
            Identifier.CODEC.fieldOf("entry").forGetter(StickerKey::entry),
            StickerVariant.ID_CODEC.optionalFieldOf("variant", "default").forGetter(StickerKey::variant),
            Codec.BOOL.optionalFieldOf("baby", false).forGetter(StickerKey::baby),
            Codec.BOOL.optionalFieldOf("shiny", false).forGetter(StickerKey::shiny)
    ).apply(i, StickerKey::new));

    public static final StreamCodec<ByteBuf, StickerKey> STREAM_CODEC = StreamCodec.composite(
            Identifier.STREAM_CODEC, StickerKey::set,
            Identifier.STREAM_CODEC, StickerKey::entry,
            ByteBufCodecs.STRING_UTF8, StickerKey::variant,
            ByteBufCodecs.BOOL, StickerKey::baby,
            ByteBufCodecs.BOOL, StickerKey::shiny,
            StickerKey::new);

    public StickerKey asShiny() {
        return new StickerKey(set, entry, variant, baby, true);
    }

    @Override
    public String toString() {
        return set + "/" + entry + "/" + variant + (baby ? "/baby" : "") + (shiny ? "/shiny" : "");
    }
}
