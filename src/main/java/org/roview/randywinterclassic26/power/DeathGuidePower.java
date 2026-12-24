package org.roview.randywinterclassic26.power;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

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
	private static final int NETHER_SCALE = 8;

	private DeathGuidePower() {
	}

	/**
	 * Where on the ground of the player's dimension the trail leads: the place of death, or, when one of the two is the
	 * Nether and the other the Overworld, the matching spot (8 blocks there per Nether block) to build a portal at.
	 * Null with no death recorded or no way to compare the dimensions (e.g. the End).
	 */
	public static @Nullable BlockPos target(Player player) {
		GlobalPos death = player.getLastDeathLocation().orElse(null);
		if (death == null) {
			return null;
		}
		ResourceKey<Level> here = player.level().dimension();
		BlockPos pos = death.pos();
		if (death.dimension().equals(here)) {
			return pos;
		}
		if (here == Level.OVERWORLD && death.dimension() == Level.NETHER) {
			return new BlockPos(pos.getX() * NETHER_SCALE, pos.getY(), pos.getZ() * NETHER_SCALE);
		}
		if (here == Level.NETHER && death.dimension() == Level.OVERWORLD) {
			return new BlockPos(Math.floorDiv(pos.getX(), NETHER_SCALE), pos.getY(), Math.floorDiv(pos.getZ(), NETHER_SCALE));
		}
		return null;
	}

	/** Whether the player died in a different dimension from the one they are in. */
	public static boolean diedElsewhere(Player player) {
		return player.getLastDeathLocation().map(death -> !death.dimension().equals(player.level().dimension())).orElse(false);
	}

	/** Points of the trail; empty with no death recorded, nowhere to point, or once there. */
	public static List<Vec3> trail(Player player) {
		BlockPos target = target(player);
		if (target == null) {
			return List.of();
		}
		Vec3 from = player.position().add(0, 1.0, 0);
		Vec3 delta = Vec3.atCenterOf(target).subtract(from);
		// From another dimension only the spot on the map means anything: heights don't carry over.
		if (diedElsewhere(player)) {
			delta = new Vec3(delta.x, 0.0, delta.z);
		}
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
