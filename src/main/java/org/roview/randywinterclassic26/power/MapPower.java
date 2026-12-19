package org.roview.randywinterclassic26.power;

import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;

import org.roview.randywinterclassic26.charm.Charm;
import org.roview.randywinterclassic26.item.ModItems;

/**
 * The Map Charms. Xaero's Minimap and World Map draw the maps; each has status effects that switch a feature off,
 * and a player gets the effect for everything their charm doesn't unlock. The effects are looked up by name, so
 * nothing here depends on Xaero's code.
 *
 * <p>Xaero can also share player positions from the server ("everyone tracks everyone", off by default, and party
 * mods). That bypasses both the radar lock and the Shroud Charm, so keep it off on the event server.
 */
public final class MapPower {
	/** Each feature, and the lowest Map Charm tier that unlocks it (1 Basic, 2 Map, 3 Super). */
	public enum Feature {
		MINIMAP("xaerominimap:no_minimap", 1),
		WORLD_MAP("xaeroworldmap:no_world_map", 2),
		RADAR("xaerominimap:no_entity_radar", 3),
		WAYPOINTS("xaerominimap:no_waypoints", 3),
		CAVE_MINIMAP("xaerominimap:no_cave_maps", 3),
		CAVE_WORLD_MAP("xaeroworldmap:no_cave_maps", 3);

		private final Identifier effect;
		public final int tier;

		Feature(String effect, int tier) {
			this.effect = Identifier.parse(effect);
			this.tier = tier;
		}

		/** The effect that switches this feature off. */
		public Holder<MobEffect> lock() {
			return BuiltInRegistries.MOB_EFFECT.get(this.effect)
					.orElseThrow(() -> new IllegalStateException("Xaero's maps no longer have the effect " + this.effect));
		}
	}

	private MapPower() {
	}

	public static void init() {
		ServerTickEvents.END_SERVER_TICK.register(server -> server.getPlayerList().getPlayers().forEach(MapPower::update));
	}

	public static int tier(ServerPlayer player) {
		if (Charm.isWearing(player, ModItems.SUPER_MAP_CHARM)) {
			return 3;
		}
		if (Charm.isWearing(player, ModItems.MAP_CHARM)) {
			return 2;
		}
		return Charm.isWearing(player, ModItems.BASIC_MAP_CHARM) ? 1 : 0;
	}

	/** Whether {@code effect} is a lock this class put on: endless and hidden. The inventory leaves these out. */
	public static boolean isOurLock(MobEffectInstance effect) {
		if (!effect.isInfiniteDuration() || effect.isVisible()) {
			return false;
		}
		for (Feature feature : Feature.values()) {
			if (effect.getEffect().is(feature.effect)) {
				return true;
			}
		}
		return false;
	}

	/** Every tick, because milk, a Totem of Undying, death and /effect clear all strip the locks. */
	private static void update(ServerPlayer player) {
		if (!player.isAlive()) {
			return;
		}
		boolean unrestricted = player.isCreative() || player.isSpectator();
		int tier = tier(player);
		for (Feature feature : Feature.values()) {
			Holder<MobEffect> lock = feature.lock();
			MobEffectInstance current = player.getEffect(lock);
			if (!unrestricted && tier < feature.tier) {
				if (current == null) {
					player.addEffect(new MobEffectInstance(lock, MobEffectInstance.INFINITE_DURATION, 0, false, false, false));
				}
			} else if (current != null && isOurLock(current)) {
				// Only our own: a lock given by a command or another mod stays.
				player.removeEffect(lock);
			}
		}
	}
}
