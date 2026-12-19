package org.roview.randywinterclassic26.power;

import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Player;

import org.roview.randywinterclassic26.charm.Charm;
import org.roview.randywinterclassic26.item.ModItems;
import org.roview.randywinterclassic26.network.DoubleJumpPayload;

/**
 * Wings Charm: one extra jump in mid-air, which restarts the fall. Movement is client-authoritative, so the client
 * does the jump and counts it (LocalPlayerMixin); the server is told so it can forgive the fall so far.
 */
public final class DoubleJumpPower {
	private DoubleJumpPower() {
	}

	public static void init() {
		PayloadTypeRegistry.serverboundPlay().register(DoubleJumpPayload.TYPE, DoubleJumpPayload.CODEC);
		ServerPlayNetworking.registerGlobalReceiver(DoubleJumpPayload.TYPE, (payload, context) -> onDoubleJump(context.player()));
	}

	/** Whether {@code player} is somewhere a mid-air jump makes sense (not whether it's been used up). */
	public static boolean canDoubleJump(Player player) {
		return Charm.isWearing(player, ModItems.WINGS_CHARM) && player.isAlive() && !player.onGround() && !isGrounded(player)
				&& !player.isFallFlying()
				&& IcarusPower.state(player) != IcarusPower.FALLING;
	}

	/** Standing on, swimming in, holding or riding something (or flying): the extra jump comes back. */
	public static boolean isGrounded(Player player) {
		return player.onGround() || player.isInLiquid() || player.onClimbable() || player.isPassenger()
				|| player.getAbilities().flying || player.isSpectator();
	}

	/**
	 * The server's half of a double jump. It doesn't check the ground: under lag the server's idea of where the
	 * player is can trail the client's, and refusing then would turn a saved fall into a death.
	 */
	public static void onDoubleJump(ServerPlayer player) {
		if (!Charm.isWearing(player, ModItems.WINGS_CHARM) || !player.isAlive() || player.isSpectator() || player.isPassenger()
				|| IcarusPower.state(player) == IcarusPower.FALLING) {
			return;
		}
		player.resetFallDistance();
		player.level().playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.BREEZE_JUMP, SoundSource.PLAYERS, 0.6F, 1.4F);
		player.level().sendParticles(ParticleTypes.CLOUD, player.getX(), player.getY(), player.getZ(), 8, 0.3, 0.05, 0.3, 0.02);
	}
}
