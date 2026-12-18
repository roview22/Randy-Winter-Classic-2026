package org.roview.randywinterclassic26.client.flight;

import java.util.ArrayList;
import java.util.List;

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
import org.roview.randywinterclassic26.power.ViltrumiteFlight;

/**
 * Jet-style flight for the local player. Movement is client-authoritative in Minecraft, so the physics live here;
 * the server validates smash/impact reports in ViltrumiteCombat.
 *
 * Controls (while flying, toggled by double-tapping jump as usual):
 * W thrust toward where you look, Sprint afterburner, S air brake, A/D strafe, Space/Shift up/down.
 */
public final class ClientViltrumiteFlight {
	private static int impactCooldown;

	private ClientViltrumiteFlight() {
	}

	/** @return true if this replaced vanilla travel. */
	public static boolean travel(LocalPlayer player, Vec3 input) {
		if (impactCooldown > 0) {
			impactCooldown--;
		}
		if (!ViltrumiteFlight.isFlying(player)) {
			return false;
		}

		Abilities abilities = player.getAbilities();
		Input keys = player.input.keyPresses;
		int vertical = (keys.jump() ? 1 : 0) - (keys.shift() ? 1 : 0);

		// LocalPlayer.aiStep already added the vanilla creative up/down push; undo it, we do our own.
		Vec3 velocity = player.getDeltaMovement().subtract(0, vertical * abilities.getFlyingSpeed() * 3.0F, 0);
		Vec3 look = player.getLookAngle();
		double forward = input.z;
		double strafe = input.x;

		if (forward > 0) {
			// Jet steering: sideways momentum bleeds off and is partly redirected along the nose.
			double along = velocity.dot(look);
			Vec3 parallel = look.scale(along);
			Vec3 sideways = velocity.subtract(parallel);
			Vec3 keptSideways = sideways.scale(ViltrumiteFlight.TURN_GRIP);
			double redirected = sideways.length() * (1 - ViltrumiteFlight.TURN_GRIP) * ViltrumiteFlight.TURN_EFFICIENCY;
			velocity = parallel.add(look.scale(redirected)).add(keptSideways);

			double accel = player.isSprinting() ? ViltrumiteFlight.BOOST_ACCEL : ViltrumiteFlight.CRUISE_ACCEL;
			velocity = velocity.add(look.scale(accel)).scale(ViltrumiteFlight.THRUST_DRAG);
		} else if (forward < 0) {
			velocity = velocity.scale(ViltrumiteFlight.BRAKE_DRAG);
		} else {
			velocity = velocity.scale(ViltrumiteFlight.COAST_DRAG);
		}

		if (strafe != 0) {
			float yaw = player.getYRot() * Mth.DEG_TO_RAD;
			velocity = velocity.add(strafe * Mth.cos(yaw) * ViltrumiteFlight.STRAFE_ACCEL, 0, strafe * Mth.sin(yaw) * ViltrumiteFlight.STRAFE_ACCEL);
		}
		if (vertical != 0) {
			velocity = velocity.add(0, vertical * ViltrumiteFlight.VERTICAL_ACCEL, 0);
		}

		double speed = velocity.length();
		if (speed > ViltrumiteFlight.MAX_SPEED) {
			velocity = velocity.scale(ViltrumiteFlight.MAX_SPEED / speed);
			speed = ViltrumiteFlight.MAX_SPEED;
		}
		if (speed < 1.0E-4) {
			velocity = Vec3.ZERO;
			speed = 0;
		}

		velocity = smashThrough(player, velocity, speed);

		Vec3 before = player.position();
		player.setDeltaMovement(velocity);
		player.move(MoverType.SELF, velocity);
		Vec3 moved = player.position().subtract(before);

		boolean hardHit = player.verticalCollision || (player.horizontalCollision && !player.minorHorizontalCollision);
		double lost = velocity.subtract(moved).length();
		if (hardHit && lost >= ViltrumiteFlight.IMPACT_MIN_SPEED && impactCooldown == 0) {
			impactCooldown = 10;
			ClientPlayNetworking.send(new ImpactPayload((float) lost));
		}
		return true;
	}

	/**
	 * Removes (locally, predicted) and reports the blocks in this tick's path, slowing down per block by its hardness.
	 * Unbreakable blocks are left alone so the player slams into them.
	 */
	private static Vec3 smashThrough(LocalPlayer player, Vec3 velocity, double speed) {
		if (speed < ViltrumiteFlight.SMASH_MIN_SPEED || velocity.y < -ViltrumiteFlight.DIVE_STEEPNESS * speed) {
			return velocity;
		}

		Level level = player.level();
		AABB path = player.getBoundingBox().expandTowards(velocity).inflate(0.05);
		List<BlockPos> smashed = new ArrayList<>();
		double remaining = speed;

		for (BlockPos pos : BlockPos.betweenClosed(path)) {
			if (smashed.size() >= ViltrumiteFlight.MAX_SMASH_PER_TICK || remaining < ViltrumiteFlight.SMASH_MIN_SPEED * 0.5) {
				break;
			}
			BlockState state = level.getBlockState(pos);
			if (state.isAir() || !ViltrumiteFlight.canSmash(state, level, pos)) {
				continue;
			}
			VoxelShape shape = state.getCollisionShape(level, pos);
			if (shape.isEmpty() || !shape.bounds().move(pos).intersects(path)) {
				continue;
			}
			remaining -= ViltrumiteFlight.smashCost(state, level, pos);
			BlockPos immutable = pos.immutable();
			smashed.add(immutable);
			level.setBlock(immutable, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL_IMMEDIATE);
		}

		if (smashed.isEmpty()) {
			return velocity;
		}
		ClientPlayNetworking.send(new SmashBlocksPayload(smashed));
		return velocity.scale(Math.max(remaining, 0) / speed);
	}
}
