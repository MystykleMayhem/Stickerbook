package com.stickerbook.command;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.BoolArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.suggestion.SuggestionProvider;
import com.stickerbook.album.PlayerAlbumStorage;
import com.stickerbook.config.StickerbookConfig;
import com.stickerbook.item.StickerItem;
import com.stickerbook.loot.StickerRoller;
import com.stickerbook.sticker.StickerEntry;
import com.stickerbook.sticker.StickerKey;
import com.stickerbook.sticker.StickerRegistry;
import com.stickerbook.sticker.StickerSet;
import com.stickerbook.sticker.StickerVariant;
import java.util.Optional;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.commands.arguments.IdentifierArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;

/**
 * Operator & testing commands:
 * <ul>
 *   <li>{@code /stickerbook give <player> random [shiny]}</li>
 *   <li>{@code /stickerbook give <player> <mob_id> [variant] [baby] [shiny]}</li>
 *   <li>{@code /stickerbook pity [player]}</li>
 * </ul>
 */
public final class StickerbookCommands {
    private static final SuggestionProvider<CommandSourceStack> SUGGEST_MOBS = (ctx, builder) ->
            SharedSuggestionProvider.suggestResource(
                    StickerRegistry.sets().values().stream().flatMap(s -> s.entries().stream()).map(StickerEntry::id),
                    builder);

    private static final SuggestionProvider<CommandSourceStack> SUGGEST_VARIANTS = (ctx, builder) -> {
        Identifier mobId = IdentifierArgument.getId(ctx, "mob");
        return SharedSuggestionProvider.suggest(
                StickerRegistry.sets().values().stream()
                        .map(s -> s.entry(mobId))
                        .flatMap(Optional::stream)
                        .flatMap(e -> e.variantsOrDefault().stream())
                        .map(StickerVariant::id),
                builder);
    };

