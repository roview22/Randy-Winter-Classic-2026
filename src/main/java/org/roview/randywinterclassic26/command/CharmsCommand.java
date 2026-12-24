package org.roview.randywinterclassic26.command;

import java.util.Collection;
import java.util.List;

import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.minecraft.commands.CommandPermissionLevels;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

import org.roview.randywinterclassic26.charm.Charm;
import org.roview.randywinterclassic26.charm.ShrimpFall;
import org.roview.randywinterclassic26.charm.ShrimpFragments;
import org.roview.randywinterclassic26.charm.ShrimpThrone;
import org.roview.randywinterclassic26.item.ModItems;

/**
 * {@code /charms add all|<charm> [players]} and {@code /charms remove all|<charm> <players>}, for trying things out
 * and putting things right; {@code /charms viltrumite reset|release} runs the one Viltrumite (ShrimpThrone), and
 * {@code /charms viltrumite preview [bystander|viltrumite]} plays the show of their fall without changing anything.
 * Needs the same permission as /give (operators, or a world with cheats on).
 */
public final class CharmsCommand {
	private CharmsCommand() {
	}

	public static void init() {
		CommandRegistrationCallback.EVENT.register((dispatcher, registries, environment) -> dispatcher.register(Commands.literal("charms")
				.requires(Commands.hasPermission(CommandPermissionLevels.LEVEL_GAMEMASTERS))
				.then(add())
				.then(remove())
				.then(Commands.literal("viltrumite")
						.then(Commands.literal("reset").executes(context -> {
							ShrimpThrone.reset(context.getSource().getServer());
							context.getSource().sendSuccess(() -> Component.translatable("commands.randywinterclassic26.viltrumite_reset"), true);
							return 1;
						}))
						// The fall's show where you stand; nothing is lost or changed.
						.then(Commands.literal("preview")
								.executes(context -> preview(context.getSource(), false))
								.then(Commands.literal("bystander").executes(context -> preview(context.getSource(), false)))
								.then(Commands.literal("viltrumite").executes(context -> preview(context.getSource(), true))))
						.then(Commands.literal("release").executes(context -> {
							boolean done = ShrimpThrone.release(context.getSource().getServer());
							context.getSource().sendSuccess(() -> Component.translatable(done
									? "commands.randywinterclassic26.viltrumite_released" : "commands.randywinterclassic26.viltrumite_none"), true);
							return done ? 1 : 0;
						})))));
	}

	/** The word for a charm in commands: the name players see, not always its id. */
	public static String word(Item charm) {
		String path = BuiltInRegistries.ITEM.getKey(charm).getPath();
		return switch (path) {
			case "wings_charm" -> "double_jump";
			case "heartbeam_charm" -> "one_shot";
			case "rival_charm" -> "the_rival";
			case "basic_luck_charm" -> "lucky";
			case "super_luck_charm" -> "dream_luck";
			default -> path.substring(0, path.length() - "_charm".length());
		};
	}

	/** /charms add all|<charm> [players]; without players, yourself. */
	private static LiteralArgumentBuilder<CommandSourceStack> add() {
		LiteralArgumentBuilder<CommandSourceStack> add = Commands.literal("add")
				.then(Commands.literal("all")
						.executes(context -> addAll(context.getSource(), List.of(context.getSource().getPlayerOrException())))
						.then(Commands.argument("players", EntityArgument.players())
								.executes(context -> addAll(context.getSource(), EntityArgument.getPlayers(context, "players")))));
		for (Item charm : ModItems.CHARMS) {
			add.then(Commands.literal(word(charm))
					.executes(context -> addOne(context.getSource(), charm, List.of(context.getSource().getPlayerOrException())))
					.then(Commands.argument("players", EntityArgument.players())
							.executes(context -> addOne(context.getSource(), charm, EntityArgument.getPlayers(context, "players")))));
		}
		return add;
	}

	/** /charms remove all|<charm> <players>: naming the players is required, so nobody wipes their own by accident. */
	private static LiteralArgumentBuilder<CommandSourceStack> remove() {
		LiteralArgumentBuilder<CommandSourceStack> remove = Commands.literal("remove")
				.then(Commands.literal("all")
						.then(Commands.argument("players", EntityArgument.players())
								.executes(context -> removeAll(context.getSource(), EntityArgument.getPlayers(context, "players")))));
		for (Item charm : ModItems.CHARMS) {
			remove.then(Commands.literal(word(charm))
					.then(Commands.argument("players", EntityArgument.players())
							.executes(context -> removeOne(context.getSource(), charm, EntityArgument.getPlayers(context, "players")))));
		}
		return remove;
	}

	private static int addOne(CommandSourceStack source, Item charm, Collection<ServerPlayer> players) {
		for (ServerPlayer player : players) {
			Charm.learn(player, charm);
			source.sendSuccess(() -> Component.translatable("commands.randywinterclassic26.added_one",
					charm.getName(new ItemStack(charm)), player.getDisplayName()), true);
		}
		return players.size();
	}

	private static int removeOne(CommandSourceStack source, Item charm, Collection<ServerPlayer> players) {
		for (ServerPlayer player : players) {
			Charm.forget(player, charm);
			source.sendSuccess(() -> Component.translatable("commands.randywinterclassic26.removed_one",
					charm.getName(new ItemStack(charm)), player.getDisplayName()), true);
		}
		return players.size();
	}

	/** Takes every charm away (worn, Pure and collected). Notches, Shrimp Fragments and earned advancements stay. */
	private static int removeAll(CommandSourceStack source, Collection<ServerPlayer> players) {
		for (ServerPlayer player : players) {
			Charm.forgetAll(player);
			source.sendSuccess(() -> Component.translatable("commands.randywinterclassic26.removed", player.getDisplayName()), true);
		}
		return players.size();
	}

	/** Every charm (those that can be Pure already are), every Shrimp Fragment and all notches. */
	private static int addAll(CommandSourceStack source, Collection<ServerPlayer> players) throws CommandSyntaxException {
		for (ServerPlayer player : players) {
			player.setAttached(Charm.UNLOCKED_NOTCHES, Charm.NOTCHES);
			ModItems.CHARMS.forEach(charm -> Charm.learn(player, charm));
			ModItems.PURE_FLOWERS.keySet().forEach(charm -> Charm.purify(player, charm));
			ShrimpFragments.ALL.forEach(fragment -> ShrimpFragments.grant(player, fragment));
			source.sendSuccess(() -> Component.translatable("commands.randywinterclassic26.unlocked", player.getDisplayName()), true);
		}
		return players.size();
	}

	private static int preview(CommandSourceStack source, boolean asViltrumite) throws CommandSyntaxException {
		ShrimpFall.preview(source.getPlayerOrException(), asViltrumite);
		return 1;
	}
}
