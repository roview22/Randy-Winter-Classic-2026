package org.roview.randywinterclassic26.power;

import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

import org.roview.randywinterclassic26.charm.Charm;
import org.roview.randywinterclassic26.item.ModItems;
import org.roview.randywinterclassic26.network.TeleportPayload;

/**
 * Enderman Charm: press the key to teleport onto the block you're looking at. From the side of a block you land on
 * top of it if there's room, else beside it; from underneath you land below it, never through to the far side.
 */
public final class EndermanPower {
	public static final double RANGE = 128.0;
	public static final int COOLDOWN_TICKS = 3 * 20;

	private EndermanPower() {
	}

	public static void init() {
		PayloadTypeRegistry.serverboundPlay().register(TeleportPayload.TYPE, TeleportPayload.CODEC);
		ServerPlayNetworking.registerGlobalReceiver(TeleportPayload.TYPE, (payload, context) -> teleport(context.player()));
	}

	/** Returns whether the player moved. */
	public static boolean teleport(ServerPlayer player) {
		if (!Charm.isWearing(player, ModItems.ENDERMAN_CHARM) || !player.isAlive() || player.isSpectator()
				|| Cooldowns.remainingTicks(player, Cooldowns.ENDERMAN) > 0) {
			return false;
		}
		Vec3 to = destination(player);
		if (to == null) {
			player.sendOverlayMessage(Component.translatable("gui.randywinterclassic26.teleport_nowhere"));
			return false;
		}
		ServerLevel level = player.level();
		effects(level, player.position());
		player.stopRiding();
		player.teleportTo(to.x, to.y, to.z);
		player.resetFallDistance();
		effects(level, to);
		Cooldowns.start(player, ModItems.ENDERMAN_CHARM, Cooldowns.ENDERMAN, COOLDOWN_TICKS);
		return true;
	}

	private static void effects(ServerLevel level, Vec3 at) {
		level.sendParticles(ParticleTypes.PORTAL, at.x, at.y + 1.0, at.z, 40, 0.3, 0.8, 0.3, 0.2);
		level.playSound(null, at.x, at.y, at.z, SoundEvents.ENDERMAN_TELEPORT, SoundSource.PLAYERS, 1.0F, 1.0F);
	}

	/** Where the player would land, or null if they aren't looking at a block with room by it. */
	public static @Nullable Vec3 destination(ServerPlayer player) {
		ServerLevel level = player.level();
		Vec3 eye = player.getEyePosition();
		Vec3 end = eye.add(player.getViewVector(1.0F).scale(RANGE));
		BlockHitResult hit = level.clip(new ClipContext(eye, end, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player));
		if (hit.getType() != HitResult.Type.BLOCK) {
			return null;
		}
		BlockPos pos = hit.getBlockPos();
		Direction face = hit.getDirection();
		if (face != Direction.DOWN) {
			var shape = level.getBlockState(pos).getCollisionShape(level, pos);
			Vec3 onTop = new Vec3(pos.getX() + 0.5, pos.getY() + shape.max(Direction.Axis.Y), pos.getZ() + 0.5);
			if (fits(player, onTop)) {
				return onTop;
			}
		}
		BlockPos beside = pos.relative(face);
		if (face == Direction.DOWN) {
			beside = beside.below();
		}
		Vec3 there = Vec3.atBottomCenterOf(beside);
		return fits(player, there) ? there : null;
	}

	private static boolean fits(ServerPlayer player, Vec3 at) {
		ServerLevel level = player.level();
		var box = player.getDimensions(net.minecraft.world.entity.Pose.STANDING).makeBoundingBox(at);
		return level.getWorldBorder().isWithinBounds(at.x, at.z) && level.noCollision(player, box);
	}
}
