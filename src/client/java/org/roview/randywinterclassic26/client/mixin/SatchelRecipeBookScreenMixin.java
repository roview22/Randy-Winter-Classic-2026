package org.roview.randywinterclassic26.client.mixin;

import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.AbstractRecipeBookScreen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.gui.screens.recipebook.RecipeBookComponent;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.RecipeBookMenu;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import org.roview.randywinterclassic26.client.SatchelPanel;

/** With the recipe book open the inventory sits right of centre: move it back far enough for the satchel to fit. */
@Mixin(AbstractRecipeBookScreen.class)
abstract class SatchelRecipeBookScreenMixin<T extends RecipeBookMenu> extends AbstractContainerScreen<T> {
	@Shadow
	@Final
	private RecipeBookComponent<?> recipeBookComponent;

	private SatchelRecipeBookScreenMixin(T menu, Inventory inventory, Component title) {
		super(menu, inventory, title);
	}

	@Inject(method = "updateScreenPositions", at = @At(value = "INVOKE",
			target = "Lnet/minecraft/client/gui/screens/inventory/AbstractContainerScreen;updateScreenPositions()V"))
	private void randywinterclassic26$makeRoom(CallbackInfo ci) {
		if ((Object) this instanceof InventoryScreen && this.recipeBookComponent.isVisible() && !this.recipeBookComponent.isWidthTooNarrow()) {
			this.leftPos -= SatchelPanel.shift(this.width);
		}
	}
}
