package org.roview.randywinterclassic26.mixin;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.material.FluidState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import org.roview.randywinterclassic26.power.PhoenixPower;
import org.roview.randywinterclassic26.power.ResistancePower;
import org.roview.randywinterclassic26.power.SpeedsterPower;
import org.roview.randywinterclassic26.power.ViltrumitePower;

/** Speed charms: sprint across water (and lava, with the Super Speed Charm). Resistance charms: less damage. */
@Mixin(LivingEntity.class)
abstract class LivingEntityMixin {
	@Inject(method = "canStandOnFluid", at = @At("HEAD"), cancellable = true)
	private void randywinterclassic26$speedsterFluidRunning(FluidState fluid, CallbackInfoReturnable<Boolean> cir) {
		if ((Object) this instanceof Player player && SpeedsterPower.canRunOn(player, fluid)) {
			cir.setReturnValue(true);
		}
	}

	/** Phoenix Charm: cheat death before the vanilla Totem of Undying check (so a held totem isn't used up). */
	@Inject(method = "checkTotemDeathProtection", at = @At("HEAD"), cancellable = true)
	private void randywinterclassic26$phoenixRebirth(DamageSource source, CallbackInfoReturnable<Boolean> cir) {
		if ((Object) this instanceof ServerPlayer player && PhoenixPower.tryRebirth(player, source)) {
			cir.setReturnValue(true);
		}
	}

	/** Resistance charms: cut damage after armor, like the Resistance effect (and honoring the same bypass tags). */
	@Inject(method = "getDamageAfterMagicAbsorb", at = @At("RETURN"), cancellable = true)
	private void randywinterclassic26$resistanceCharm(DamageSource source, float damage, CallbackInfoReturnable<Float> cir) {
		if (!((Object) this instanceof Player player) || source.is(DamageTypeTags.BYPASSES_EFFECTS) || source.is(DamageTypeTags.BYPASSES_RESISTANCE)) {
			return;
		}
		float reduction = Math.max(ResistancePower.reduction(player), ViltrumitePower.reduction(player, source));
		if (reduction > 0.0F) {
			cir.setReturnValue(cir.getReturnValueF() * (1.0F - reduction));
		}
	}
}
