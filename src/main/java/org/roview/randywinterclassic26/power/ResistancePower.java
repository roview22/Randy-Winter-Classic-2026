package org.roview.randywinterclassic26.power;

import net.minecraft.world.entity.player.Player;

import org.roview.randywinterclassic26.charm.Charm;
import org.roview.randywinterclassic26.item.ModItems;

/**
 * Resistance charms: a flat cut to incoming damage, applied after armor like the Resistance effect
 * (and stacking with it); the Super tier also makes the wearer fireproof.
 * Hooks: LivingEntityMixin (damage), EntityMixin (fire). Extra hearts are charm attributes in ModItems.
 */
public final class ResistancePower {
	public static final float BASIC_REDUCTION = 0.15F;
	public static final float REDUCTION = 0.25F;
	public static final float SUPER_REDUCTION = 0.40F;

	private ResistancePower() {
	}

	/** Fraction of incoming damage removed, or 0. */
	public static float reduction(Player player) {
		if (Charm.isWearing(player, ModItems.SUPER_RESISTANCE_CHARM)) return SUPER_REDUCTION;
		if (Charm.isWearing(player, ModItems.RESISTANCE_CHARM)) return REDUCTION;
		if (Charm.isWearing(player, ModItems.BASIC_RESISTANCE_CHARM)) return BASIC_REDUCTION;
		return 0.0F;
	}

	/** Immune to fire and lava damage, and never shown burning. */
	public static boolean isFireproof(Player player) {
		return Charm.isWearing(player, ModItems.SUPER_RESISTANCE_CHARM) || ViltrumiteFlight.isViltrumite(player)
				|| (player.isSprinting() && RivalPower.wears(player));
	}
}
