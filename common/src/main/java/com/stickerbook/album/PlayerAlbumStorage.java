package com.stickerbook.album;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.stickerbook.Stickerbook;
import com.stickerbook.network.ModNetwork;
import com.stickerbook.registry.ModComponents;
import com.stickerbook.sticker.StickerKey;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.UUIDUtil;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;

/**
 * World-level persistent storage for per-player Stickerbook progress ({@link AlbumData}) and
 * 50-kill pity counters, keyed by player UUID. Survives deaths, lost books, and server restarts.
 */
public final class PlayerAlbumStorage extends SavedData {
    private static final Identifier STORAGE_ID =
            Identifier.fromNamespaceAndPath(Stickerbook.MOD_ID, "player_albums");

    /** Persistent per-player record combining album progress and dry-kill pity count. */
    public record PlayerRecord(AlbumData album, int pityKills) {
        public static final PlayerRecord EMPTY = new PlayerRecord(AlbumData.EMPTY, 0);

        public static final Codec<PlayerRecord> CODEC = RecordCodecBuilder.create(i -> i.group(
                AlbumData.CODEC.optionalFieldOf("album", AlbumData.EMPTY).forGetter(PlayerRecord::album),
                Codec.intRange(0, Integer.MAX_VALUE).optionalFieldOf("pity_kills", 0).forGetter(PlayerRecord::pityKills)
        ).apply(i, PlayerRecord::new));
    }

    private static final Codec<PlayerAlbumStorage> CODEC = RecordCodecBuilder.create(i -> i.group(
            Codec.unboundedMap(UUIDUtil.STRING_CODEC, PlayerRecord.CODEC)
                    .optionalFieldOf("players", Map.of())
                    .forGetter(s -> s.records)
    ).apply(i, PlayerAlbumStorage::new));

    private static final SavedDataType<PlayerAlbumStorage> TYPE =
            new SavedDataType<>(STORAGE_ID, PlayerAlbumStorage::new, CODEC, null);

    private final Map<UUID, PlayerRecord> records;

    public PlayerAlbumStorage() {
        this.records = new HashMap<>();
    }

    private PlayerAlbumStorage(Map<UUID, PlayerRecord> loaded) {
        this.records = new HashMap<>(loaded);
    }

    /** Returns the overworld's persistent {@link PlayerAlbumStorage} instance. */
    public static PlayerAlbumStorage get(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(TYPE);
    }

    public static AlbumData getAlbum(ServerPlayer player) {
        return get(player.level().getServer()).records
                .getOrDefault(player.getUUID(), PlayerRecord.EMPTY)
                .album();
    }

    /** Saves updated album data for the player, marks world storage dirty, and syncs to their client. */
    public static void setAlbum(ServerPlayer player, AlbumData album) {
        PlayerAlbumStorage storage = get(player.level().getServer());
        PlayerRecord current = storage.records.getOrDefault(player.getUUID(), PlayerRecord.EMPTY);
        storage.records.put(player.getUUID(), new PlayerRecord(album, current.pityKills()));
        storage.setDirty();
        ModNetwork.syncAlbumToPlayer(player, album);
    }

    /** Records a valid kill that dropped no natural sticker; returns true and resets on reaching threshold. */
    public boolean recordDryKill(UUID playerId, int threshold) {
        if (threshold <= 0) return false;
        PlayerRecord current = records.getOrDefault(playerId, PlayerRecord.EMPTY);
        int next = current.pityKills() + 1;
        boolean triggered = next >= threshold;
        records.put(playerId, new PlayerRecord(current.album(), triggered ? 0 : next));
        setDirty();
        return triggered;
    }

    /** Records a valid kill that dropped no natural sticker; returns true and resets on reaching threshold. */
    public static boolean recordDryKill(ServerPlayer player, int threshold) {
        return get(player.level().getServer()).recordDryKill(player.getUUID(), threshold);
    }

    /** Resets the player's dry-kill pity counter after a natural sticker drop. */
    public void resetPity(UUID playerId) {
        PlayerRecord current = records.getOrDefault(playerId, PlayerRecord.EMPTY);
        if (current.pityKills() != 0) {
            records.put(playerId, new PlayerRecord(current.album(), 0));
            setDirty();
        }
    }

    /** Resets the player's dry-kill pity counter after a natural sticker drop. */
    public static void resetPity(ServerPlayer player) {
        get(player.level().getServer()).resetPity(player.getUUID());
    }

    public int killsSinceDrop(UUID playerId) {
        return records.getOrDefault(playerId, PlayerRecord.EMPTY).pityKills();
    }

    public static int killsSinceDrop(ServerPlayer player) {
        return get(player.level().getServer()).killsSinceDrop(player.getUUID());
    }

    /** Resets all Stickerbook progress and pity kills for the given player (admin command). */
    public static void resetPlayer(ServerPlayer player) {
        PlayerAlbumStorage storage = get(player.level().getServer());
        storage.records.remove(player.getUUID());
        storage.setDirty();
        ModNetwork.syncAlbumToPlayer(player, AlbumData.EMPTY);
    }

    /**
     * One-time migration for legacy 0.1.4 books that stored {@code stickerbook:album_data} on the item:
     * merges any collected stickers & dupes into the player's account and strips the component from the book.
     */
    public static void migrateLegacyBook(ServerPlayer player, ItemStack book) {
        AlbumData legacy = book.get(ModComponents.ALBUM_DATA.get());
        if (legacy == null) return;
        book.remove(ModComponents.ALBUM_DATA.get());
        if (legacy.collected().isEmpty() && legacy.duplicateCount() == 0) return;

        AlbumData current = getAlbum(player);
        Set<StickerKey> merged = new LinkedHashSet<>(current.collected());
        merged.addAll(legacy.collected());
        AlbumData next = new AlbumData(merged, current.duplicateCount(), current.activeSet(), current.lastPage())
                .withDuplicatesAdded(legacy.duplicateCount());
        setAlbum(player, next);
    }
}
