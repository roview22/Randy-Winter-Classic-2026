package org.roview.randywinterclassic26.mixin;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.gamerules.GameRules;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import org.roview.randywinterclassic26.emblem.Emblem;

/** The emblem drops on death like the rest of the inventory (unless keepInventory is on). */
@Mixin(Player.class)
abstract class PlayerDropEquipmentMixin {
	@Inject(method = "dropEquipment", at = @At("TAIL"))
	private void randywinterclassic26$dropEmblem(ServerLevel level, CallbackInfo ci) {
		Player player = (Player) (Object) this;
		if (level.getGameRules().get(GameRules.KEEP_INVENTORY)) {
			return;
		}
		ItemStack emblem = Emblem.get(player);
		if (emblem.isEmpty()) {
			return;
		}
		Emblem.set(player, ItemStack.EMPTY);
		ItemEntity drop = player.createItemStackToDrop(emblem, true, false);
		if (drop != null) {
			level.addFreshEntity(drop);
		}
	}
}
