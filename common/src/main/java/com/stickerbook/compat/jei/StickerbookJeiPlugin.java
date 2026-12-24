package com.stickerbook.compat.jei;

import com.stickerbook.Stickerbook;
import com.stickerbook.album.ClientAlbumCache;
import com.stickerbook.item.StickerItem;
import com.stickerbook.network.ModNetwork;
import com.stickerbook.registry.ModComponents;
import com.stickerbook.registry.ModItems;
import com.stickerbook.sticker.StickerRegistry;
import java.util.List;
import mezz.jei.api.IModPlugin;
import mezz.jei.api.JeiPlugin;
import mezz.jei.api.constants.VanillaTypes;
import mezz.jei.api.registration.ISubtypeRegistration;
import mezz.jei.api.runtime.IJeiRuntime;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;

/**
 * Optional JEI integration (zero runtime dependency when JEI is absent):
 * <ul>
 *   <li>Registers {@code stickerbook:sticker} data component as a JEI subtype so JEI shows every sticker individually.</li>
 *   <li>Pushes all loaded stickers into JEI at runtime once server sync completes (and on {@code /reload}).</li>
 * </ul>
 */
@JeiPlugin
public final class StickerbookJeiPlugin implements IModPlugin {
    private static final Identifier UID = Identifier.fromNamespaceAndPath(Stickerbook.MOD_ID, "jei_plugin");
    private static volatile IJeiRuntime runtime;

    public StickerbookJeiPlugin() {
        ModNetwork.setOnDataSynced(StickerbookJeiPlugin::pushStickersToJei);
    }

    @Override
    public Identifier getPluginUid() {
        return UID;
    }

    @Override
    public void registerItemSubtypes(ISubtypeRegistration registration) {
        registration.registerFromDataComponentTypes(ModItems.STICKER.get(), ModComponents.STICKER.get());
    }

    @Override
    public void onRuntimeAvailable(IJeiRuntime jeiRuntime) {
        runtime = jeiRuntime;
        pushStickersToJei();
    }

    @Override
    public void onRuntimeUnavailable() {
        runtime = null;
    }

    private static void pushStickersToJei() {
        IJeiRuntime rt = runtime;
        if (rt == null) return;
        List<ItemStack> stacks = StickerRegistry.allStickers(ClientAlbumCache.tiers())
                .stream()
                .map(StickerItem::create)
                .toList();
        if (!stacks.isEmpty()) {
            rt.getIngredientManager().addIngredientsAtRuntime(VanillaTypes.ITEM_STACK, stacks);
        }
    }
}
