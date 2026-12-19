package org.roview.randywinterclassic26.mixin;

import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import org.roview.randywinterclassic26.power.SatchelPower;

/** The satchel spills exactly when the inventory does (so not with keepInventory or the Keepsake Charm). */
@Mixin(Player.class)
abstract class SatchelDropMixin {
	@Inject(method = "dropEquipment", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/player/Inventory;dropAll()V"))
	private void randywinterclassic26$dropSatchel(CallbackInfo ci) {
		SatchelPower.dropAll((Player) (Object) this);
	}
}
