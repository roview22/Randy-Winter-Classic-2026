package org.roview.randywinterclassic26.client.mixin;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.client.gui.screens.inventory.AbstractRecipeBookScreen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.world.inventory.InventoryMenu;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import org.roview.randywinterclassic26.client.render.EmblemSlotBackground;
import org.roview.randywinterclassic26.emblem.EmblemSlot;

/** The vanilla inventory texture has no emblem slot; draw its frame. */
@Mixin(InventoryScreen.class)
abstract class InventoryScreenMixin extends AbstractRecipeBookScreen<InventoryMenu> {
	private InventoryScreenMixin() {
		super(null, null, null, null);
	}

	@Inject(method = "extractBackground", at = @At("TAIL"))
	private void randywinterclassic26$drawEmblemSlot(GuiGraphicsExtractor graphics, CallbackInfo ci) {
		graphics.blitSprite(GuiPipeline.TEXTURED, EmblemSlotBackground.SLOT_SPRITE,
				this.leftPos + EmblemSlot.X - 1, this.topPos + EmblemSlot.Y - 1, 18, 18);
	}
}
