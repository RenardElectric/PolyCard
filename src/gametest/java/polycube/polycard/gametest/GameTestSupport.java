package polycube.polycard.gametest;

import com.mojang.brigadier.exceptions.CommandSyntaxException;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.ParseContext;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.permissions.PermissionSet;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import polycube.polycard.PolyCard;
import polycube.polycard.card.Card;
import polycube.polycard.data.PlayerData;

import java.util.Collection;
import java.util.concurrent.atomic.AtomicReference;

final class GameTestSupport {
    private GameTestSupport() {}

    @SuppressWarnings("removal")
    static ServerPlayer player(GameTestHelper helper) {
        var player = helper.makeMockServerPlayerInLevel();
        Vec3 position = helper.absoluteVec(new Vec3(1.5D, 2.0D, 1.5D));
        player.setPos(position);
        return player;
    }

    static PlayerData data(ServerPlayer player) {
        return PolyCard.runtime().storage().getPlayerData(player);
    }

    static void equip(GameTestHelper helper, ServerPlayer player, Collection<Card> cards) {
        PlayerData.setEquippedCards(player, cards).ifError(error ->
                helper.fail("Could not arrange test equipment: " + error.message()));
    }

    static void fillNonEquipmentInventory(ServerPlayer player) {
        var inventory = player.getInventory();
        inventory.clearContent();
        for (int slot = 0; slot < inventory.getNonEquipmentItems().size(); slot++) {
            inventory.setItem(slot, new ItemStack(Items.STONE, 64));
        }
    }

    public static int execute(GameTestHelper helper, ServerPlayer player, String command)
            throws CommandSyntaxException {
        return execute(helper, player.createCommandSourceStack(), command);
    }

    public static int executeAsAdmin(GameTestHelper helper, ServerPlayer player, String command)
            throws CommandSyntaxException {
        return execute(helper, player.createCommandSourceStack().withPermission(PermissionSet.ALL_PERMISSIONS), command);
    }

    private static int execute(GameTestHelper helper, CommandSourceStack source, String command)
            throws CommandSyntaxException {
        var parsed = helper.getLevel().getServer().getCommands().parseBox().parse(command, ParseContext.of(source));
        parsed.unpack();
        var result = new AtomicReference<Integer>();
        Commands.performCommand(source.withCallback((_, value) -> result.set(value)), parsed, command);
        if (result.get() == null) throw new AssertionError("No command result: " + command);
        return result.get();
    }
}
