package com.stickerbook.network;

import com.google.gson.JsonParser;
import com.mojang.serialization.JsonOps;
import com.stickerbook.Stickerbook;
import com.stickerbook.album.AlbumData;
import com.stickerbook.album.ClientAlbumCache;
import com.stickerbook.album.PlayerAlbumStorage;
import com.stickerbook.album.StickerbookFinder;
import com.stickerbook.bonus.BonusRegistry;
import com.stickerbook.bonus.BonusSet;
import com.stickerbook.config.StickerbookConfig;
import com.stickerbook.menu.StickerbookMenu;
import com.stickerbook.platform.PlatformServices;
import com.stickerbook.sticker.StickerRegistry;
import com.stickerbook.sticker.StickerSetFile;
import com.stickerbook.sticker.StickerSetMerger;
import com.stickerbook.sticker.StickerTiers;
import io.netty.buffer.ByteBuf;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

/** Common packet definitions and handlers for C2S album actions and S2C registry/album sync. */
public final class ModNetwork {
    private static volatile MinecraftServer activeServer;
    private static volatile Runnable onDataSynced;

    private ModNetwork() {}

    /** Optional hook invoked on the client thread after server sticker/bonus data finishes syncing. */
    public static void setOnDataSynced(Runnable callback) {
        onDataSynced = callback;
    }

    public enum ActionType {
        DEPOSIT_ALL_DUPES,
        MINT_VOUCHER,
        SET_PAGE,
        OPEN_CARRIED_BOOK
    }

    /** Client -> Server action inside an open {@link StickerbookMenu} (or opening a carried book). */
    public record AlbumActionPayload(int actionOrdinal, int arg, String setId) implements CustomPacketPayload {
        public static final Type<AlbumActionPayload> TYPE =
                new Type<>(Identifier.fromNamespaceAndPath(Stickerbook.MOD_ID, "album_action"));

