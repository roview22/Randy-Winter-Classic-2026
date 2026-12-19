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
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.phys.Vec3;

import org.roview.randywinterclassic26.charm.Charm;
import org.roview.randywinterclassic26.charm.CharmRarity;
import org.roview.randywinterclassic26.item.ModItems;

/**
 * Speed charms. Speed, step height and attack speed are charm attributes (ModItems); this class adds:
 * running on water (Speed Charm and up) and lava (Super Speed Charm) while sprinting, and a lightning trail.
 * Hooks: LivingEntityMixin (fluid running), AbstractClientPlayerMixin (FOV cap).
 */
public final class SpeedsterPower {
	/** Speed Charm and up: water running and the trail. */
	public static final int WATER_RUNNER = 2;
	/** Super Speed Charm: lava running too. */
	public static final int LAVA_RUNNER = 3;
	/** Blocks per tick before the trail appears (normal sprinting is about 0.28). */
	private static final double TRAIL_SPEED = 0.35;

	private static final Map<ServerPlayer, Vec3> LAST_POS = new WeakHashMap<>();

	private SpeedsterPower() {
	}

	/** 0 if no speed charm is worn, else 1 (Basic), 2 (Speed Charm) or 3 (Super). */
	public static int tier(Player player) {
		if (Charm.isWearing(player, ModItems.SUPER_SPEED_CHARM)) return 3;
		if (Charm.isWearing(player, ModItems.SPEED_CHARM)) return 2;
		if (Charm.isWearing(player, ModItems.BASIC_SPEED_CHARM)) return 1;
		return 0;
	}

	/** Runs on both client and server: the fluid becomes solid under a sprinting speedster. */
	public static boolean canRunOn(Player player, FluidState fluid) {
		if (!player.isSprinting() || player.isSpectator()) {
			return false;
		}
		int tier = tier(player);
		return fluid.is(FluidTags.WATER) && tier >= WATER_RUNNER || fluid.is(FluidTags.LAVA) && tier >= LAVA_RUNNER;
	}

	public static void init() {
		ServerTickEvents.END_SERVER_TICK.register(server -> {
			for (ServerPlayer player : server.getPlayerList().getPlayers()) {
				Vec3 pos = player.position();
				Vec3 last = LAST_POS.put(player, pos);
				int tier = tier(player);
				if (tier < WATER_RUNNER || last == null || !player.isSprinting() || player.isSpectator()) {
					continue;
				}
				double dx = pos.x - last.x;
				double dz = pos.z - last.z;
				if (dx * dx + dz * dz < TRAIL_SPEED * TRAIL_SPEED) {
					continue;
				}
				ServerLevel level = player.level();
				level.sendParticles(ParticleTypes.ELECTRIC_SPARK, pos.x, pos.y + 0.6, pos.z, tier - 1, 0.25, 0.4, 0.25, 0.05);
				int color = (tier >= LAVA_RUNNER ? CharmRarity.LEGENDARY : CharmRarity.EPIC).color();
				if (tier >= 4) {
					level.sendParticles(new DustParticleOptions(color, 1.2F), last.x, last.y + 0.9, last.z, 4, 0.15, 0.45, 0.15, 0.0);
				}
			}
		});
	}
}
