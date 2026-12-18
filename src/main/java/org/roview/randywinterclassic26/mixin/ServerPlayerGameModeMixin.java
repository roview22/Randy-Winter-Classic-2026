package org.roview.randywinterclassic26.mixin;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.ServerPlayerGameMode;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

import org.roview.randywinterclassic26.power.MiningPower;

/** Mining Totem: drops are calculated as if the tool had Silk Touch. The real tool is not changed. */
@Mixin(ServerPlayerGameMode.class)
abstract class ServerPlayerGameModeMixin {
	@Shadow
	@Final
	protected ServerPlayer player;

	@ModifyArg(method = "destroyBlock", at = @At(value = "INVOKE",
			target = "Lnet/minecraft/world/level/block/Block;playerDestroy(Lnet/minecraft/server/level/ServerLevel;Lnet/minecraft/server/level/ServerPlayer;Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/block/state/BlockState;Lnet/minecraft/world/level/block/entity/BlockEntity;Lnet/minecraft/world/item/ItemStack;)V"),
			index = 5)
	private ItemStack randywinterclassic26$silkTouchDrops(ItemStack destroyedWith) {
		return MiningPower.isMiner(this.player) ? MiningPower.withSilkTouch(this.player, destroyedWith) : destroyedWith;
	}
}
