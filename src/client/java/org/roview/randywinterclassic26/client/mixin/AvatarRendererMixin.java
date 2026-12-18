package org.roview.randywinterclassic26.client.mixin;

import net.minecraft.client.renderer.entity.player.AvatarRenderer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.world.entity.Avatar;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import org.roview.randywinterclassic26.client.flight.SupermanPose;

/** Fast-flying Viltrumites render body-first along their look direction, like elytra flight (visual only). */
@Mixin(AvatarRenderer.class)
abstract class AvatarRendererMixin {
	@Inject(
			method = "extractRenderState(Lnet/minecraft/world/entity/Avatar;Lnet/minecraft/client/renderer/entity/state/AvatarRenderState;F)V",
			at = @At("TAIL"))
	private void randywinterclassic26$supermanPose(Avatar entity, AvatarRenderState state, float partialTicks, CallbackInfo ci) {
		if (entity instanceof Player player) {
			float ticks = SupermanPose.poseTicks(player, partialTicks);
			if (ticks > 0) {
				state.isFallFlying = true;
				state.fallFlyingTimeInTicks = ticks;
			}
		}
	}
}
