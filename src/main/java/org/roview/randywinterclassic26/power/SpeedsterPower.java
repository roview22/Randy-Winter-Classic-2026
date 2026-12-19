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
 * Speed totems. Speed, step height and attack speed are emblem attributes (ModItems); this class adds:
 * running on water (Speed Totem and up) and lava (Super Speed Totem) while sprinting, and a lightning trail.
 * Hooks: LivingEntityMixin (fluid running), AbstractClientPlayerMixin (FOV cap).
 */
public final class SpeedsterPower {
	/** Speed Totem and up: water running and the trail. */
	public static final int WATER_RUNNER = 2;
	/** Super Speed Totem: lava running too. */
	public static final int LAVA_RUNNER = 3;
	/** Blocks per tick before the trail appears (normal sprinting is about 0.28). */
	private static final double TRAIL_SPEED = 0.35;

	private static final Map<ServerPlayer, Vec3> LAST_POS = new WeakHashMap<>();

	private SpeedsterPower() {
	}

	/** 0 if no speed totem is worn, else 1 (Basic), 2 (Speed Totem) or 3 (Super). */
	public static int tier(Player player) {
		Item worn = Emblem.get(player).getItem();
		if (worn == ModItems.BASIC_SPEED_TOTEM) return 1;
		if (worn == ModItems.SPEED_TOTEM) return 2;
		if (worn == ModItems.SUPER_SPEED_TOTEM) return 3;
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
				int color = (tier >= LAVA_RUNNER ? EmblemRarity.LEGENDARY : EmblemRarity.EPIC).color();
				if (tier >= 4) {
					level.sendParticles(new DustParticleOptions(color, 1.2F), last.x, last.y + 0.9, last.z, 4, 0.15, 0.45, 0.15, 0.0);
				}
			}
		});
	}
}
