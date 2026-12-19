package org.roview.randywinterclassic26.mixin;

import net.minecraft.core.Holder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.Enchantments;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import org.roview.randywinterclassic26.power.LuckPower;

/** Luck Charms: the wearer counts as having Looting X (Super: XX) for mob drops (the loot tables ask the killer's equipment level here). */
@Mixin(EnchantmentHelper.class)
abstract class EnchantmentHelperMixin {
	@Inject(method = "getEnchantmentLevel(Lnet/minecraft/core/Holder;Lnet/minecraft/world/entity/LivingEntity;)I", at = @At("RETURN"), cancellable = true)
	private static void randywinterclassic26$luckCharmLooting(Holder<Enchantment> enchantment, LivingEntity entity, CallbackInfoReturnable<Integer> cir) {
		if (entity instanceof Player player && enchantment.is(Enchantments.LOOTING)) {
			int luck = LuckPower.luckLevel(player);
			if (luck > cir.getReturnValueI()) {
				cir.setReturnValue(luck);
			}
		}
	}
}
