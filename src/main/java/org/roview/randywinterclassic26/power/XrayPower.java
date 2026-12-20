package org.roview.randywinterclassic26.power;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.ambient.AmbientCreature;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.animal.fish.WaterAnimal;
import net.minecraft.world.entity.player.Player;

import org.roview.randywinterclassic26.charm.Charm;
import org.roview.randywinterclassic26.item.ModItems;

/**
 * X-Ray Charm: the wearer sees an outline, through walls, around nearby players and animals. It sees through
 * invisibility but not the Shroud Charm. Only the wearer's client draws it (MinecraftGlowMixin).
 */
public final class XrayPower {
	public static final double RANGE = 32.0;

	private XrayPower() {
	}

	public static boolean outlines(Player viewer, Entity target) {
		if (target == viewer || !Charm.isWearing(viewer, ModItems.XRAY_CHARM) || viewer.distanceToSqr(target) > RANGE * RANGE) {
			return false;
		}
		if (target instanceof Player other) {
			return !other.isSpectator() && !Charm.isWearing(other, ModItems.SHROUD_CHARM);
		}
		return target instanceof Animal || target instanceof WaterAnimal || target instanceof AmbientCreature;
	}
}
