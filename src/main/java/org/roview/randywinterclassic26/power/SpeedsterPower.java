package org.roview.randywinterclassic26.power;

import java.util.Map;
import java.util.WeakHashMap;

import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.phys.Vec3;

import org.roview.randywinterclassic26.emblem.Emblem;
import org.roview.randywinterclassic26.emblem.EmblemRarity;
import org.roview.randywinterclassic26.item.ModItems;

/**
 * Speedster charms. Speed, step height and attack speed are emblem attributes (ModItems); this class adds:
 * running on water (Tempest and up) and lava (Lightspeed) while sprinting, and a lightning trail.
 * Hooks: LivingEntityMixin (fluid running), AbstractClientPlayerMixin (FOV cap).
 */
public final class SpeedsterPower {
	public static final int TEMPEST = 3;
	public static final int LIGHTSPEED = 5;
	/** Blocks per tick before the trail appears (normal sprinting is about 0.28). */
	private static final double TRAIL_SPEED = 0.35;

	private static final Map<ServerPlayer, Vec3> LAST_POS = new WeakHashMap<>();

	private SpeedsterPower() {
	}

	/** 0 if no charm is worn, else 1 (Swift) to 5 (Lightspeed). */
	public static int tier(Player player) {
		Item worn = Emblem.get(player).getItem();
		if (worn == ModItems.SWIFT_CHARM) return 1;
		if (worn == ModItems.FLEETFOOT_CHARM) return 2;
		if (worn == ModItems.TEMPEST_CHARM) return 3;
		if (worn == ModItems.THUNDERSTRIDE_CHARM) return 4;
		if (worn == ModItems.LIGHTSPEED_CHARM) return 5;
		return 0;
	}

	/** Runs on both client and server: the fluid becomes solid under a sprinting speedster. */
	public static boolean canRunOn(Player player, FluidState fluid) {
		if (!player.isSprinting() || player.isSpectator()) {
			return false;
		}
		int tier = tier(player);
		return fluid.is(FluidTags.WATER) && tier >= TEMPEST || fluid.is(FluidTags.LAVA) && tier >= LIGHTSPEED;
	}

	public static void init() {
		ServerTickEvents.END_SERVER_TICK.register(server -> {
			for (ServerPlayer player : server.getPlayerList().getPlayers()) {
				Vec3 pos = player.position();
				Vec3 last = LAST_POS.put(player, pos);
				int tier = tier(player);
				if (tier < TEMPEST || last == null || !player.isSprinting() || player.isSpectator()) {
					continue;
				}
				double dx = pos.x - last.x;
				double dz = pos.z - last.z;
				if (dx * dx + dz * dz < TRAIL_SPEED * TRAIL_SPEED) {
					continue;
				}
				ServerLevel level = player.level();
				level.sendParticles(ParticleTypes.ELECTRIC_SPARK, pos.x, pos.y + 0.6, pos.z, tier - 1, 0.25, 0.4, 0.25, 0.05);
				int color = (tier >= LIGHTSPEED ? EmblemRarity.LEGENDARY : EmblemRarity.EPIC).color();
				if (tier >= 4) {
					level.sendParticles(new DustParticleOptions(color, 1.2F), last.x, last.y + 0.9, last.z, 4, 0.15, 0.45, 0.15, 0.0);
				}
			}
		});
	}
}
