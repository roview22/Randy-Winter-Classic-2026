package org.roview.randywinterclassic26.client.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import net.minecraft.client.Camera;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import org.roview.randywinterclassic26.client.zoom.ZoomClient;

/** Zoom Charm: narrow the world's field of view (not the hand's). */
@Mixin(Camera.class)
public abstract class CameraMixin {
	@ModifyReturnValue(method = "calculateFov", at = @At("RETURN"))
	private float randywinterclassic26$zoom(float fov, float partialTicks) {
		return fov / ZoomClient.magnification(partialTicks);
	}
}
