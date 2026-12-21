package org.roview.randywinterclassic26.mixin;

import java.util.function.BiConsumer;

import net.minecraft.core.Holder;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import org.roview.randywinterclassic26.power.ViltrumitePower;

/**
 * Shrimp Charm: a Viltrumite's armor is switched off (it stays on, but does nothing). Armor that is put on while the
 * charm is worn gives no attribute bonuses, and armor takes no wear from hits. The bonuses already given when the charm
 * goes on are taken away by ViltrumitePower.
 */
@Mixin(LivingEntity.class)
abstract class LivingEntityArmorMixin {
	@Redirect(method = "collectEquipmentChanges", at = @At(value = "INVOKE",
			target = "Lnet/minecraft/world/item/ItemStack;forEachModifier(Lnet/minecraft/world/entity/EquipmentSlot;Ljava/util/function/BiConsumer;)V"))
	private void randywinterclassic26$noArmorBonuses(ItemStack stack, EquipmentSlot slot, BiConsumer<Holder<Attribute>, AttributeModifier> consumer) {
		if (!slot.isArmor() || !ViltrumitePower.armorOff((LivingEntity) (Object) this)) {
			stack.forEachModifier(slot, consumer);
		}
	}

	@Inject(method = "doHurtEquipment", at = @At("HEAD"), cancellable = true)
	private void randywinterclassic26$noArmorWear(DamageSource source, float damage, EquipmentSlot[] slots, CallbackInfo ci) {
		if (ViltrumitePower.armorOff((LivingEntity) (Object) this)) {
			ci.cancel();
		}
	}
}
