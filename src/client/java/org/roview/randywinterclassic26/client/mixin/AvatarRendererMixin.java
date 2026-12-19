package org.roview.randywinterclassic26.client.mixin;

import net.fabricmc.fabric.api.client.rendering.v1.FabricRenderState;
import net.minecraft.client.renderer.entity.player.AvatarRenderer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.world.entity.Avatar;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import org.roview.randywinterclassic26.client.flight.SupermanPose;
import org.roview.randywinterclassic26.client.render.EmblemLayer;
import org.roview.randywinterclassic26.emblem.Emblem;

@Mixin(AvatarRenderer.class)
abstract class AvatarRendererMixin {
	@Inject(
			method = "extractRenderState(Lnet/minecraft/world/entity/Avatar;Lnet/minecraft/client/renderer/entity/state/AvatarRenderState;F)V",
			at = @At("TAIL"))
	private void randywinterclassic26$extractViltrumiteState(Avatar entity, AvatarRenderState state, float partialTicks, CallbackInfo ci) {
		FabricRenderState data = (FabricRenderState) state;
		ItemStackRenderState emblem = data.getData(EmblemLayer.EMBLEM);
		ItemStack emblemStack = entity instanceof Player player ? Emblem.displayed(player) : ItemStack.EMPTY;
		if (emblemStack.isEmpty()) {
			if (emblem != null) {
				emblem.clear();
			}
		} else {
			if (emblem == null) {
				emblem = new ItemStackRenderState();
				data.setData(EmblemLayer.EMBLEM, emblem);
			}
			((LivingEntityRendererAccessor) this).randywinterclassic26$getItemModelResolver()
					.updateForLiving(emblem, emblemStack, ItemDisplayContext.FIXED, entity);
		}

		// Fast-flying Viltrumites render body-first along their look direction, like elytra flight (visual only).
		if (entity instanceof Player player) {
			float ticks = SupermanPose.poseTicks(player, partialTicks);
			if (ticks > 0) {
				state.isFallFlying = true;
				state.fallFlyingTimeInTicks = ticks;
			}
		}
	}
}