        public static final StreamCodec<ByteBuf, AlbumActionPayload> STREAM_CODEC = StreamCodec.composite(
                ByteBufCodecs.VAR_INT, AlbumActionPayload::actionOrdinal,
                ByteBufCodecs.VAR_INT, AlbumActionPayload::arg,
                ByteBufCodecs.STRING_UTF8, AlbumActionPayload::setId,
                AlbumActionPayload::new);

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    /** Server -> Client sync of merged sticker sets, bonus sets, and display-relevant server config. */
    public record SyncDataPayload(
            Map<String, String> stickerSetsJson,
            Map<String, String> bonusSetsJson,
            int duplicatesPerVoucher,
            boolean includeVariants,
            boolean includeBabies,
            boolean includeShiny) implements CustomPacketPayload {

        public static final Type<SyncDataPayload> TYPE =
                new Type<>(Identifier.fromNamespaceAndPath(Stickerbook.MOD_ID, "sync_data"));

        private static final StreamCodec<ByteBuf, Map<String, String>> MAP_CODEC =
                ByteBufCodecs.map(LinkedHashMap::new, ByteBufCodecs.STRING_UTF8, ByteBufCodecs.STRING_UTF8);

        public static final StreamCodec<ByteBuf, SyncDataPayload> STREAM_CODEC = StreamCodec.composite(
                MAP_CODEC, SyncDataPayload::stickerSetsJson,
                MAP_CODEC, SyncDataPayload::bonusSetsJson,
                ByteBufCodecs.VAR_INT, SyncDataPayload::duplicatesPerVoucher,
                ByteBufCodecs.BOOL, SyncDataPayload::includeVariants,
                ByteBufCodecs.BOOL, SyncDataPayload::includeBabies,
                ByteBufCodecs.BOOL, SyncDataPayload::includeShiny,
                SyncDataPayload::new);

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    /** Server -> Client sync of the receiving player's own persistent {@link AlbumData}. */
    public record SyncAlbumPayload(AlbumData album) implements CustomPacketPayload {
        public static final Type<SyncAlbumPayload> TYPE =
                new Type<>(Identifier.fromNamespaceAndPath(Stickerbook.MOD_ID, "sync_album"));

        public static final StreamCodec<ByteBuf, SyncAlbumPayload> STREAM_CODEC = StreamCodec.composite(
                AlbumData.STREAM_CODEC, SyncAlbumPayload::album,
                SyncAlbumPayload::new);

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    public static void setActiveServer(MinecraftServer server) {
        activeServer = server;
    }

    /** Broadcasts updated sets & config to all online players after a live {@code /reload}. */
    public static void syncAllOnlinePlayers() {
        MinecraftServer server = activeServer;
        if (server == null) return;
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            syncDataToPlayer(player);
        }
    }

    /** Server-side handler for {@link AlbumActionPayload}. */
    public static void handleAlbumAction(ServerPlayer player, AlbumActionPayload payload) {
        ActionType[] values = ActionType.values();
        if (payload.actionOrdinal() < 0 || payload.actionOrdinal() >= values.length) return;
        ActionType action = values[payload.actionOrdinal()];

        if (action == ActionType.OPEN_CARRIED_BOOK) {
            if (StickerbookFinder.hasCarriedBook(player)) {
                StickerbookMenu.openFor(player, StickerbookMenu.SOURCE_CARRIED);
            }
            return;
        }
        if (!(player.containerMenu instanceof StickerbookMenu menu)) return;
        switch (action) {
            case DEPOSIT_ALL_DUPES -> menu.depositAllDuplicates(player);
            case MINT_VOUCHER -> menu.mintVoucher(player, payload.arg());
            case SET_PAGE -> {
                Identifier set = payload.setId().isEmpty() ? null : Identifier.tryParse(payload.setId());
                if (set != null) menu.setPage(set, payload.arg());
            }
            default -> {}
        }
    }

    /** Client-side handler for {@link SyncDataPayload}. */
    public static void handleSyncData(SyncDataPayload payload) {
        List<StickerSetMerger.Source> sources = new ArrayList<>();
        payload.stickerSetsJson().forEach((idStr, json) -> {
            Identifier id = Identifier.tryParse(idStr);
            if (id == null) return;
            StickerSetFile.CODEC.parse(JsonOps.INSTANCE, JsonParser.parseString(json))
                    .result()
                    .ifPresent(f -> sources.add(new StickerSetMerger.Source(id, f)));
        });
        if (!sources.isEmpty()) {
            StickerRegistry.replace(StickerSetMerger.merge(sources));
        }

        Map<Identifier, BonusSet> bonuses = new LinkedHashMap<>();
        payload.bonusSetsJson().forEach((idStr, json) -> {
            Identifier id = Identifier.tryParse(idStr);
            if (id == null) return;
            BonusSet.Definition.CODEC.parse(JsonOps.INSTANCE, JsonParser.parseString(json))
                    .result()
                    .ifPresent(def -> bonuses.put(id, def.withId(id)));
        });
        BonusRegistry.replace(bonuses);

        ClientAlbumCache.setServerConfig(
                payload.duplicatesPerVoucher(),
                new StickerTiers(payload.includeVariants(), payload.includeBabies(), payload.includeShiny()));

        Runnable hook = onDataSynced;
        if (hook != null) hook.run();
    }

    /** Client-side handler for {@link SyncAlbumPayload}. */
    public static void handleSyncAlbum(SyncAlbumPayload payload) {
        ClientAlbumCache.setAlbum(payload.album());
    }

    /** Sends sets, bonuses, config, and the player's own album to a joining player. */
    public static void syncAllToPlayer(ServerPlayer player) {
        syncDataToPlayer(player);
        syncAlbumToPlayer(player, PlayerAlbumStorage.getAlbum(player));
    }

    public static void syncDataToPlayer(ServerPlayer player) {
        Map<String, String> setJson = new LinkedHashMap<>();
        StickerRegistry.sets().forEach((id, set) -> {
            StickerSetFile file = new StickerSetFile(
                    Optional.of(id), true, Optional.of(set.name()),
                    Optional.of(set.shiny()), List.of(), set.entries());
            StickerSetFile.CODEC.encodeStart(JsonOps.INSTANCE, file)
                    .result()
                    .ifPresent(el -> setJson.put(id.toString(), el.toString()));
        });
        Map<String, String> bonusJson = new LinkedHashMap<>();
        BonusRegistry.all().forEach((id, b) -> {
            BonusSet.Definition def = new BonusSet.Definition(
                    b.name(), b.description(), b.set(), b.entries(),
                    b.requireVariants(), b.requireBabies(), b.requireShiny(), b.perks());
            BonusSet.Definition.CODEC.encodeStart(JsonOps.INSTANCE, def)
                    .result()
                    .ifPresent(el -> bonusJson.put(id.toString(), el.toString()));
        });
        StickerbookConfig cfg = StickerbookConfig.get();
        PlatformServices.INSTANCE.sendToPlayer(player, new SyncDataPayload(
                setJson, bonusJson, cfg.duplicatesPerVoucher,
                cfg.includeVariants, cfg.includeBabies, cfg.includeShiny));
    }

    public static void syncAlbumToPlayer(ServerPlayer player, AlbumData album) {
        PlatformServices.INSTANCE.sendToPlayer(player, new SyncAlbumPayload(album));
    }

    public static void sendDepositAllDupes() {
        PlatformServices.INSTANCE.sendToServer(new AlbumActionPayload(ActionType.DEPOSIT_ALL_DUPES.ordinal(), 0, ""));
    }

    public static void sendMintVoucher(int voucherIndex) {
        PlatformServices.INSTANCE.sendToServer(new AlbumActionPayload(ActionType.MINT_VOUCHER.ordinal(), voucherIndex, ""));
    }

    public static void sendSetPage(Identifier setId, int page) {
        PlatformServices.INSTANCE.sendToServer(new AlbumActionPayload(ActionType.SET_PAGE.ordinal(), page, setId.toString()));
    }

    public static void sendOpenCarriedBook() {
        PlatformServices.INSTANCE.sendToServer(new AlbumActionPayload(ActionType.OPEN_CARRIED_BOOK.ordinal(), 0, ""));
    }
}
