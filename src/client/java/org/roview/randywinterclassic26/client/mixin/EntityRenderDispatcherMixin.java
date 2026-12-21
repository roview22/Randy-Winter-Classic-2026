package org.roview.randywinterclassic26.client.mixin;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRenderDispatcher;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import org.roview.randywinterclassic26.power.InvisibilityPower;
import org.roview.randywinterclassic26.power.XrayPower;

/**
 * Invisibility Charm: don't draw a hidden player at all, the wearer's own third-person view included (armor and held
 * items would show otherwise). Teammates who
 * may see invisible friends, spectators and X-Ray wearers still do.
 */
@Mixin(EntityRenderDispatcher.class)
abstract class EntityRenderDispatcherMixin {
	@Inject(method = "shouldRender", at = @At("HEAD"), cancellable = true)
	private <E extends Entity> void randywinterclassic26$hide(E entity, Frustum culler, double camX, double camY, double camZ,
			float partialTicks, CallbackInfoReturnable<Boolean> cir) {
		var viewer = Minecraft.getInstance().player;
		// The wearer too: in third person their own armor and held items would otherwise float in the air.
		// (The first-person hand is drawn separately and stays.)
		if (viewer != null && InvisibilityPower.isHidden(entity) && entity.isInvisibleTo(viewer)
				&& !XrayPower.outlines(viewer, entity)) {
			cir.setReturnValue(false);
		}
	}
}
