package org.roview.randywinterclassic26.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import org.roview.randywinterclassic26.power.SatchelPower;

/** Pickups that don't fit the inventory go into the satchel. */
@Mixin(ItemEntity.class)
abstract class SatchelPickupMixin {
	@WrapOperation(method = "playerTouch", at = @At(value = "INVOKE",
			target = "Lnet/minecraft/world/entity/player/Inventory;add(Lnet/minecraft/world/item/ItemStack;)Z"))
	private boolean randywinterclassic26$overflow(Inventory inventory, ItemStack stack, Operation<Boolean> original,
			@Local(argsOnly = true) Player player) {
		boolean added = original.call(inventory, stack);
		return SatchelPower.insert(player, stack) || added;
	}
}
