package com.stickerbook.sticker;

/**
 * Which kinds of sticker a server generates. Will be driven by stickerbook-common.toml.
 *
 * @param variants include every visual variant (otherwise only the first per entry)
 * @param babies   include baby stickers for entries that declare {@code "baby": true}
 * @param shiny    include a shiny copy of every sticker (sets/entries may opt out)
 */
public record StickerTiers(boolean variants, boolean babies, boolean shiny) {
    public static final StickerTiers ALL = new StickerTiers(true, true, true);
    public static final StickerTiers BASE = new StickerTiers(false, false, false);
}
