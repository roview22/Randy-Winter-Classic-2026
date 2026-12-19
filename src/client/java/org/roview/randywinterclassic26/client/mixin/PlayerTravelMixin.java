package org.roview.randywinterclassic26.client.mixin;

import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import org.roview.randywinterclassic26.client.flight.ClientViltrumiteFlight;
import org.roview.randywinterclassic26.client.speed.RivalClient;

@Mixin(Player.class)
abstract class PlayerTravelMixin {
	@Inject(method = "travel", at = @At("HEAD"), cancellable = true)
	private void randywinterclassic26$viltrumiteTravel(Vec3 input, CallbackInfo ci) {
		if ((Object) this instanceof LocalPlayer player
				&& (ClientViltrumiteFlight.travel(player, input) || RivalClient.travel(player, input))) {
			ci.cancel();
		}
	}
}
