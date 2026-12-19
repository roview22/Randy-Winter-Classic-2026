package org.roview.randywinterclassic26.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.objectweb.asm.Opcodes;

import org.roview.randywinterclassic26.power.RivalPower;

/** The Rival: a phasing player has no collision, and doesn't get squeezed into a crawl inside walls. */
@Mixin(Player.class)
abstract class PlayerPhaseMixin {
	@Inject(method = "tick", at = @At(value = "FIELD", target = "Lnet/minecraft/world/entity/player/Player;noPhysics:Z",
			opcode = Opcodes.PUTFIELD, shift = At.Shift.AFTER))
	private void randywinterclassic26$phase(CallbackInfo ci) {
		Player player = (Player) (Object) this;
		if (RivalPower.isPhasing(player)) {
			player.noPhysics = true;
		}
	}

	@ModifyExpressionValue(method = "updatePlayerPose", at = @At(value = "INVOKE",
			target = "Lnet/minecraft/world/entity/player/Player;isSpectator()Z"))
	private boolean randywinterclassic26$standInWalls(boolean spectator) {
		return spectator || RivalPower.isPhasing((Player) (Object) this);
	}
}
