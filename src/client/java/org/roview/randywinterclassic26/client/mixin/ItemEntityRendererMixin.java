package org.roview.randywinterclassic26.client.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import net.fabricmc.fabric.api.client.rendering.v1.FabricRenderState;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.ItemEntityRenderer;
import net.minecraft.client.renderer.entity.state.ItemEntityRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.item.ItemEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import org.roview.randywinterclassic26.client.render.DroppedEmblemEffects;
import org.roview.randywinterclassic26.emblem.RarityItem;

/** Dropped emblems render bigger, hover higher, and glow (full brightness). The shadow stays on the ground. */
@Mixin(ItemEntityRenderer.class)
abstract class ItemEntityRendererMixin {
	@Inject(method = "extractRenderState(Lnet/minecraft/world/entity/item/ItemEntity;Lnet/minecraft/client/renderer/entity/state/ItemEntityRenderState;F)V",
			at = @At("TAIL"))
	private void randywinterclassic26$extractEmblem(ItemEntity entity, ItemEntityRenderState state, float partialTicks, CallbackInfo ci) {
		boolean emblem = entity.getItem().getItem() instanceof RarityItem;
		((FabricRenderState) state).setData(DroppedEmblemEffects.IS_EMBLEM, emblem);
		if (emblem) {
			state.lightCoords = LightCoordsUtil.FULL_BRIGHT;
		}
	}

	@Inject(method = "submit(Lnet/minecraft/client/renderer/entity/state/ItemEntityRenderState;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;Lnet/minecraft/client/renderer/state/level/CameraRenderState;)V",
			at = @At(value = "INVOKE", target = "Lcom/mojang/blaze3d/vertex/PoseStack;translate(FFF)V", ordinal = 0, shift = At.Shift.AFTER))
	private void randywinterclassic26$floatAndGrow(ItemEntityRenderState state, PoseStack poseStack, SubmitNodeCollector collector, CameraRenderState camera, CallbackInfo ci) {
		if (Boolean.TRUE.equals(((FabricRenderState) state).getData(DroppedEmblemEffects.IS_EMBLEM))) {
			float hover = DroppedEmblemEffects.HOVER_HEIGHT + Mth.sin(state.ageInTicks / 20.0F) * 0.08F;
			poseStack.translate(0.0F, hover, 0.0F);
			poseStack.scale(DroppedEmblemEffects.SCALE, DroppedEmblemEffects.SCALE, DroppedEmblemEffects.SCALE);
		}
	}
}
