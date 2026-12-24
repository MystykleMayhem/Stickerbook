package com.stickerbook.album;

import com.stickerbook.config.StickerbookConfig;
import com.stickerbook.sticker.StickerTiers;

/**
 * Client-side cache of the local player's synced {@link AlbumData} and the server's active
 * economy/tier settings (so SMP clients always display the server's real values).
 */
public final class ClientAlbumCache {
    private static volatile AlbumData album = AlbumData.EMPTY;
    private static volatile int duplicatesPerVoucher = -1;
    private static volatile StickerTiers serverTiers = null;

    private ClientAlbumCache() {}

    public static AlbumData getAlbum() {
        return album;
    }

    public static void setAlbum(AlbumData next) {
        album = next == null ? AlbumData.EMPTY : next;
    }

    public static void setServerConfig(int dupesPerVoucher, StickerTiers tiers) {
        duplicatesPerVoucher = Math.max(1, dupesPerVoucher);
        serverTiers = tiers;
    }

    /** Effective voucher cost (prefers synced server value, falls back to local config). */
    public static int duplicatesPerVoucher() {
        return duplicatesPerVoucher > 0 ? duplicatesPerVoucher : StickerbookConfig.get().duplicatesPerVoucher;
    }

    /** Effective sticker tiers (prefers synced server value, falls back to local config). */
    public static StickerTiers tiers() {
        return serverTiers != null ? serverTiers : StickerbookConfig.get().tiers();
    }

    /** Resets synced state when leaving a world/server. */
    public static void clear() {
        album = AlbumData.EMPTY;
        duplicatesPerVoucher = -1;
        serverTiers = null;
    }
}
