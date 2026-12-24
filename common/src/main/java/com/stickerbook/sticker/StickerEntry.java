package com.stickerbook.sticker;

import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.TagParser;
import net.minecraft.resources.Identifier;

/**
 * A collectible "species" in a sticker set — usually one mob.
 */
public record StickerEntry(
        Identifier id,
        Optional<Identifier> entity,
        Optional<String> name,
        Optional<String> nameKey,
        String category,
        int weight,
        boolean baby,
        Optional<Boolean> shiny,
        Optional<String> nbt,
        List<StickerVariant> variants,
        Optional<Double> dropChance) {

    public static final int DEFAULT_WEIGHT = 100;

    private static final Codec<List<StickerVariant>> VARIANTS_CODEC =
            StickerVariant.CODEC.listOf().validate(StickerEntry::checkUniqueVariants);

    public static final Codec<StickerEntry> CODEC = RecordCodecBuilder.create(i -> i.group(
            Identifier.CODEC.fieldOf("id").forGetter(StickerEntry::id),
            Identifier.CODEC.optionalFieldOf("entity").forGetter(StickerEntry::entity),
            Codec.STRING.optionalFieldOf("name").forGetter(StickerEntry::name),
            Codec.STRING.optionalFieldOf("name_key").forGetter(StickerEntry::nameKey),
            Codec.STRING.optionalFieldOf("category", "misc").forGetter(StickerEntry::category),
            Codec.intRange(0, 1_000_000).optionalFieldOf("weight", DEFAULT_WEIGHT).forGetter(StickerEntry::weight),
            Codec.BOOL.optionalFieldOf("baby", false).forGetter(StickerEntry::baby),
            Codec.BOOL.optionalFieldOf("shiny").forGetter(StickerEntry::shiny),
            Codec.STRING.optionalFieldOf("nbt").forGetter(StickerEntry::nbt),
            VARIANTS_CODEC.optionalFieldOf("variants", List.of()).forGetter(StickerEntry::variants),
            Codec.doubleRange(0, 1).optionalFieldOf("drop_chance").forGetter(StickerEntry::dropChance)
    ).apply(i, StickerEntry::new));

    public Identifier entityId() {
        return entity.orElse(id);
    }

    /** Declared variants, or the single implicit {@link StickerVariant#DEFAULT}. */
    public List<StickerVariant> variantsOrDefault() {
        return variants.isEmpty() ? List.of(StickerVariant.DEFAULT) : variants;
    }

    public Optional<StickerVariant> variant(String variantId) {
        return variantsOrDefault().stream().filter(v -> v.id().equals(variantId)).findFirst();
    }

    /**
     * Parses and merges this entry's base SNBT with the given variant's SNBT.
     * Returns {@code null} if either SNBT string is malformed.
     */
    public CompoundTag buildNbt(StickerVariant variant) {
        try {
            CompoundTag tag = nbt.isPresent() ? TagParser.parseCompoundFully(nbt.get()) : new CompoundTag();
            if (variant.nbt().isPresent()) {
                tag.merge(TagParser.parseCompoundFully(variant.nbt().get()));
            }
            return tag;
        } catch (CommandSyntaxException e) {
            return null;
        }
    }

    private static DataResult<List<StickerVariant>> checkUniqueVariants(List<StickerVariant> list) {
        Set<String> seen = new HashSet<>();
        for (StickerVariant v : list) {
            if (!seen.add(v.id())) {
                return DataResult.error(() -> "Duplicate variant id '" + v.id() + "'");
            }
        }
        return DataResult.success(list);
    }
}
