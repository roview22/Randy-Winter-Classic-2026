package org.roview.randywinterclassic26.client.mixin;

import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import org.roview.randywinterclassic26.charm.Charm;
import org.roview.randywinterclassic26.item.ModItems;

/** The "charm used" animation shows the Phoenix Charm when that is what saved the player. */
@Mixin(ClientPacketListener.class)
abstract class ClientPacketListenerMixin {
	@Inject(method = "findTotem", at = @At("RETURN"), cancellable = true)
	private static void randywinterclassic26$phoenixAnimation(Player player, CallbackInfoReturnable<ItemStack> cir) {
		if (cir.getReturnValue().is(Items.TOTEM_OF_UNDYING) && Charm.isWearing(player, ModItems.PHOENIX_CHARM)) {
			cir.setReturnValue(new ItemStack(ModItems.PHOENIX_CHARM));
		}
	}
}
