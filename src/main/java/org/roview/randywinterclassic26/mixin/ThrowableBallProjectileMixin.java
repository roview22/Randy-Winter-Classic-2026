package org.roview.randywinterclassic26.mixin;

import net.minecraft.world.entity.projectile.throwableitemprojectile.Snowball;
import net.minecraft.world.entity.projectile.throwableitemprojectile.ThrowableBallProjectile;
import net.minecraft.world.phys.EntityHitResult;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import org.roview.randywinterclassic26.power.ProjectilePowers;

/** Snowstorm Charm: the wearer's snowballs also slow and chill what they hit. */
@Mixin(ThrowableBallProjectile.class)
abstract class ThrowableBallProjectileMixin {
	@Inject(method = "onHitEntity", at = @At("TAIL"))
	private void randywinterclassic26$snowstormChill(EntityHitResult hitResult, CallbackInfo ci) {
		if ((Object) this instanceof Snowball snowball) {
			ProjectilePowers.chill(snowball, hitResult.getEntity());
		}
	}
}
