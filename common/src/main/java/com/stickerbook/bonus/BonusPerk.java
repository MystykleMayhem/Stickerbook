package com.stickerbook.bonus;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.resources.Identifier;

/**
 * A single passive perk granted while carrying a Stickerbook that has completed a {@link BonusSet}.
 */
public sealed interface BonusPerk {

    Codec<BonusPerk> CODEC = Codec.STRING.dispatch("type", BonusPerk::type, BonusPerk::codecForType);

    String type();

    private static MapCodec<? extends BonusPerk> codecForType(String type) {
        return switch (type) {
            case "creative_flight" -> CreativeFlight.CODEC;
            case "effect" -> MobEffectPerk.CODEC;
            case "drop_bonus" -> DropBonus.CODEC;
            default -> MapCodec.unit(() -> {
                throw new IllegalArgumentException("Unknown bonus perk type: " + type);
            });
        };
    }

    /** Grants creative-style flight while the album is carried (inventory or accessory slot). */
    record CreativeFlight() implements BonusPerk {
        public static final MapCodec<CreativeFlight> CODEC = MapCodec.unit(new CreativeFlight());

        @Override
        public String type() {
            return "creative_flight";
        }
    }

    /** Grants a continuous, particle-free status effect while the album is carried. */
    record MobEffectPerk(Identifier effect, int amplifier) implements BonusPerk {
        public static final MapCodec<MobEffectPerk> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
                Identifier.CODEC.fieldOf("effect").forGetter(MobEffectPerk::effect),
                Codec.intRange(0, 10).optionalFieldOf("amplifier", 0).forGetter(MobEffectPerk::amplifier)
        ).apply(i, MobEffectPerk::new));

        @Override
        public String type() {
            return "effect";
        }
    }

    /** Adds a flat bonus to the player's sticker drop chance on mob kills (e.g. 0.01 = +1%). */
    record DropBonus(double amount) implements BonusPerk {
        public static final MapCodec<DropBonus> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
                Codec.doubleRange(0, 1).fieldOf("amount").forGetter(DropBonus::amount)
        ).apply(i, DropBonus::new));

        @Override
        public String type() {
            return "drop_bonus";
        }
    }
}
