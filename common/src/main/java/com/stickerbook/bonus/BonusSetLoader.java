package com.stickerbook.bonus;

import com.google.gson.JsonElement;
import com.google.gson.JsonParser;
import com.mojang.serialization.JsonOps;
import com.stickerbook.Stickerbook;
import java.io.Reader;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.TreeMap;
import net.minecraft.resources.FileToIdConverter;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.SimplePreparableReloadListener;
import net.minecraft.util.profiling.ProfilerFiller;

/** Loads {@code data/<namespace>/sticker_bonuses/*.json} from all data packs on (re)load. */
public final class BonusSetLoader extends SimplePreparableReloadListener<Map<Identifier, BonusSet>> {
    public static final String DIRECTORY = "sticker_bonuses";
    private static final FileToIdConverter LISTER = FileToIdConverter.json(DIRECTORY);

    @Override
    protected Map<Identifier, BonusSet> prepare(ResourceManager manager, ProfilerFiller profiler) {
        Map<Identifier, BonusSet> loaded = new LinkedHashMap<>();
        Map<Identifier, Resource> files = new TreeMap<>(LISTER.listMatchingResources(manager));
        files.forEach((path, resource) -> {
            Identifier id = LISTER.fileToId(path);
            try (Reader reader = resource.openAsReader()) {
                JsonElement json = JsonParser.parseReader(reader);
                BonusSet.Definition.CODEC.parse(JsonOps.INSTANCE, json)
                        .resultOrPartial(err -> Stickerbook.LOGGER.error(
                                "Invalid bonus set {} in pack '{}': {}", id, resource.sourcePackId(), err))
                        .ifPresent(def -> loaded.put(id, def.withId(id)));
            } catch (Exception e) {
                Stickerbook.LOGGER.error("Failed to read bonus set {} in pack '{}'", id, resource.sourcePackId(), e);
            }
        });
        return loaded;
    }

    @Override
    protected void apply(Map<Identifier, BonusSet> loaded, ResourceManager manager, ProfilerFiller profiler) {
        BonusRegistry.replace(loaded);
        com.stickerbook.network.ModNetwork.syncAllOnlinePlayers();
        Stickerbook.LOGGER.info("Loaded {} sticker bonus sets", loaded.size());
    }
}
