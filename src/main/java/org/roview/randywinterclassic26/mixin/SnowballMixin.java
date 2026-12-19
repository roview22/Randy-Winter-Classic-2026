package org.roview.randywinterclassic26.mixin;

import net.minecraft.world.entity.projectile.throwableitemprojectile.Snowball;
import net.minecraft.world.phys.EntityHitResult;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import org.roview.randywinterclassic26.power.ProjectilePowers;

/** Snowstorm Charm: the wearer's snowballs deal real damage. */
@Mixin(Snowball.class)
abstract class SnowballMixin {
	@Inject(method = "getDamage", at = @At("RETURN"), cancellable = true)
	private void randywinterclassic26$snowstormDamage(EntityHitResult hitResult, CallbackInfoReturnable<Integer> cir) {
		if (ProjectilePowers.isSnowstorm((Snowball) (Object) this)) {
			cir.setReturnValue(Math.max(cir.getReturnValueI(), (int) ProjectilePowers.SNOWBALL_DAMAGE));
		}
	}
}
