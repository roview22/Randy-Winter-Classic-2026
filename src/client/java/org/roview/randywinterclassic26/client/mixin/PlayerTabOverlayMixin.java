package org.roview.randywinterclassic26.client.mixin;

import net.minecraft.client.gui.components.PlayerTabOverlay;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import org.roview.randywinterclassic26.client.TabCharmsClient;

/** Adds the charm icon and total to each name in the player list; the list sizes itself to the longer names. */
@Mixin(PlayerTabOverlay.class)
public class PlayerTabOverlayMixin {
	@Inject(method = "getNameForDisplay", at = @At("RETURN"), cancellable = true)
	private void randywinterclassic26$charms(PlayerInfo info, CallbackInfoReturnable<Component> callback) {
		callback.setReturnValue(TabCharmsClient.decorate(info.getProfile().id(), callback.getReturnValue()));
	}
}
