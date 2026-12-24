package org.roview.randywinterclassic26.power;

import net.minecraft.world.level.block.Block;
import net.minecraft.world.item.ItemStack;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.state.BlockState;

import org.roview.randywinterclassic26.charm.Charm;
import org.roview.randywinterclassic26.item.ModItems;

/**
 * Tuning numbers and rules for Viltrumite flight, shared by the client (which simulates movement)
 * and the server (which validates it and applies damage). All speeds are in blocks per tick (x20 = blocks/second).
 */
public final class ViltrumiteFlight {
	// --- Movement ---
	/** Top speed of each sprint gear: cruise, supersonic, hypersonic (24, 56 and 100 blocks a second). */
	public static final double[] GEAR_SPEEDS = {1.2, 2.8, 5.0};
	/** Ticks of holding sprint before shifting up into gear 2 and gear 3. */
	public static final int SUPERSONIC_AFTER = 30;
	public static final int HYPERSONIC_AFTER = 70;
	/** Drifting speed without sprint. */
	public static final double HOVER_SPEED = 0.55;
	/** Share of the gap to the wanted velocity closed each tick: speeding up and turning / stopping. */
	public static final double THRUST_RESPONSE = 0.16;
	public static final double HOVER_RESPONSE = 0.35;
	public static final double MAX_SPEED = 5.0;
	/** The ground slam's dive. */
	public static final double SLAM_SPEED = 4.5;

	// --- Smashing through blocks ---
	public static final double SMASH_MIN_SPEED = 1.0;
	/** Speed lost per block smashed: base + hardness * factor. */
	public static final double SMASH_COST_BASE = 0.002;
	public static final double SMASH_COST_PER_HARDNESS = 0.002;
	/** How much wider than the body the tunnel is from supersonic up. */
	public static final double TUNNEL_PADDING = 0.6;
	public static final int MAX_SMASH_PER_TICK = 256;
	/** Hardness beyond this doesn't slow them further, so obsidian doesn't stop them dead. */
	public static final float MAX_SMASH_HARDNESS = 5.0F;

	// --- Impacts and ramming ---
	/** Minimum velocity lost in a collision to cause a shockwave. */
	public static final double IMPACT_MIN_SPEED = 0.9;
	public static final double RAM_MIN_SPEED = 0.8;
	public static final double RAM_DAMAGE_PER_SPEED = 10.0;
	public static final double SONIC_BOOM_SPEED = 2.0;
	public static final double HYPER_BOOM_SPEED = 4.0;
	public static final double TRAIL_SPEED = 0.9;

	private ViltrumiteFlight() {
	}

	public static boolean isViltrumite(Player player) {
		return Charm.isWearing(player, ModItems.SHRIMP_CHARM);
	}

	/**
	 * Wearing the ordinary Shrimp Charm: the one Viltrumite, with the body to match. A Pure Shrimp gives flight,
	 * strength, speed and the moves, but no extra health, armor, resistance, healing or fire immunity, and no music.
	 */
	public static boolean isMighty(Player player) {
		return isViltrumite(player) && !Charm.isPure(player, ModItems.SHRIMP_CHARM);
	}

	/** Wearing the Shrimp Charm and in (creative-style) flight mode, toggled with double-jump. */
	public static boolean isFlying(Player player) {
		return player.getAbilities().flying && !player.isSpectator() && !player.isPassenger() && isViltrumite(player);
	}

	public static boolean canSmash(BlockState state, BlockGetter level, BlockPos pos) {
		// Everything One Shot erases, except that fluids are left alone: flight passes through them anyway.
		return !state.isAir() && !(state.getBlock() instanceof LiquidBlock) && state.getDestroySpeed(level, pos) >= 0.0F;
	}

	/**
	 * Breaks a block the way a player would, minus the tool: its drops pop out (and a container's contents spill),
	 * and fluids stay behind. No break effects, so a tunnel of hundreds of blocks doesn't bury the clients.
	 */
	public static void breakDropping(ServerLevel level, ServerPlayer player, BlockPos pos, BlockState state, BlockState replacement) {
		Block.dropResources(state, level, pos, state.hasBlockEntity() ? level.getBlockEntity(pos) : null, player, ItemStack.EMPTY);
		level.setBlock(pos, replacement, Block.UPDATE_ALL);
	}

	public static double smashCost(BlockState state, BlockGetter level, BlockPos pos) {
		return SMASH_COST_BASE + Math.min(state.getDestroySpeed(level, pos), MAX_SMASH_HARDNESS) * SMASH_COST_PER_HARDNESS;
	}
}
