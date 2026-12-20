package org.roview.randywinterclassic26.client.mixin;

import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import org.roview.randywinterclassic26.power.XrayPower;

/** X-Ray Charm: vanilla's glowing outline, for this player's eyes only. */
@Mixin(Minecraft.class)
abstract class MinecraftGlowMixin {
	@Shadow
	public LocalPlayer player;

	@Inject(method = "shouldEntityAppearGlowing", at = @At("HEAD"), cancellable = true)
	private void randywinterclassic26$xray(Entity entity, CallbackInfoReturnable<Boolean> cir) {
		if (this.player != null && XrayPower.outlines(this.player, entity)) {
			cir.setReturnValue(true);
		}
	}
}
