package org.roview.randywinterclassic26.client.mixin;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import org.roview.randywinterclassic26.client.SatchelPanel;

/** Draws the satchel's panel beside the inventory. */
@Mixin(InventoryScreen.class)
abstract class SatchelPanelMixin {
	@Inject(method = "extractBackground", at = @At("TAIL"))
	private void randywinterclassic26$satchel(GuiGraphicsExtractor graphics, CallbackInfo ci) {
		SatchelPanel.draw(graphics, (AbstractContainerScreenAccessor) this);
	}
}
