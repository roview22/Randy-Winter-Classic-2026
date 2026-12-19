package org.roview.randywinterclassic26.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import org.roview.randywinterclassic26.power.IcarusPower;

/** Icarus' Charm: being able to fly doesn't make a fall safe. */
@Mixin(Player.class)
abstract class PlayerFallMixin {
	@ModifyExpressionValue(method = "causeFallDamage",
			at = @At(value = "FIELD", target = "Lnet/minecraft/world/entity/player/Abilities;mayfly:Z"))
	private boolean randywinterclassic26$icarusFalls(boolean mayfly) {
		return mayfly && !IcarusPower.fallsStillHurt((Player) (Object) this);
	}
}
