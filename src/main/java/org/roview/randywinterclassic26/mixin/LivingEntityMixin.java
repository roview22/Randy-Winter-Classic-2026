package org.roview.randywinterclassic26.mixin;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.material.FluidState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import org.roview.randywinterclassic26.power.SpeedsterPower;

/** Speedster charms: sprint across water (and lava, with the Lightspeed Charm). */
@Mixin(LivingEntity.class)
abstract class LivingEntityMixin {
	@Inject(method = "canStandOnFluid", at = @At("HEAD"), cancellable = true)
	private void randywinterclassic26$speedsterFluidRunning(FluidState fluid, CallbackInfoReturnable<Boolean> cir) {
		if ((Object) this instanceof Player player && SpeedsterPower.canRunOn(player, fluid)) {
			cir.setReturnValue(true);
		}
	}
}
