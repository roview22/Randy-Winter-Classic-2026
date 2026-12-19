package org.roview.randywinterclassic26.client.mixin;

import net.minecraft.client.player.AbstractClientPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import org.roview.randywinterclassic26.power.SpeedsterPower;
import org.roview.randywinterclassic26.power.ViltrumiteFlight;

/** Field of view stretches with flight speed; speedster charms cap vanilla's speed FOV. */
@Mixin(AbstractClientPlayer.class)
abstract class AbstractClientPlayerMixin {
	@Inject(method = "getFieldOfViewModifier", at = @At("RETURN"), cancellable = true)
	private void randywinterclassic26$speedFov(boolean firstPerson, float effectScale, CallbackInfoReturnable<Float> cir) {
		AbstractClientPlayer self = (AbstractClientPlayer) (Object) this;
		if (ViltrumiteFlight.isFlying(self)) {
			float speedShare = (float) Math.min(self.getDeltaMovement().length() / ViltrumiteFlight.MAX_SPEED, 1.0);
			cir.setReturnValue(cir.getReturnValueF() * (1.0F + speedShare * 0.3F));
		} else if (SpeedsterPower.tier(self) > 0) {
			// Vanilla widens FOV with the speed attribute; at speedster speeds that becomes a fisheye tunnel. Cap it.
			cir.setReturnValue(Math.min(cir.getReturnValueF(), 1.0F + 0.25F * effectScale));
		}
	}
}
