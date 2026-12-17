package polycube.polycard.commands.commandArguments;

import com.mojang.brigadier.context.CommandContext;
import polycube.polycard.card.CardType;

import java.util.Arrays;
import java.util.List;
import java.util.Optional;

public final class CardTypeArgument {
    public static final String NAME = "cardType";

    private static final CardType[] VALUES = CardType.values();

    public static <S> Optional<CardType> getType(final CommandContext<S> context) {
        String id = context.getArgument(NAME, String.class);
        var group = CardGroupArgument.getType(context);
        return group.flatMap(cardGroup -> CardType.deserialize(id).filter(cardType -> cardType.getGroup() == cardGroup));
    }

    public static List<String> suggestCards(CommandContext<?> context) {
        var group = CardGroupArgument.getType(context);
        return Arrays.stream(VALUES)
                .filter(type -> group.isEmpty() || type.getGroup() == group.get())
                .map(CardType::getSerializedName)
                .toList();
    }
}
