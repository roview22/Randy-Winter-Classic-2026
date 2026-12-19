package org.roview.randywinterclassic26.client.mixin;

import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import org.roview.randywinterclassic26.emblem.Emblem;
import org.roview.randywinterclassic26.item.ModItems;

/** The "totem used" animation shows the Phoenix Totem when that is what saved the player. */
@Mixin(ClientPacketListener.class)
abstract class ClientPacketListenerMixin {
	@Inject(method = "findTotem", at = @At("RETURN"), cancellable = true)
	private static void randywinterclassic26$phoenixAnimation(Player player, CallbackInfoReturnable<ItemStack> cir) {
		if (cir.getReturnValue().is(Items.TOTEM_OF_UNDYING) && Emblem.isWearing(player, ModItems.PHOENIX_TOTEM)) {
			cir.setReturnValue(new ItemStack(ModItems.PHOENIX_TOTEM));
		}
	}
}
