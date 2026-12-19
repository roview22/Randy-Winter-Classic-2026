package org.roview.randywinterclassic26.client.flight;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.player.Abilities;
import net.minecraft.world.entity.player.Input;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;

import org.roview.randywinterclassic26.network.ImpactPayload;
import org.roview.randywinterclassic26.network.SmashBlocksPayload;
import org.roview.randywinterclassic26.network.ViltrumiteMovePayload;
import org.roview.randywinterclassic26.power.ViltrumiteCombat;
import org.roview.randywinterclassic26.power.ViltrumiteFlight;

/**
 * Superman-style flight for the local player. Movement is client-authoritative in Minecraft, so the physics live here;
 * the server validates smash/impact reports in ViltrumiteCombat.
 *
 * Controls (flying is toggled by double-tapping jump as usual): hover in place; WASD drifts, Space/Shift up/down.
 * Hold Sprint to fly where you look, faster the longer it's held (cruise, supersonic, hypersonic).
 * The slam key dives straight down (ViltrumiteClient).
 */
public final class ClientViltrumiteFlight {
	private static final int SLAM_TIMEOUT = 100;
	private static int impactCooldown;
	private static int sprintTicks;
	private static int gear;
	/** Ticks spent in a slam dive; 0 when not slamming. */
	private static int slam;
	/** Whose state the fields above are: a respawn or a new world makes a new player, who starts fresh. */
	private static LocalPlayer owner;

	private ClientViltrumiteFlight() {
	}

	/** 0 when not sprint-flying, otherwise the gear (1 to 3). */
	public static int gear() {
		return gear;
	}

	public static void startSlam(LocalPlayer player) {
		if (slam == 0 && !player.onGround() && !player.isInWater() && ViltrumiteFlight.isViltrumite(player)) {
			slam = 1;
		}
	}

	/** @return true if this replaced vanilla travel. */
	public static boolean travel(LocalPlayer player, Vec3 input) {
		if (owner != player) {
			// Or dying mid-dive would slam again at the respawn point.
			owner = player;
			impactCooldown = sprintTicks = gear = slam = 0;
		}
		if (impactCooldown > 0) {
			impactCooldown--;
		}
		if (!ViltrumiteFlight.isViltrumite(player) || player.isSpectator() || player.isPassenger()) {
			slam = 0;
		}
		if (slam > 0) {
			return dive(player);
		}
		if (!ViltrumiteFlight.isFlying(player)) {
			sprintTicks = 0;
			gear = 0;
			return false;
		}

		Abilities abilities = player.getAbilities();
		Input keys = player.input.keyPresses;
		int vertical = (keys.jump() ? 1 : 0) - (keys.shift() ? 1 : 0);

		// LocalPlayer.aiStep already added the vanilla creative up/down push; undo it, we do our own.
		Vec3 velocity = player.getDeltaMovement().subtract(0, vertical * abilities.getFlyingSpeed() * 3.0F, 0);

		sprintTicks = keys.sprint() ? sprintTicks + 1 : 0;
		int newGear = sprintTicks == 0 ? 0
				: sprintTicks > ViltrumiteFlight.HYPERSONIC_AFTER ? 3
				: sprintTicks > ViltrumiteFlight.SUPERSONIC_AFTER ? 2 : 1;
		gear = newGear;

		Vec3 wanted;
		if (gear > 0) {
			wanted = player.getLookAngle().scale(ViltrumiteFlight.GEAR_SPEEDS[gear - 1]);
		} else {
			float yaw = player.getYRot() * Mth.DEG_TO_RAD;
			Vec3 drift = new Vec3(input.x * Mth.cos(yaw) - input.z * Mth.sin(yaw), 0, input.z * Mth.cos(yaw) + input.x * Mth.sin(yaw));
			wanted = drift.lengthSqr() > 1.0E-4 ? drift.normalize().scale(ViltrumiteFlight.HOVER_SPEED) : Vec3.ZERO;
		}
		wanted = wanted.add(0, vertical * ViltrumiteFlight.HOVER_SPEED, 0);
		double response = gear > 0 ? ViltrumiteFlight.THRUST_RESPONSE : ViltrumiteFlight.HOVER_RESPONSE;
		velocity = velocity.lerp(wanted, response);

		double speed = velocity.length();
		if (speed > ViltrumiteFlight.MAX_SPEED) {
			velocity = velocity.scale(ViltrumiteFlight.MAX_SPEED / speed);
			speed = ViltrumiteFlight.MAX_SPEED;
		}
		if (speed < 0.01) {
			velocity = Vec3.ZERO;
			speed = 0;
		}

		velocity = smashThrough(player, velocity, speed, gear > 0 ? wanted : Vec3.ZERO, gear);

		Vec3 before = player.position();
		player.setDeltaMovement(velocity);
		player.move(MoverType.SELF, velocity);
		Vec3 moved = player.position().subtract(before);

		if (gear > 0) {
			// Vanilla ends flight on touching the ground, which would stop a tunnel short.
			player.setOnGround(false);
		}

		boolean hardHit = player.verticalCollision || (player.horizontalCollision && !player.minorHorizontalCollision);
		double lost = velocity.subtract(moved).length();
		if (hardHit && lost >= ViltrumiteFlight.IMPACT_MIN_SPEED && impactCooldown == 0) {
			impactCooldown = 10;
			sprintTicks = 0;
			ClientPlayNetworking.send(new ImpactPayload((float) lost));
		}
		return true;
	}

