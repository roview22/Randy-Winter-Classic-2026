package org.roview.randywinterclassic26.mixin;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import org.roview.randywinterclassic26.power.NecromancerPower;

/** Necromancer Charm: an undead mob can't pick its wearer as a target. */
@Mixin(Mob.class)
abstract class MobTargetMixin {
	@Inject(method = "setTarget", at = @At("HEAD"), cancellable = true)
	private void randywinterclassic26$spareNecromancers(@Nullable LivingEntity target, CallbackInfo ci) {
		if (NecromancerPower.spares((Mob) (Object) this, target)) {
			ci.cancel();
		}
	}
}
