package org.roview.randywinterclassic26.mixin;

import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import org.roview.randywinterclassic26.power.MiningPower;

/** Super Mining Charm: everything breaks instantly, and counts as mined with the correct tool. */
@Mixin(Player.class)
abstract class PlayerMiningMixin {
	/** Override the final speed, ignoring every penalty. */
	@Inject(method = "getDestroySpeed", at = @At("RETURN"), cancellable = true)
	private void randywinterclassic26$superCharmInstaMine(BlockState state, CallbackInfoReturnable<Float> cir) {
		if (MiningPower.isInstaMiner((Player) (Object) this)) {
			cir.setReturnValue(MiningPower.INSTANT_SPEED);
		}
	}

	@Inject(method = "hasCorrectToolForDrops", at = @At("HEAD"), cancellable = true)
	private void randywinterclassic26$charmHarvestsAnything(BlockState state, CallbackInfoReturnable<Boolean> cir) {
		if (MiningPower.isInstaMiner((Player) (Object) this)) {
			cir.setReturnValue(true);
		}
	}
}