	/** The slam: straight down until something stops us. */
	private static boolean dive(LocalPlayer player) {
		Vec3 velocity = new Vec3(0, -ViltrumiteFlight.SLAM_SPEED, 0);
		player.setDeltaMovement(velocity);
		player.move(MoverType.SELF, velocity);
		if (player.verticalCollision || player.onGround() || player.isInWater()) {
			slam = 0;
			sprintTicks = 0;
			impactCooldown = 10;
			player.setDeltaMovement(Vec3.ZERO);
			ClientPlayNetworking.send(new ViltrumiteMovePayload(ViltrumiteMovePayload.SLAM));
		} else if (++slam > SLAM_TIMEOUT) {
			slam = 0;
		}
		return true;
	}

	/**
	 * Removes (locally, predicted) and reports the blocks in this tick's path, slowing down per block by its hardness.
	 * Unbreakable blocks are left alone so the player slams into them. While sprinting ({@code thrust} is where the
	 * player is pushing) nothing breakable stops them: the path is cleared and they keep at least the smashing speed,
	 * even starting from rest against a wall.
	 */
	private static Vec3 smashThrough(LocalPlayer player, Vec3 velocity, double speed, Vec3 thrust, int gear) {
		if (!player.getAttachedOrElse(ViltrumiteCombat.MAY_SMASH, true)) {
			return velocity;
		}
		boolean powered = thrust.lengthSqr() > 1.0E-4;
		if (!powered && speed < ViltrumiteFlight.SMASH_MIN_SPEED) {
			return velocity;
		}
		Vec3 path = powered && speed < ViltrumiteFlight.SMASH_MIN_SPEED
				? thrust.normalize().scale(ViltrumiteFlight.SMASH_MIN_SPEED) : velocity;
		double pathSpeed = path.length();

		Level level = player.level();
		double padding = gear >= 2 || pathSpeed >= ViltrumiteFlight.SONIC_BOOM_SPEED ? ViltrumiteFlight.TUNNEL_PADDING : 0.05;
		List<BlockPos> smashed = new ArrayList<>();
		Set<BlockPos> seen = new HashSet<>();
		double remaining = pathSpeed;

		// Walk the body along the path in half-block steps, so a fast diagonal doesn't clear a huge box.
		int steps = Mth.ceil(pathSpeed * 2);
		for (int step = 1; step <= steps; step++) {
			AABB body = player.getBoundingBox().move(path.scale((double) step / steps)).inflate(padding);
			for (BlockPos pos : BlockPos.betweenClosed(body)) {
				if (smashed.size() >= ViltrumiteFlight.MAX_SMASH_PER_TICK
						|| (!powered && remaining < ViltrumiteFlight.SMASH_MIN_SPEED) || !seen.add(pos.immutable())) {
					continue;
				}
				BlockState state = level.getBlockState(pos);
				if (!ViltrumiteFlight.canSmash(state, level, pos)) {
					continue;
				}
				remaining -= ViltrumiteFlight.smashCost(state, level, pos);
				BlockPos immutable = pos.immutable();
				smashed.add(immutable);
				level.setBlock(immutable, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL_IMMEDIATE);
			}
		}

		if (smashed.isEmpty()) {
			return velocity;
		}
		ClientPlayNetworking.send(new SmashBlocksPayload(smashed));
		double kept = Math.max(remaining, powered ? ViltrumiteFlight.SMASH_MIN_SPEED : 0);
		return path.scale(kept / pathSpeed);
	}
}
