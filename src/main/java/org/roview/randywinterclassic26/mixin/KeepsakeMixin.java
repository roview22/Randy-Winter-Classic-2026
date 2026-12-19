package org.roview.randywinterclassic26.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import org.roview.randywinterclassic26.charm.Charm;
import org.roview.randywinterclassic26.item.ModItems;

/** Keepsake Charm: its wearer dies as if keepInventory were on, so no items or experience drop. */
@Mixin(Player.class)
abstract class KeepsakeMixin {
	@ModifyExpressionValue(method = {"dropEquipment", "getBaseExperienceReward"},
			at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/gamerules/GameRules;get(Lnet/minecraft/world/level/gamerules/GameRule;)Ljava/lang/Object;"))
	private Object randywinterclassic26$keepsake(Object keepInventory) {
		return Charm.isWearing((Player) (Object) this, ModItems.KEEPSAKE_CHARM) ? Boolean.TRUE : keepInventory;
	}
}
