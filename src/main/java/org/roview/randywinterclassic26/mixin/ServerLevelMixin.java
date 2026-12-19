package org.roview.randywinterclassic26.mixin;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import org.roview.randywinterclassic26.power.RivalPower;

/** Flashtime: mobs, projectiles and items near the speedster crawl. */
@Mixin(ServerLevel.class)
abstract class ServerLevelMixin {
	@Inject(method = "tickNonPassenger", at = @At("HEAD"), cancellable = true)
	private void randywinterclassic26$flashtime(Entity entity, CallbackInfo ci) {
		if (RivalPower.skipTick(entity)) {
			ci.cancel();
		}
	}
}
