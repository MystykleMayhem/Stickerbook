package com.stickerbook.sticker;

import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.Optional;
import java.util.regex.Pattern;

/**
 * One visual variant of a sticker entry (e.g. a cat coat or sheep colour).
 *
 * @param id      lowercase id unique within its entry, e.g. {@code "tabby"}
 * @param name    optional literal display name
 * @param nameKey optional translation key (takes priority over {@code name})
 * @param nbt     optional SNBT applied to the rendered entity, merged over the entry's base NBT
 */
public record StickerVariant(String id, Optional<String> name, Optional<String> nameKey, Optional<String> nbt) {
    private static final Pattern ID_PATTERN = Pattern.compile("[a-z0-9_]+");

    public static final Codec<String> ID_CODEC = Codec.STRING.validate(s -> ID_PATTERN.matcher(s).matches()
            ? DataResult.success(s)
            : DataResult.error(() -> "Invalid variant id '" + s + "' (allowed: a-z 0-9 _)"));

    public static final Codec<StickerVariant> CODEC = RecordCodecBuilder.create(i -> i.group(
            ID_CODEC.fieldOf("id").forGetter(StickerVariant::id),
            Codec.STRING.optionalFieldOf("name").forGetter(StickerVariant::name),
            Codec.STRING.optionalFieldOf("name_key").forGetter(StickerVariant::nameKey),
            Codec.STRING.optionalFieldOf("nbt").forGetter(StickerVariant::nbt)
    ).apply(i, StickerVariant::new));

    /** Implicit single variant used when an entry declares none. */
    public static final StickerVariant DEFAULT =
            new StickerVariant("default", Optional.empty(), Optional.empty(), Optional.empty());

    public boolean isDefault() {
        return this == DEFAULT;
    }
}