    private StickerbookCommands() {}

    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(Commands.literal("stickerbook")
                .then(Commands.literal("pity")
                        .executes(ctx -> showPity(ctx.getSource(), ctx.getSource().getPlayerOrException()))
                        .then(Commands.argument("player", EntityArgument.player())
                                .requires(Commands.hasPermission(Commands.LEVEL_GAMEMASTERS))
                                .executes(ctx -> showPity(ctx.getSource(), EntityArgument.getPlayer(ctx, "player")))))
                .then(Commands.literal("reset")
                        .requires(Commands.hasPermission(Commands.LEVEL_GAMEMASTERS))
                        .then(Commands.argument("player", EntityArgument.player())
                                .executes(ctx -> resetPlayer(ctx.getSource(), EntityArgument.getPlayer(ctx, "player")))))
                .then(Commands.literal("give")
                        .requires(Commands.hasPermission(Commands.LEVEL_GAMEMASTERS))
                        .then(Commands.argument("player", EntityArgument.player())
                                .then(Commands.literal("random")
                                        .executes(ctx -> giveRandom(ctx.getSource(), EntityArgument.getPlayer(ctx, "player"), null))
                                        .then(Commands.argument("shiny", BoolArgumentType.bool())
                                                .executes(ctx -> giveRandom(ctx.getSource(),
                                                        EntityArgument.getPlayer(ctx, "player"),
                                                        BoolArgumentType.getBool(ctx, "shiny")))))
                                .then(Commands.argument("mob", IdentifierArgument.id()).suggests(SUGGEST_MOBS)
                                        .executes(ctx -> giveSpecific(ctx.getSource(),
                                                EntityArgument.getPlayer(ctx, "player"),
                                                IdentifierArgument.getId(ctx, "mob"), null, false, false))
                                        .then(Commands.argument("variant", StringArgumentType.word()).suggests(SUGGEST_VARIANTS)
                                                .executes(ctx -> giveSpecific(ctx.getSource(),
                                                        EntityArgument.getPlayer(ctx, "player"),
                                                        IdentifierArgument.getId(ctx, "mob"),
                                                        StringArgumentType.getString(ctx, "variant"), false, false))
                                                .then(Commands.argument("baby", BoolArgumentType.bool())
                                                        .executes(ctx -> giveSpecific(ctx.getSource(),
                                                                EntityArgument.getPlayer(ctx, "player"),
                                                                IdentifierArgument.getId(ctx, "mob"),
                                                                StringArgumentType.getString(ctx, "variant"),
                                                                BoolArgumentType.getBool(ctx, "baby"), false))
                                                        .then(Commands.argument("shiny", BoolArgumentType.bool())
                                                                .executes(ctx -> giveSpecific(ctx.getSource(),
                                                                        EntityArgument.getPlayer(ctx, "player"),
                                                                        IdentifierArgument.getId(ctx, "mob"),
                                                                        StringArgumentType.getString(ctx, "variant"),
                                                                        BoolArgumentType.getBool(ctx, "baby"),
                                                                        BoolArgumentType.getBool(ctx, "shiny"))))))))));
    }

    private static int showPity(CommandSourceStack source, ServerPlayer target) {
        int threshold = StickerbookConfig.get().pityKills;
        int kills = PlayerAlbumStorage.killsSinceDrop(target);
        if (threshold <= 0) {
            source.sendSuccess(() -> Component.literal("Stickerbook pity system is disabled."), false);
        } else {
            source.sendSuccess(() -> Component.literal(
                    target.getName().getString() + ": " + kills + " / " + threshold + " kills toward guaranteed sticker."), false);
        }
        return 1;
    }

    private static int resetPlayer(CommandSourceStack source, ServerPlayer target) {
        PlayerAlbumStorage.resetPlayer(target);
        source.sendSuccess(() -> Component.literal("Reset Stickerbook progress for " + target.getName().getString()), true);
        return 1;
    }

    private static int giveRandom(CommandSourceStack source, ServerPlayer target, Boolean forceShiny) {
        StickerbookConfig cfg = StickerbookConfig.get();
        Optional<StickerKey> rolled = StickerRoller.randomSticker(
                StickerRegistry.sets().values(), target.getRandom(), cfg.tiers());
        if (rolled.isEmpty()) {
            source.sendFailure(Component.literal("No sticker sets are loaded."));
            return 0;
        }
        StickerKey key = forceShiny != null
                ? (forceShiny ? rolled.get().asShiny() : rolled.get())
                : StickerRoller.maybeShiny(rolled.get(), target.getRandom(),
                        new StickerRoller.Rates(cfg.ownStickerChance, cfg.randomStickerChance, cfg.shinyChance, cfg.tiers()));
        deliver(source, target, key);
        return 1;
    }

    private static int giveSpecific(CommandSourceStack source, ServerPlayer target, Identifier mobId,
                                    String variantArg, boolean baby, boolean shiny) {
        for (StickerSet set : StickerRegistry.sets().values()) {
            Optional<StickerEntry> opt = set.entry(mobId);
            if (opt.isEmpty()) continue;
            StickerEntry entry = opt.get();
            String variant = variantArg != null ? variantArg : entry.variantsOrDefault().get(0).id();
            if (entry.variant(variant).isEmpty()) {
                source.sendFailure(Component.literal("Unknown variant '" + variant + "' for " + mobId));
                return 0;
            }
            deliver(source, target, new StickerKey(set.id(), entry.id(), variant, baby && entry.baby(), shiny));
            return 1;
        }
        source.sendFailure(Component.literal("Unknown sticker mob: " + mobId));
        return 0;
    }

    private static void deliver(CommandSourceStack source, ServerPlayer target, StickerKey key) {
        ItemStack stack = StickerItem.create(key);
        if (!target.getInventory().add(stack)) {
            target.spawnAtLocation(target.level(), stack);
        }
        source.sendSuccess(() -> Component.literal("Gave ").append(stack.getHoverName())
                .append(" to " + target.getName().getString()), true);
    }
}
