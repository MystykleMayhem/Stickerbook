package com.stickerbook.sticker;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.List;
import java.util.Optional;
import net.minecraft.resources.Identifier;

/**
 * Raw contents of one {@code data/<namespace>/sticker_sets/<path>.json} file.
 * Several files (and several packs) can contribute to the same set; see {@link StickerSetMerger}.
 */
public record StickerSetFile(
        Optional<Identifier> set,
        boolean replace,
        Optional<String> name,
        Optional<Boolean> shiny,
        List<Identifier> remove,
        List<StickerEntry> entries) {

    public static final Codec<StickerSetFile> CODEC = RecordCodecBuilder.create(i -> i.group(
            Identifier.CODEC.optionalFieldOf("set").forGetter(StickerSetFile::set),
            Codec.BOOL.optionalFieldOf("replace", false).forGetter(StickerSetFile::replace),
            Codec.STRING.optionalFieldOf("name").forGetter(StickerSetFile::name),
            Codec.BOOL.optionalFieldOf("shiny").forGetter(StickerSetFile::shiny),
            Identifier.CODEC.listOf().optionalFieldOf("remove", List.of()).forGetter(StickerSetFile::remove),
            StickerEntry.CODEC.listOf().optionalFieldOf("entries", List.of()).forGetter(StickerSetFile::entries)
    ).apply(i, StickerSetFile::new));
}
