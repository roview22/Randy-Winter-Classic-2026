package org.roview.randywinterclassic26.power;

import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.state.BlockState;

import org.roview.randywinterclassic26.emblem.Emblem;
import org.roview.randywinterclassic26.item.ModItems;

/**
 * Tuning numbers and rules for Viltrumite flight, shared by the client (which simulates movement)
 * and the server (which validates it and applies damage). All speeds are in blocks per tick (x20 = blocks/second).
 */
public final class ViltrumiteFlight {
	// --- Movement ---
	/** Thrust per tick while holding forward. Terminal speed is roughly accel / (1 - drag). */
	public static final double CRUISE_ACCEL = 0.05;
	/** Thrust per tick while sprinting (afterburner). */
	public static final double BOOST_ACCEL = 0.11;
	public static final double STRAFE_ACCEL = 0.035;
	public static final double VERTICAL_ACCEL = 0.06;
	/** Velocity kept per tick while thrusting / coasting. */
	public static final double THRUST_DRAG = 0.965;
	public static final double COAST_DRAG = 0.93;
	/** Velocity kept per tick while holding back (air brake). */
	public static final double BRAKE_DRAG = 0.8;
	/** Fraction of sideways velocity kept per tick while thrusting; the rest is turned toward the nose. */
	public static final double TURN_GRIP = 0.82;
	/** How much of the sideways velocity removed by turning is converted into forward speed. */
	public static final double TURN_EFFICIENCY = 0.6;
	public static final double MAX_SPEED = 3.2;

	// --- Smashing through blocks ---
	public static final double SMASH_MIN_SPEED = 1.0;
	/** Speed lost per block smashed: base + hardness * factor (stone ~0.025, obsidian ~0.5). */
	public static final double SMASH_COST_BASE = 0.01;
	public static final double SMASH_COST_PER_HARDNESS = 0.01;
	/** A dive steeper than this (downward share of velocity) slams into the ground instead of tunnelling. */
	public static final double DIVE_STEEPNESS = 0.8;
	public static final int MAX_SMASH_PER_TICK = 64;

	// --- Impacts and ramming ---
	/** Minimum velocity lost in a collision to cause a shockwave. */
	public static final double IMPACT_MIN_SPEED = 0.9;
	public static final double RAM_MIN_SPEED = 0.8;
	public static final double RAM_DAMAGE_PER_SPEED = 6.0;
	public static final double SONIC_BOOM_SPEED = 2.5;
	public static final double TRAIL_SPEED = 1.0;

	private ViltrumiteFlight() {
	}

	public static boolean isViltrumite(Player player) {
		return player.isHolding(ModItems.PINK_SHRIMP) || Emblem.isWearing(player, ModItems.PINK_SHRIMP);
	}

	/** Holding the shrimp and in (creative-style) flight mode, toggled with double-jump. */
	public static boolean isFlying(Player player) {
		return player.getAbilities().flying && !player.isSpectator() && !player.isPassenger() && isViltrumite(player);
	}

	/** Bedrock, barriers, portals and other unbreakable blocks stop a Viltrumite. */
	public static boolean canSmash(BlockState state, BlockGetter level, BlockPos pos) {
		return !state.isAir() && state.getDestroySpeed(level, pos) >= 0.0F;
	}

	public static double smashCost(BlockState state, BlockGetter level, BlockPos pos) {
		return SMASH_COST_BASE + state.getDestroySpeed(level, pos) * SMASH_COST_PER_HARDNESS;
	}
}
