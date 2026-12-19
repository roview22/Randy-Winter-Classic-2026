package org.roview.randywinterclassic26.client.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.client.MouseHandler;
import net.minecraft.client.ScrollWheelHandler;
import net.minecraft.client.player.LocalPlayer;
import org.joml.Vector2i;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import org.roview.randywinterclassic26.client.zoom.ZoomClient;

/** Zoom Charm: while zoomed, the mouse turns more slowly and the wheel changes the zoom. */
@Mixin(MouseHandler.class)
public abstract class MouseHandlerMixin {
	@WrapOperation(method = "turnPlayer", at = @At(value = "INVOKE",
			target = "Lnet/minecraft/client/player/LocalPlayer;turn(DD)V"))
	private void randywinterclassic26$steady(LocalPlayer player, double x, double y, Operation<Void> original) {
		float zoom = ZoomClient.magnification(1.0F);
		original.call(player, x / zoom, y / zoom);
	}

	@WrapOperation(method = "onScroll", at = @At(value = "INVOKE",
			target = "Lnet/minecraft/client/ScrollWheelHandler;onMouseScroll(DD)Lorg/joml/Vector2i;"))
	private Vector2i randywinterclassic26$scrollZoom(ScrollWheelHandler handler, double x, double y, Operation<Vector2i> original) {
		Vector2i wheel = original.call(handler, x, y);
		if (!ZoomClient.zooming()) {
			return wheel;
		}
		ZoomClient.scroll(wheel.y == 0 ? -wheel.x : wheel.y);
		return new Vector2i();
	}
}
