package org.roview.randywinterclassic26.mixin;

import net.minecraft.server.network.ServerGamePacketListenerImpl;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.ModifyConstant;

import org.roview.randywinterclassic26.emblem.EmblemSlot;

/** Creative mode syncs inventory slots 1..45 by index; allow our emblem slot (46) too. */
@Mixin(ServerGamePacketListenerImpl.class)
abstract class ServerGamePacketListenerImplMixin {
	@ModifyConstant(method = "handleSetCreativeModeSlot", constant = @Constant(intValue = 45))
	private int randywinterclassic26$allowEmblemSlot(int lastSlot) {
		return EmblemSlot.MENU_INDEX;
	}
}
