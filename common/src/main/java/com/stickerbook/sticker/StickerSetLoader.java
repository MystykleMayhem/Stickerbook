package com.stickerbook.sticker;

import com.google.gson.JsonElement;
import com.google.gson.JsonParser;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.serialization.JsonOps;
import com.stickerbook.Stickerbook;
import java.io.Reader;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.TreeMap;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.TagParser;
import net.minecraft.resources.FileToIdConverter;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.SimplePreparableReloadListener;
import net.minecraft.util.profiling.ProfilerFiller;

/**
 * Loads {@code data/<namespace>/sticker_sets/**.json} from every data pack on (re)load.
 * Same-path files from multiple packs all apply (like tags), lowest-priority pack first.
 */
public final class StickerSetLoader extends SimplePreparableReloadListener<List<StickerSetMerger.Source>> {
    public static final String DIRECTORY = "sticker_sets";
    private static final FileToIdConverter LISTER = FileToIdConverter.json(DIRECTORY);

    @Override
    protected List<StickerSetMerger.Source> prepare(ResourceManager manager, ProfilerFiller profiler) {
        List<StickerSetMerger.Source> sources = new ArrayList<>();
        Map<Identifier, List<Resource>> stacks = new TreeMap<>(LISTER.listMatchingResourceStacks(manager));
        stacks.forEach((path, resources) -> {
            Identifier fileId = LISTER.fileToId(path);
            for (Resource resource : resources) {
                parse(fileId, resource).ifPresent(f -> sources.add(new StickerSetMerger.Source(fileId, f)));
            }
        });
        return sources;
    }

    @Override
    protected void apply(List<StickerSetMerger.Source> sources, ResourceManager manager, ProfilerFiller profiler) {
        Map<Identifier, StickerSet> sets = StickerSetMerger.merge(sources);
        sets.values().forEach(StickerSetLoader::warnInvalid);
        StickerRegistry.replace(sets);
        com.stickerbook.network.ModNetwork.syncAllOnlinePlayers();
        sets.values().forEach(s -> Stickerbook.LOGGER.info("Loaded sticker set {} ({} entries, {} stickers)",
                s.id(), s.entries().size(), s.stickers(StickerTiers.ALL).size()));
    }

    private static Optional<StickerSetFile> parse(Identifier fileId, Resource resource) {
        try (Reader reader = resource.openAsReader()) {
            JsonElement json = JsonParser.parseReader(reader);
            return StickerSetFile.CODEC.parse(JsonOps.INSTANCE, json)
                    .resultOrPartial(err -> Stickerbook.LOGGER.error(
                            "Invalid sticker set {} in pack '{}': {}", fileId, resource.sourcePackId(), err));
        } catch (Exception e) {
            Stickerbook.LOGGER.error("Failed to read sticker set {} in pack '{}'", fileId, resource.sourcePackId(), e);
            return Optional.empty();
        }
    }

    /** Non-fatal checks: unknown entity types (e.g. a mod that isn't installed) and malformed SNBT. */
    private static void warnInvalid(StickerSet set) {
        for (StickerEntry entry : set.entries()) {
            if (!BuiltInRegistries.ENTITY_TYPE.containsKey(entry.entityId())) {
                Stickerbook.LOGGER.warn("Sticker set {}: entry {} uses unknown entity {}",
                        set.id(), entry.id(), entry.entityId());
            }
            checkNbt(set, entry, entry.nbt());
            entry.variants().forEach(v -> checkNbt(set, entry, v.nbt()));
        }
    }

    private static void checkNbt(StickerSet set, StickerEntry entry, Optional<String> nbt) {
        nbt.ifPresent(snbt -> {
            try {
                TagParser.parseCompoundFully(snbt);
            } catch (CommandSyntaxException e) {
                Stickerbook.LOGGER.warn("Sticker set {}: entry {} has invalid nbt '{}': {}",
                        set.id(), entry.id(), snbt, e.getMessage());
            }
        });
    }
}
