package org.roview.randywinterclassic26.mixin;

import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

import org.roview.randywinterclassic26.power.ViltrumitePower;

/** Shrimp Charm: the enchantments on a Viltrumite's armor do nothing (Protection, Thorns, ...). */
@Mixin(EnchantmentHelper.class)
abstract class EnchantmentHelperArmorMixin {
	@Redirect(method = "runIterationOnEquipment(Lnet/minecraft/world/entity/LivingEntity;Lnet/minecraft/world/item/enchantment/EnchantmentHelper$EnchantmentInSlotVisitor;)V",
			at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/LivingEntity;getItemBySlot(Lnet/minecraft/world/entity/EquipmentSlot;)Lnet/minecraft/world/item/ItemStack;"))
	private static ItemStack randywinterclassic26$noArmorEnchantments(LivingEntity owner, EquipmentSlot slot) {
		return slot.isArmor() && ViltrumitePower.armorOff(owner) ? ItemStack.EMPTY : owner.getItemBySlot(slot);
	}
}
