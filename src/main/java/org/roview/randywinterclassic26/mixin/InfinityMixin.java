package org.roview.randywinterclassic26.mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import org.roview.randywinterclassic26.power.InfinityPower;

/** Infinity Charm: your own experience comes back before death drops it, and keeps growing while set aside. */
@Mixin(ServerPlayer.class)
abstract class InfinityMixin {
	@Inject(method = "die", at = @At("HEAD"))
	private void randywinterclassic26$restoreBeforeDrops(DamageSource source, CallbackInfo ci) {
		InfinityPower.restore((ServerPlayer) (Object) this);
	}

	@WrapMethod(method = "giveExperiencePoints")
	private void randywinterclassic26$gainWhileInfinite(int points, Operation<Void> original) {
		if (!InfinityPower.gain((ServerPlayer) (Object) this, () -> original.call(points))) {
			original.call(points);
		}
	}
}
