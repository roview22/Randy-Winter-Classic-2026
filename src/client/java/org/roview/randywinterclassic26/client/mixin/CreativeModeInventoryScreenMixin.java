package org.roview.randywinterclassic26.client.mixin;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.CreativeModeTab;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import org.roview.randywinterclassic26.client.render.EmblemSlotBackground;
import org.roview.randywinterclassic26.emblem.EmblemSlot;

/** Places the emblem slot left of the offhand slot in the creative "Survival Inventory" tab and draws its frame. */
@Mixin(CreativeModeInventoryScreen.class)
abstract class CreativeModeInventoryScreenMixin extends AbstractContainerScreen<CreativeModeInventoryScreen.ItemPickerMenu> {
	private static final String SLOT_WRAPPER_INIT =
			"Lnet/minecraft/client/gui/screens/inventory/CreativeModeInventoryScreen$SlotWrapper;<init>(Lnet/minecraft/world/inventory/Slot;III)V";
	/** Creative offhand slot is at (35, 20). */
	private static final int CREATIVE_X = 17;
	private static final int CREATIVE_Y = 20;

	@Shadow
	private static CreativeModeTab selectedTab;

	private CreativeModeInventoryScreenMixin() {
		super(null, null, null);
	}

	@ModifyArg(method = "showTab", at = @At(value = "INVOKE", target = SLOT_WRAPPER_INIT), index = 2)
	private int randywinterclassic26$emblemX(Slot target, int index, int x, int y) {
		return index == EmblemSlot.MENU_INDEX ? CREATIVE_X : x;
	}

	@ModifyArg(method = "showTab", at = @At(value = "INVOKE", target = SLOT_WRAPPER_INIT), index = 3)
	private int randywinterclassic26$emblemY(Slot target, int index, int x, int y) {
		return index == EmblemSlot.MENU_INDEX ? CREATIVE_Y : y;
	}

	@Inject(method = "extractBackground", at = @At("TAIL"))
	private void randywinterclassic26$drawEmblemSlot(GuiGraphicsExtractor graphics, CallbackInfo ci) {
		if (selectedTab.getType() == CreativeModeTab.Type.INVENTORY) {
			graphics.blitSprite(GuiPipeline.TEXTURED, EmblemSlotBackground.SLOT_SPRITE,
					this.leftPos + CREATIVE_X - 1, this.topPos + CREATIVE_Y - 1, 18, 18);
		}
	}
}
