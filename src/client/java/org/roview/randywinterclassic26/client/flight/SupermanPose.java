package org.roview.randywinterclassic26.client.flight;

import java.util.Map;
import java.util.WeakHashMap;

import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.player.Player;

import org.roview.randywinterclassic26.power.ViltrumiteFlight;

/**
 * Tracks how long each visible player has been in "fast flight" so the horizontal pose blends in and out.
 * Works for other players too: it only uses what every client can see (held item, airborne, speed).
 */
public final class SupermanPose {
	private static final double POSE_SPEED = 0.6;
	/** AvatarRenderState.fallFlyingScale() is fully horizontal at 10 ticks. */
	private static final float FULL = 10.0F;
	private static final Map<Player, Float> TICKS = new WeakHashMap<>();

	private SupermanPose() {
	}

	public static void init() {
		ClientTickEvents.END_CLIENT_TICK.register(SupermanPose::tick);
	}

	private static void tick(Minecraft minecraft) {
		if (minecraft.level == null) {
			TICKS.clear();
			return;
		}
		for (Player player : minecraft.level.players()) {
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

	public static float poseTicks(Player player, float partialTicks) {
		return TICKS.getOrDefault(player, 0.0F);
	}
}
