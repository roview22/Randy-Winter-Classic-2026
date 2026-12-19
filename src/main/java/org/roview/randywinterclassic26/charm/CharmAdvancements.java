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
	/** The criterion of the single-criterion advancements. ALL has one per charm, named after it. */
	public static final String CRITERION = "obtained";

	private CharmAdvancements() {
	}

	public static Identifier id(Item charm) {
		return RandyWinterClassic26.id("charms/" + BuiltInRegistries.ITEM.getKey(charm).getPath());
	}

	static void init() {
		ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> {
			ServerPlayer player = handler.player;
			Charm.collection(player).forEach(charm -> charm(player, charm));
			if (!ShrimpFragments.of(player).isEmpty()) {
				fragment(player);
			}
		});
	}

	static void charm(ServerPlayer player, Item charm) {
		award(player, id(charm), CRITERION);
		award(player, ALL, BuiltInRegistries.ITEM.getKey(charm).getPath());
	}

	static void fragment(ServerPlayer player) {
		award(player, FRAGMENT, CRITERION);
	}

	private static void award(ServerPlayer player, Identifier id, String criterion) {
		AdvancementHolder advancement = player.level().getServer().getAdvancements().get(id);
		if (advancement != null) {
			player.getAdvancements().award(advancement, criterion);
		}
	}
}
