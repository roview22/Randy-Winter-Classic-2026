package org.roview.randywinterclassic26.mixin;

import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

import org.roview.randywinterclassic26.item.ModItems;
import org.roview.randywinterclassic26.power.CommonPowers;

/** Hearth and Sprinter Charms slow hunger; Wisdom Charm boosts XP. */
@Mixin(Player.class)
abstract class PlayerCommonCharmsMixin {
	@ModifyVariable(method = "causeFoodExhaustion", at = @At("HEAD"), argsOnly = true)
	private float randywinterclassic26$slowerHunger(float amount) {
		Player self = (Player) (Object) this;
		if (CommonPowers.wears(self, ModItems.HEARTH_CHARM)) {
			amount *= CommonPowers.HEARTH_EXHAUSTION;
		}
		if (self.isSprinting() && CommonPowers.wears(self, ModItems.SPRINTER_CHARM)) {
			amount *= CommonPowers.SPRINTER_EXHAUSTION;
		}
		return amount;
	}

	@ModifyVariable(method = "giveExperiencePoints", at = @At("HEAD"), argsOnly = true)
	private int randywinterclassic26$wisdomXp(int amount) {
		Player self = (Player) (Object) this;
		if (amount <= 0 || !CommonPowers.wears(self, ModItems.WISDOM_CHARM)) {
			return amount;
		}
		float boosted = amount * CommonPowers.WISDOM_XP;
		int whole = (int) boosted;
		// Keep the fractional part fair on small orbs: round up with that probability.
		return whole + (self.getRandom().nextFloat() < boosted - whole ? 1 : 0);
	}
}
