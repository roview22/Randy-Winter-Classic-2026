package org.roview.randywinterclassic26.client.mixin;

import net.minecraft.client.gui.screens.inventory.AbstractRecipeBookScreen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import org.roview.randywinterclassic26.client.SatchelPanel;

/** A click on the satchel panel isn't "outside the inventory", which would throw the held stack away. */
@Mixin(AbstractRecipeBookScreen.class)
abstract class SatchelClickMixin {
	@Inject(method = "hasClickedOutside", at = @At("RETURN"), cancellable = true)
	private void randywinterclassic26$satchel(double mouseX, double mouseY, CallbackInfoReturnable<Boolean> cir) {
		if (cir.getReturnValue() && (Object) this instanceof InventoryScreen
				&& SatchelPanel.contains((AbstractContainerScreenAccessor) this, mouseX, mouseY)) {
			cir.setReturnValue(false);
		}
	}
}
