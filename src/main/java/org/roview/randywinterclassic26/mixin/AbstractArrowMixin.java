package org.roview.randywinterclassic26.mixin;

import net.minecraft.world.entity.projectile.arrow.AbstractArrow;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import org.roview.randywinterclassic26.power.ProjectilePowers;

/** Homing Charm steers arrows each tick; Explosive Arrow Charm detonates them where they land. */
@Mixin(AbstractArrow.class)
abstract class AbstractArrowMixin {
	@Shadow
	protected abstract boolean isInGround();

	@Inject(method = "tick", at = @At("HEAD"))
	private void randywinterclassic26$homing(CallbackInfo ci) {
		ProjectilePowers.steer((AbstractArrow) (Object) this, this.isInGround());
		ProjectilePowers.proximityFuse((AbstractArrow) (Object) this, this.isInGround());
	}

	@Inject(method = "onHitBlock", at = @At("TAIL"))
	private void randywinterclassic26$explodeOnBlock(BlockHitResult hitResult, CallbackInfo ci) {
		ProjectilePowers.explodeIfCharged((AbstractArrow) (Object) this, hitResult.getLocation());
	}

	@Inject(method = "onHitEntity", at = @At("TAIL"))
	private void randywinterclassic26$explodeOnEntity(EntityHitResult hitResult, CallbackInfo ci) {
		ProjectilePowers.explodeIfCharged((AbstractArrow) (Object) this, hitResult.getLocation());
	}
}
