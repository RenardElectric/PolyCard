package polycube.polycard.commands.commandArguments;

import com.mojang.brigadier.context.CommandContext;
import polycube.polycard.card.Rarity;
import polycube.polycard.card.RarityLevel;

import java.util.Arrays;
import java.util.List;
import java.util.Optional;

public final class RarityLevelArgument {
    public static final String NAME = "rarityLevel";

    private static final RarityLevel[] VALUES = RarityLevel.values();

    public static <S> Optional<RarityLevel> getRarity(final CommandContext<S> context) {
        String id = context.getArgument(NAME, String.class);
        return RarityLevel.deserialize(id);
    }

    public static List<String> suggestRarities(CommandContext<?> context) {
        var card = CardTypeArgument.getType(context);
       return card.map(cardType -> cardType.getRarities().stream().map(Rarity::rarityLevel))
               .orElseGet(() -> Arrays.stream(VALUES))
               .map(RarityLevel::getSerializedName).toList();
    }
}
