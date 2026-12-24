package com.stickerbook.bonus;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.stickerbook.album.AlbumData;
import com.stickerbook.sticker.StickerEntry;
import com.stickerbook.sticker.StickerKey;
import com.stickerbook.sticker.StickerRegistry;
import com.stickerbook.sticker.StickerSet;
import com.stickerbook.sticker.StickerTiers;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import net.minecraft.resources.Identifier;

/**
 * A JSON-defined collectible bonus set ({@code data/<ns>/sticker_bonuses/<id>.json}).
 * When a Stickerbook contains every required sticker of this bonus set, its {@link #perks} activate
 * while the player carries the Stickerbook (in inventory or a Curios/Trinkets/Accessories slot).
 */
public record BonusSet(
        Identifier id,
        String name,
        Optional<String> description,
        Identifier set,
        List<Identifier> entries,
        boolean requireVariants,
        boolean requireBabies,
        boolean requireShiny,
        List<BonusPerk> perks) {

    public static final Identifier DEFAULT_SET = Identifier.parse("stickerbook:vanilla_mobs");

    /** File-level codec (id comes from the JSON file path). */
    public record Definition(
            String name,
            Optional<String> description,
            Identifier set,
            List<Identifier> entries,
            boolean requireVariants,
            boolean requireBabies,
            boolean requireShiny,
            List<BonusPerk> perks) {

        public static final Codec<Definition> CODEC = RecordCodecBuilder.create(i -> i.group(
                Codec.STRING.fieldOf("name").forGetter(Definition::name),
                Codec.STRING.optionalFieldOf("description").forGetter(Definition::description),
                Identifier.CODEC.optionalFieldOf("set", DEFAULT_SET).forGetter(Definition::set),
                Identifier.CODEC.listOf().fieldOf("entries").forGetter(Definition::entries),
                Codec.BOOL.optionalFieldOf("require_variants", true).forGetter(Definition::requireVariants),
                Codec.BOOL.optionalFieldOf("require_babies", true).forGetter(Definition::requireBabies),
                Codec.BOOL.optionalFieldOf("require_shiny", false).forGetter(Definition::requireShiny),
                BonusPerk.CODEC.listOf().fieldOf("perks").forGetter(Definition::perks)
        ).apply(i, Definition::new));

        public BonusSet withId(Identifier id) {
            return new BonusSet(id, name, description, set, entries, requireVariants, requireBabies, requireShiny, perks);
        }
    }

    public BonusSet {
        entries = List.copyOf(entries);
        perks = List.copyOf(perks);
    }

    /**
     * Resolves the exact list of stickers required to complete this bonus set under the server's active tiers.
     * Respects both the server's tiers (never requires disabled tiers) and this bonus set's flags.
     */
    public List<StickerKey> requiredStickers(StickerTiers serverTiers) {
        Optional<StickerSet> stickerSet = StickerRegistry.set(set);
        if (stickerSet.isEmpty()) return List.of();
        StickerTiers effective = new StickerTiers(
                serverTiers.variants() && requireVariants,
                serverTiers.babies() && requireBabies,
                serverTiers.shiny() && requireShiny);

        List<StickerKey> required = new ArrayList<>();
        for (Identifier entryId : entries) {
            Optional<StickerEntry> entry = stickerSet.get().entry(entryId);
            if (entry.isEmpty()) continue;
            required.addAll(stickerSet.get().stickers(entry.get(), effective));
        }
        return required;
    }

    /** True when the bonus set has at least one required sticker and the album contains all of them. */
    public boolean isCompletedBy(AlbumData album, StickerTiers serverTiers) {
        List<StickerKey> required = requiredStickers(serverTiers);
        if (required.isEmpty()) return false;
        for (StickerKey key : required) {
            if (!album.has(key)) return false;
        }
        return true;
    }
}
