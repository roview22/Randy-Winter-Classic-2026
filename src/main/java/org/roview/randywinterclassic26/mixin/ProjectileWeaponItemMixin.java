package org.roview.randywinterclassic26.mixin;

import net.minecraft.core.component.DataComponents;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Unit;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ProjectileWeaponItem;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import org.roview.randywinterclassic26.item.ModItems;
import org.roview.randywinterclassic26.power.CommonPowers;

/** Quiver Totem: sometimes a shot doesn't use an arrow (handled like Infinity: that arrow can't be picked up). */
@Mixin(ProjectileWeaponItem.class)
abstract class ProjectileWeaponItemMixin {
	@Inject(method = "useAmmo", at = @At("HEAD"), cancellable = true)
	private static void randywinterclassic26$quiverSave(ItemStack weapon, ItemStack projectile, LivingEntity holder, boolean forceInfinite,
			CallbackInfoReturnable<ItemStack> cir) {
		if (forceInfinite || projectile.isEmpty() || !(holder instanceof Player player) || !(holder.level() instanceof ServerLevel level)
				|| holder.hasInfiniteMaterials() || !CommonPowers.wears(player, ModItems.QUIVER_TOTEM)
				|| level.getRandom().nextFloat() >= CommonPowers.QUIVER_SAVE_CHANCE) {
			return;
		}
		ItemStack copy = projectile.copyWithCount(1);
		copy.set(DataComponents.INTANGIBLE_PROJECTILE, Unit.INSTANCE);
		cir.setReturnValue(copy);
	}
}
