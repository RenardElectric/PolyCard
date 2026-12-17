package polycube.polycard.commands.commandArguments;

import com.mojang.brigadier.context.CommandContext;
import polycube.polycard.card.CardGroup;

import java.util.Arrays;
import java.util.List;
import java.util.Optional;

public final class CardGroupArgument {
    public static final String NAME = "cardGroup";

    private static final CardGroup[] VALUES = CardGroup.values();

    public static <S> Optional<CardGroup> getType(final CommandContext<S> context) {
        String id = context.getArgument(NAME, String.class);
        return CardGroup.deserialize(id);
    }

    public static List<String> suggestGroups() {
        return Arrays.stream(VALUES).map(CardGroup::getSerializedName).toList();
    }
}
