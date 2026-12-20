package org.roview.randywinterclassic26.client.mixin;

import net.minecraft.client.player.AbstractClientPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import org.roview.randywinterclassic26.client.speed.RivalClient;
import org.roview.randywinterclassic26.power.RivalPower;
import org.roview.randywinterclassic26.power.ViltrumiteFlight;

/** Field of view stretches with flight speed; speed charms cap vanilla's speed FOV. */
@Mixin(AbstractClientPlayer.class)
abstract class AbstractClientPlayerMixin {
	/** Mimic Charm: wear the copied player's skin, for everyone but X-Ray wearers. */
	@Inject(method = "getSkin", at = @At("RETURN"), cancellable = true)
	private void randywinterclassic26$mimicSkin(CallbackInfoReturnable<net.minecraft.world.entity.player.PlayerSkin> cir) {
		var skin = org.roview.randywinterclassic26.client.MorphClient.mimicSkin((AbstractClientPlayer) (Object) this);
		if (skin != null) {
			cir.setReturnValue(skin);
		}
	}

	@Inject(method = "getFieldOfViewModifier", at = @At("RETURN"), cancellable = true)
	private void randywinterclassic26$speedFov(boolean firstPerson, float effectScale, CallbackInfoReturnable<Float> cir) {
		AbstractClientPlayer self = (AbstractClientPlayer) (Object) this;
		if (ViltrumiteFlight.isFlying(self)) {
			float speedShare = (float) Math.min(self.getDeltaMovement().length() / ViltrumiteFlight.MAX_SPEED, 1.0);
			cir.setReturnValue(Math.min(cir.getReturnValueF(), 1.0F) * (1.0F + speedShare * 0.4F));
		} else if (RivalPower.wears(self)) {
			float speedShare = (float) Math.min(RivalClient.runSpeed() / RivalClient.GEAR_SPEEDS[2], 1.0);
			cir.setReturnValue(Math.min(cir.getReturnValueF(), 1.0F) * (1.0F + speedShare * 0.35F * effectScale));
		} else if (ViltrumiteFlight.isViltrumite(self)) {
			// Vanilla widens FOV with the speed attribute; at speedster speeds that becomes a fisheye tunnel. Cap it.
			cir.setReturnValue(Math.min(cir.getReturnValueF(), 1.0F + 0.25F * effectScale));
		}
	}
}
