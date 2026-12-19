package org.roview.randywinterclassic26.client.mixin;

import java.util.Collection;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import net.minecraft.client.gui.screens.inventory.EffectsInInventory;
import net.minecraft.world.effect.MobEffectInstance;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import org.roview.randywinterclassic26.power.MapPower;

/** Keep the map locks (MapPower) out of the inventory's effect list: they aren't something that happened to you. */
@Mixin(EffectsInInventory.class)
public abstract class EffectsInInventoryMixin {
	@ModifyExpressionValue(method = "extractRenderState", at = @At(value = "INVOKE",
			target = "Lnet/minecraft/client/player/LocalPlayer;getActiveEffects()Ljava/util/Collection;"))
	private Collection<MobEffectInstance> randywinterclassic26$hideMapLocks(Collection<MobEffectInstance> effects) {
		return effects.stream().filter(effect -> !MapPower.isOurLock(effect)).toList();
	}
}
