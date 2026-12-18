package polycube.polycard.cardEffects.misc;

import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.ChatFormatting;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import org.jspecify.annotations.Nullable;
import polycube.polycard.PolyCard;
import polycube.polycard.cardEffects.CardEffects;
import polycube.polycard.events.callBacks.PlayerTickEventCallback;
import polycube.polycard.utils.EffectHelpers;
import polycube.polycard.utils.Helpers;

import static polycube.polycard.utils.Helpers.decimalFormat;

public class RandomEffects extends CardEffects implements ServerTickEvents.EndTick, PlayerTickEventCallback {

    public static final int TICK_INTERVAL = 20 * 60 * 5;

    private long tickCounter = 0;
    private final PlayerState<Effect> randomEffect = new PlayerState<>();

    @Override
    public void onEndTick(MinecraftServer server) {
        tickCounter++;
    }

    @Override
    protected void onPlayerStateClearing(ServerPlayer player) {
        var card = revokeRandomEffect(player);
        if (card != null) {
            PolyCard.LOGGER.debug(
                    "Revoked temporary random effect grant {} from {} while clearing player state",
                    card, player.getName().getString()
            );
        }
    }

    @Override
    protected void onRuntimeClearing() {
        tickCounter = 0;
    }

    @Override
    public void onPlayerTick(MinecraftServer server, ServerPlayer player) {
        var cardRarityLevel = equippedRarityLevel(player);
        if (cardRarityLevel.isPresent()) {
            if (tickCounter % TICK_INTERVAL == 0) {
                Effect newEffect = roll(player.getRandom());
                var previousEffect = replaceRandomEffect(player, newEffect);
                player.sendSystemMessage(
                        Component.literal("You have been granted a random effect for " + decimalFormat(TICK_INTERVAL/1200.0) + " minutes: ")
                                .withStyle(ChatFormatting.GREEN)
                                .append(Component.literal(newEffect.name()).withStyle(ChatFormatting.AQUA))
                );
                if (previousEffect == null) {
                    PolyCard.LOGGER.debug("Granted {} temporary random effect {}", player.getName().getString(), newEffect.name());
                } else {
                    PolyCard.LOGGER.debug("Replaced {}'s temporary random effect {} with {}", player.getName().getString(), previousEffect.name(), newEffect.name());
                }
            } else if (randomEffect.get(player) instanceof RandomEffect effect) {
                effect.apply(player);
            }
        } else {
            var card = revokeRandomEffect(player);
            if (card != null) {
                PolyCard.LOGGER.debug(
                        "Revoked temporary random effect grant {} from {} after the Random card was removed",
                        card, player.getName().getString()
                );
            }
        }
    }

    private @Nullable Effect revokeRandomEffect(ServerPlayer player) {
        return replaceRandomEffect(player, null);
    }

    private @Nullable Effect replaceRandomEffect(ServerPlayer player, @Nullable Effect replacement) {
        var previous = replacement == null ? randomEffect.remove(player) : randomEffect.put(player, replacement);

        if (previous != null) previous.remove(player);
        if (replacement != null) replacement.apply(player);
        return previous;
    }

    // Each roll owns its values, so removing one player's grant cannot change another's.
    private static Effect roll(RandomSource random) {
        if (random.nextBoolean()) {
            Holder<MobEffect> effect;
            do {
                effect = BuiltInRegistries.MOB_EFFECT.getRandom(random).orElseThrow();
            } while (effect == MobEffects.INSTANT_DAMAGE);
            return new RandomEffect(effect, random.nextInt(5));
        }
        var attribute = BuiltInRegistries.ATTRIBUTE.getRandom(random).orElseThrow();
        var amount = Math.clamp(random.nextGaussian() + 1, -1, 5);
        return new RandomAttribute(attribute, new AttributeModifier(Identifier.fromNamespaceAndPath(PolyCard.MOD_ID, "random_attribute"),
                amount, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
    }

    private interface Effect {
        String name();
        void apply(ServerPlayer player);
        default void remove(ServerPlayer player) {}
    }

    private record RandomEffect(Holder<MobEffect> effect, int amplifier) implements Effect {
        @Override
        public void apply(ServerPlayer player) {
            EffectHelpers.refreshPersistentEffect(player, effect, amplifier);
        }

        @Override
        public String name() {
            return Helpers.identifierToTitleCase(effect.unwrapKey().orElseThrow().identifier().getPath()) + " " + (amplifier + 1);
        }
    }

    private record RandomAttribute(Holder<Attribute> attribute, AttributeModifier modifier) implements Effect {
        @Override
        public void apply(ServerPlayer player) {
            var instance = player.getAttribute(attribute);
            if (instance != null) instance.addOrUpdateTransientModifier(modifier);
        }

        @Override
        public void remove(ServerPlayer player) {
            var instance = player.getAttribute(attribute);
            if (instance != null) instance.removeModifier(modifier.id());
        }

        @Override
        public String name() {
            return Helpers.identifierToTitleCase(attribute.unwrapKey().orElseThrow().identifier().getPath())
                    + " x" + decimalFormat(1 + modifier.amount());
        }
    }
}
