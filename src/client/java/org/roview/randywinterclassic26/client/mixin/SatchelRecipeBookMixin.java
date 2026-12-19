package org.roview.randywinterclassic26.client.mixin;

import net.minecraft.client.gui.screens.recipebook.RecipeBookComponent;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.inventory.RecipeBookMenu;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

import org.roview.randywinterclassic26.client.SatchelPanel;

/** The recipe book moves left along with the inventory (SatchelRecipeBookScreenMixin). */
@Mixin(RecipeBookComponent.class)
abstract class SatchelRecipeBookMixin {
	@Shadow
	@Final
	protected RecipeBookMenu menu;

	@Shadow
	private int screenWidth;

	@ModifyArg(method = "initVisuals", at = @At(value = "INVOKE",
			target = "Lnet/minecraft/client/gui/screens/recipebook/RecipeBookComponent;setPosition(II)V"), index = 0)
	private int randywinterclassic26$makeRoom(int x) {
		return this.menu instanceof InventoryMenu && this.screenWidth >= 379 ? x - SatchelPanel.shift(this.screenWidth) : x;
	}
}
