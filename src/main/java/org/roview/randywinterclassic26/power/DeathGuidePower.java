package org.roview.randywinterclassic26.power;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.core.GlobalPos;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

/**
 * Remembrance Charm: a trail pointing to where you last died. Vanilla already tracks that and tells your client, so
 * only your client draws it (DeathGuide); this is the geometry.
 */
public final class DeathGuidePower {
	/** How far ahead of the player the trail reaches. */
	public static final double LENGTH = 8.0;
	public static final double SPACING = 0.7;
	/** This close, you've arrived and the trail goes away. */
	public static final double ARRIVED = 3.0;

	private DeathGuidePower() {
	}

	/** Points of the trail; empty with no death recorded, in another dimension, or once there. */
	public static List<Vec3> trail(Player player) {
		GlobalPos death = player.getLastDeathLocation().orElse(null);
		if (death == null || !death.dimension().equals(player.level().dimension())) {
			return List.of();
		}
		Vec3 from = player.position().add(0, 1.0, 0);
		Vec3 delta = Vec3.atCenterOf(death.pos()).subtract(from);
		double distance = delta.length();
		if (distance <= ARRIVED) {
			return List.of();
		}
		Vec3 direction = delta.scale(1 / distance);
		List<Vec3> points = new ArrayList<>();
		for (double d = 1.5; d <= Math.min(LENGTH, distance); d += SPACING) {
			points.add(from.add(direction.scale(d)));
		}
		return points;
	}
}
