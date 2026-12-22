package org.roview.randywinterclassic26.charm;

import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.advancements.AdvancementHolder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Item;

import org.roview.randywinterclassic26.RandyWinterClassic26;

/**
 * Awards the charm advancements (datagen: ModAdvancementProvider). Their criteria are all "impossible": only this
 * class grants them, from what the player has, so collections from before an advancement existed count too.
 */
public final class CharmAdvancements {
	public static final Identifier ALL = RandyWinterClassic26.id("charms/all");
	public static final Identifier FRAGMENT = RandyWinterClassic26.id("charms/shrimp_fragment");
	/** Making any charm Pure. */
	public static final Identifier PURE_ANY = RandyWinterClassic26.id("charms/pure_any");
	/** Making every charm that can be Pure, Pure (one criterion per charm, named after it). */
	public static final Identifier PURE_ALL = RandyWinterClassic26.id("charms/pure_all");
	/** The criterion of the single-criterion advancements. ALL has one per charm, named after it. */
	public static final String CRITERION = "obtained";

	private CharmAdvancements() {
	}

	public static Identifier id(Item charm) {
		return RandyWinterClassic26.id("charms/" + BuiltInRegistries.ITEM.getKey(charm).getPath());
	}

	static void init() {
		DiscordAnnouncer.init();
		ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> {
			ServerPlayer player = handler.player;
			// Catching up on joining is silent: only what a player does now is announced.
			Charm.collection(player).forEach(charm -> charm(player, charm, false));
			player.getAttachedOrElse(Charm.PURE, java.util.List.<Item>of()).forEach(charm -> pure(player, charm, false));
			if (!ShrimpFragments.of(player).isEmpty()) {
				fragment(player, false);
			}
		});
	}

	static void charm(ServerPlayer player, Item charm) {
		charm(player, charm, true);
	}

	static void charm(ServerPlayer player, Item charm, boolean announce) {
		award(player, id(charm), CRITERION, announce);
		award(player, ALL, BuiltInRegistries.ITEM.getKey(charm).getPath(), announce);
	}

	static void pure(ServerPlayer player, Item charm) {
		pure(player, charm, true);
	}

	static void pure(ServerPlayer player, Item charm, boolean announce) {
		award(player, PURE_ANY, CRITERION, announce);
		award(player, PURE_ALL, BuiltInRegistries.ITEM.getKey(charm).getPath(), announce);
	}

	static void fragment(ServerPlayer player) {
		fragment(player, true);
	}

	static void fragment(ServerPlayer player, boolean announce) {
		award(player, FRAGMENT, CRITERION, announce);
	}

	private static void award(ServerPlayer player, Identifier id, String criterion, boolean announce) {
		AdvancementHolder advancement = player.level().getServer().getAdvancements().get(id);
		if (advancement != null) {
			boolean wasDone = player.getAdvancements().getOrStartProgress(advancement).isDone();
			player.getAdvancements().award(advancement, criterion);
			// Announced once, at the moment it is completed.
			if (announce && !wasDone && player.getAdvancements().getOrStartProgress(advancement).isDone()) {
				DiscordAnnouncer.announce(player, advancement);
			}
		}
	}
}
