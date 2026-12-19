package org.roview.randywinterclassic26.client.flight;

import java.util.Map;
import java.util.WeakHashMap;

import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.player.Player;

import org.roview.randywinterclassic26.charm.Charm;
import org.roview.randywinterclassic26.item.ModItems;
import org.roview.randywinterclassic26.power.ViltrumiteFlight;

/**
 * Tracks how long each visible player has been in "fast flight" so the horizontal pose blends in and out.
 * Works for other players too: it only uses what every client can see (held item, airborne, speed).
 * Also says when a flyer's arms and legs should hang still instead of swinging as if walking.
 */
public final class SupermanPose {
	private static final double POSE_SPEED = 0.6;
	/** AvatarRenderState.fallFlyingScale() is fully horizontal at 10 ticks. */
	private static final float FULL = 10.0F;
	private static final Map<Player, Float> TICKS = new WeakHashMap<>();

	/** Longer than a jump, so someone flying is told apart from someone hopping. */
	private static final int AIRBORNE_AFTER = 15;
	private static final Map<Player, Integer> AIR_TICKS = new WeakHashMap<>();

	private SupermanPose() {
	}

	public static void init() {
		ClientTickEvents.END_CLIENT_TICK.register(SupermanPose::tick);
	}

	private static void tick(Minecraft minecraft) {
		if (minecraft.level == null) {
			TICKS.clear();
			AIR_TICKS.clear();
			return;
		}
		for (Player player : minecraft.level.players()) {
			if (player.onGround() || player.isInWater() || player.isPassenger()) {
				AIR_TICKS.remove(player);
			} else {
				AIR_TICKS.merge(player, 1, Integer::sum);
			}
			double dx = player.getX() - player.xo;
			double dy = player.getY() - player.yo;
			double dz = player.getZ() - player.zo;
			boolean fast = ViltrumiteFlight.isViltrumite(player) && !player.onGround()
					&& dx * dx + dy * dy + dz * dz > POSE_SPEED * POSE_SPEED;
			float current = TICKS.getOrDefault(player, 0.0F);
			float next = fast ? Math.min(current + 1.0F, FULL) : Math.max(current - 2.0F, 0.0F);
			if (next == 0) {
				TICKS.remove(player);
			} else {
				TICKS.put(player, next);
			}
		}
	}

	/** A Viltrumite or Icarus in the air. Only your own client knows about flying at once; others go by airtime. */
	public static boolean limbsStill(Player player) {
		if (!ViltrumiteFlight.isViltrumite(player) && !Charm.isWearing(player, ModItems.ICARUS_CHARM)) {
			return false;
		}
		return player.getAbilities().flying || AIR_TICKS.getOrDefault(player, 0) >= AIRBORNE_AFTER;
	}

	public static float poseTicks(Player player, float partialTicks) {
		return TICKS.getOrDefault(player, 0.0F);
	}
}
