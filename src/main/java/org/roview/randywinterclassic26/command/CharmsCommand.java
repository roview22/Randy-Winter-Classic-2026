package org.roview.randywinterclassic26.command;

import java.util.Collection;
import java.util.List;

import com.mojang.brigadier.exceptions.CommandSyntaxException;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.minecraft.commands.CommandPermissionLevels;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

import org.roview.randywinterclassic26.charm.Charm;
import org.roview.randywinterclassic26.charm.ShrimpFragments;
import org.roview.randywinterclassic26.item.ModItems;

/**
 * {@code /charms unlockall [players]}: every charm and Shrimp Fragment, and all nine notches, for trying things out.
 * {@code /charms removeall <players>} takes every charm away again.
 * Needs the same permission as /give (operators, or a world with cheats on).
 */
public final class CharmsCommand {
	private CharmsCommand() {
	}

	public static void init() {
		CommandRegistrationCallback.EVENT.register((dispatcher, registries, environment) -> dispatcher.register(Commands.literal("charms")
				.requires(Commands.hasPermission(CommandPermissionLevels.LEVEL_GAMEMASTERS))
				.then(Commands.literal("unlockall")
						.executes(context -> unlockAll(context.getSource(), List.of(context.getSource().getPlayerOrException())))
						.then(Commands.argument("players", EntityArgument.players())
								.executes(context -> unlockAll(context.getSource(), EntityArgument.getPlayers(context, "players")))))
				.then(Commands.literal("removeall")
						.then(Commands.argument("players", EntityArgument.players())
								.executes(context -> removeAll(context.getSource(), EntityArgument.getPlayers(context, "players")))))));
	}

	/** Takes every charm away (worn, Pure and collected). Notches, Shrimp Fragments and earned advancements stay. */
	private static int removeAll(CommandSourceStack source, Collection<ServerPlayer> players) {
		for (ServerPlayer player : players) {
			Charm.forgetAll(player);
			source.sendSuccess(() -> Component.translatable("commands.randywinterclassic26.removed", player.getDisplayName()), true);
		}
		return players.size();
	}

	private static int unlockAll(CommandSourceStack source, Collection<ServerPlayer> players) throws CommandSyntaxException {
		for (ServerPlayer player : players) {
			player.setAttached(Charm.UNLOCKED_NOTCHES, Charm.NOTCHES);
			ModItems.CHARMS.forEach(charm -> Charm.learn(player, charm));
			ModItems.PURE_FLOWERS.keySet().forEach(charm -> Charm.purify(player, charm));
			ShrimpFragments.ALL.forEach(fragment -> ShrimpFragments.grant(player, fragment));
			source.sendSuccess(() -> Component.translatable("commands.randywinterclassic26.unlocked", player.getDisplayName()), true);
		}
		return players.size();
	}
}
