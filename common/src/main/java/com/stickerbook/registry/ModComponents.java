package com.stickerbook.registry;

import com.stickerbook.album.AlbumData;
import com.stickerbook.platform.PlatformServices;
import com.stickerbook.sticker.StickerKey;
import java.util.function.Supplier;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.Registries;

/** Registers custom item data components shared across loaders. */
public final class ModComponents {
    /** Which sticker a {@code stickerbook:sticker} stack represents. */
    public static final Supplier<DataComponentType<StickerKey>> STICKER =
            PlatformServices.INSTANCE.register(Registries.DATA_COMPONENT_TYPE, "sticker",
                    () -> DataComponentType.<StickerKey>builder()
                            .persistent(StickerKey.CODEC)
                            .networkSynchronized(StickerKey.STREAM_CODEC)
                            .cacheEncoding()
                            .build());

    /** Collected stickers, duplicate pool, and page bookmark on a {@code stickerbook:stickerbook} stack. */
    public static final Supplier<DataComponentType<AlbumData>> ALBUM_DATA =
            PlatformServices.INSTANCE.register(Registries.DATA_COMPONENT_TYPE, "album_data",
                    () -> DataComponentType.<AlbumData>builder()
                            .persistent(AlbumData.CODEC)
                            .networkSynchronized(AlbumData.STREAM_CODEC)
                            .cacheEncoding()
                            .build());

    private ModComponents() {}

    public static void register() {
        // Triggers static field initialization.
    }
}
