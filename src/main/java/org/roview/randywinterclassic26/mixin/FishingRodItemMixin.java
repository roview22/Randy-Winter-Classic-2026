package org.roview.randywinterclassic26.mixin;

import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.FishingRodItem;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

import org.roview.randywinterclassic26.item.ModItems;
import org.roview.randywinterclassic26.power.CommonPowers;

/** Angler Totem: casts as if the rod had two extra levels of Lure. */
@Mixin(FishingRodItem.class)
abstract class FishingRodItemMixin {
	@ModifyArg(method = "use", at = @At(value = "INVOKE",
			target = "Lnet/minecraft/world/entity/projectile/FishingHook;<init>(Lnet/minecraft/world/entity/player/Player;Lnet/minecraft/world/level/Level;II)V"),
			index = 3)
	private int randywinterclassic26$anglerLure(Player player, Level level, int luck, int lureSpeed) {
		return CommonPowers.wears(player, ModItems.ANGLER_TOTEM) ? lureSpeed + CommonPowers.ANGLER_LURE_TICKS : lureSpeed;
	}
}
