package com.stickerbook.album;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.stickerbook.sticker.StickerKey;
import io.netty.buffer.ByteBuf;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.Identifier;

/**
 * Persistent album state stored on a {@code stickerbook:stickerbook} item stack.
 */
public record AlbumData(
        Set<StickerKey> collected,
        int duplicateCount,
        Optional<Identifier> activeSet,
        int lastPage) {

    public static final AlbumData EMPTY = new AlbumData(Set.of(), 0, Optional.empty(), 0);

    private static final Comparator<StickerKey> KEY_ORDER = Comparator
            .comparing((StickerKey k) -> k.set().toString())
            .thenComparing(k -> k.entry().toString())
            .thenComparing(StickerKey::variant)
            .thenComparing(StickerKey::baby)
            .thenComparing(StickerKey::shiny);

    private static final Codec<Set<StickerKey>> COLLECTED_CODEC = StickerKey.CODEC.listOf().xmap(
            list -> Set.copyOf(new LinkedHashSet<>(list)),
            set -> set.stream().sorted(KEY_ORDER).toList());

    public static final Codec<AlbumData> CODEC = RecordCodecBuilder.create(i -> i.group(
            COLLECTED_CODEC.optionalFieldOf("collected", Set.of()).forGetter(AlbumData::collected),
            Codec.intRange(0, Integer.MAX_VALUE).optionalFieldOf("duplicate_count", 0).forGetter(AlbumData::duplicateCount),
            Identifier.CODEC.optionalFieldOf("active_set").forGetter(AlbumData::activeSet),
            Codec.intRange(0, Integer.MAX_VALUE).optionalFieldOf("last_page", 0).forGetter(AlbumData::lastPage)
    ).apply(i, AlbumData::new));

    private static final StreamCodec<ByteBuf, Set<StickerKey>> COLLECTED_STREAM_CODEC =
            StickerKey.STREAM_CODEC.apply(ByteBufCodecs.list()).map(
                    list -> Set.copyOf(new LinkedHashSet<>(list)),
                    set -> new ArrayList<>(set));

    public static final StreamCodec<ByteBuf, AlbumData> STREAM_CODEC = StreamCodec.composite(
            COLLECTED_STREAM_CODEC, AlbumData::collected,
            ByteBufCodecs.VAR_INT, AlbumData::duplicateCount,
            ByteBufCodecs.optional(Identifier.STREAM_CODEC), AlbumData::activeSet,
            ByteBufCodecs.VAR_INT, AlbumData::lastPage,
            AlbumData::new);

    public AlbumData {
        collected = Set.copyOf(collected);
        duplicateCount = Math.max(0, duplicateCount);
        lastPage = Math.max(0, lastPage);
    }

    public boolean has(StickerKey key) {
        return collected.contains(key);
    }

    public AlbumData withCollected(StickerKey key) {
        if (collected.contains(key)) return this;
        Set<StickerKey> next = new LinkedHashSet<>(collected);
        next.add(key);
        return new AlbumData(next, duplicateCount, activeSet, lastPage);
    }

    public AlbumData withDuplicatesAdded(int amount) {
        if (amount <= 0) return this;
        long sum = (long) duplicateCount + amount;
        return new AlbumData(collected, (int) Math.min(Integer.MAX_VALUE, sum), activeSet, lastPage);
    }

    public AlbumData withDuplicatesSpent(int amount) {
        if (amount <= 0 || amount > duplicateCount) {
            throw new IllegalArgumentException("Cannot spend " + amount + " duplicates (have " + duplicateCount + ")");
        }
        return new AlbumData(collected, duplicateCount - amount, activeSet, lastPage);
    }

    public AlbumData withPage(Identifier set, int page) {
        return new AlbumData(collected, duplicateCount, Optional.of(set), Math.max(0, page));
    }
}
