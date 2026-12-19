package org.roview.randywinterclassic26.client.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.player.LocalPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import org.roview.randywinterclassic26.network.DoubleJumpPayload;
import org.roview.randywinterclassic26.power.DoubleJumpPower;

/** The Wings Charm's double jump. */
@Mixin(LocalPlayer.class)
public abstract class LocalPlayerMixin {
	@Unique
	private boolean randywinterclassic26$jumpUsed;

	@Inject(method = "aiStep", at = @At("HEAD"))
	private void randywinterclassic26$recharge(CallbackInfo ci) {
		if (DoubleJumpPower.isGrounded((LocalPlayer) (Object) this)) {
			this.randywinterclassic26$jumpUsed = false;
		}
	}

	/**
	 * Vanilla only tries to open an elytra on a fresh press of jump, which is exactly when to double jump. The double
	 * jump takes the first press in the air; the next one opens the elytra as usual.
	 */
	@WrapOperation(method = "aiStep", at = @At(value = "INVOKE",
			target = "Lnet/minecraft/client/player/LocalPlayer;tryToStartFallFlying()Z"))
	private boolean randywinterclassic26$doubleJump(LocalPlayer player, Operation<Boolean> original) {
		if (!this.randywinterclassic26$jumpUsed && DoubleJumpPower.canDoubleJump(player)) {
			this.randywinterclassic26$jumpUsed = true;
			player.jumpFromGround();
			ClientPlayNetworking.send(DoubleJumpPayload.INSTANCE);
			return false;
		}
		return original.call(player);
	}
}
