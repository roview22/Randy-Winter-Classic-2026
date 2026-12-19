package org.roview.randywinterclassic26.client.mixin;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import org.roview.randywinterclassic26.power.RivalPower;

/** Flashtime, on screen: the same entities crawl, so their client-side motion doesn't run ahead. */
@Mixin(ClientLevel.class)
abstract class ClientLevelMixin {
	@Inject(method = "tickNonPassenger", at = @At("HEAD"), cancellable = true)
	private void randywinterclassic26$flashtime(Entity entity, CallbackInfo ci) {
		if (RivalPower.skipTick(entity)) {
			ci.cancel();
		}
	}
}
