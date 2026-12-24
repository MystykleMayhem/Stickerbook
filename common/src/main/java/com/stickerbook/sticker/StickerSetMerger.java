package com.stickerbook.sticker;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import net.minecraft.resources.Identifier;

/**
 * Merges sticker-set files into final sets, tag-style.
 */
public final class StickerSetMerger {

    /** One parsed file and the id it was loaded from. */
    public record Source(Identifier fileId, StickerSetFile file) {}

    private StickerSetMerger() {}

    public static Map<Identifier, StickerSet> merge(List<Source> sources) {
        Map<Identifier, Builder> builders = new LinkedHashMap<>();
        for (Source source : sources) {
            StickerSetFile file = source.file();
            Identifier setId = file.set().orElse(source.fileId());
            Builder b = builders.computeIfAbsent(setId, Builder::new);
            if (file.replace()) b.clear();
            file.name().ifPresent(n -> b.name = n);
            file.shiny().ifPresent(s -> b.shiny = s);
            file.remove().forEach(b.entries::remove);
            for (StickerEntry entry : file.entries()) {
                b.entries.put(entry.id(), entry);
            }
        }
        Map<Identifier, StickerSet> out = new LinkedHashMap<>();
        builders.forEach((id, b) -> out.put(id, b.build()));
        return out;
    }

    private static final class Builder {
        final Identifier id;
        final LinkedHashMap<Identifier, StickerEntry> entries = new LinkedHashMap<>();
        String name;
        Boolean shiny;

        Builder(Identifier id) {
            this.id = id;
        }

        void clear() {
            entries.clear();
            name = null;
            shiny = null;
        }

        StickerSet build() {
            String displayName = Optional.ofNullable(name).orElse(id.toString());
            return new StickerSet(id, displayName, shiny == null || shiny, new ArrayList<>(entries.values()));
        }
    }
}
