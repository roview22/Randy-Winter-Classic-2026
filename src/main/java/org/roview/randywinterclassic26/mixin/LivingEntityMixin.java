package org.roview.randywinterclassic26.mixin;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import org.roview.randywinterclassic26.charm.ShrimpThrone;
import org.roview.randywinterclassic26.power.InvisibilityPower;
import org.roview.randywinterclassic26.power.PhoenixPower;
import org.roview.randywinterclassic26.power.ResistancePower;
import org.roview.randywinterclassic26.power.RivalPower;
import org.roview.randywinterclassic26.power.ViltrumitePower;

/** The Rival: sprint across water and lava. Resistance charms: less damage. Invisibility: mobs don't notice. */
@Mixin(LivingEntity.class)
abstract class LivingEntityMixin {
	@Inject(method = "canStandOnFluid", at = @At("HEAD"), cancellable = true)
	private void randywinterclassic26$speedsterFluidRunning(FluidState fluid, CallbackInfoReturnable<Boolean> cir) {
		if ((Object) this instanceof Player player && RivalPower.canRunOn(player, fluid)) {
			cir.setReturnValue(true);
		}
	}

	/** Players have no liquid collision shape at all, so standing on a fluid needs one. */
	@Inject(method = "getLiquidCollisionShape", at = @At("HEAD"), cancellable = true)
	private void randywinterclassic26$speedsterSurface(CallbackInfoReturnable<VoxelShape> cir) {
		if ((Object) this instanceof Player player && player.isSprinting() && !player.isSpectator() && RivalPower.wears(player)) {
			cir.setReturnValue(Shapes.block());
		}
	}

	@Inject(method = "getVisibilityPercent", at = @At("HEAD"), cancellable = true)
	private void randywinterclassic26$unnoticed(ServerLevel level, @Nullable Entity looker, CallbackInfoReturnable<Double> cir) {
		if (InvisibilityPower.isHidden((LivingEntity) (Object) this)) {
			cir.setReturnValue(0.0);
		}
	}

	/** No Totem of Undying saves the one Viltrumite (they fall instead: ShrimpThrone), and none is used up. */
	@Inject(method = "checkTotemDeathProtection", at = @At("HEAD"), cancellable = true)
	private void randywinterclassic26$noTotemForTheViltrumite(DamageSource source, CallbackInfoReturnable<Boolean> cir) {
		if ((Object) this instanceof ServerPlayer player && ShrimpThrone.bound(player)) {
			cir.setReturnValue(false);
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
