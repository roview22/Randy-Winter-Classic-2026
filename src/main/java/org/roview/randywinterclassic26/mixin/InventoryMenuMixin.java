package org.roview.randywinterclassic26.mixin;

import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractCraftingMenu;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import org.roview.randywinterclassic26.emblem.EmblemSlot;

/** Adds the emblem slot to the player inventory, and lets shift-click move emblems into it. */
@Mixin(InventoryMenu.class)
abstract class InventoryMenuMixin extends AbstractCraftingMenu {
	private InventoryMenuMixin() {
		super(null, 0, 2, 2);
	}

	@Inject(method = "<init>", at = @At("TAIL"))
	private void randywinterclassic26$addEmblemSlot(Inventory inventory, boolean active, Player owner, CallbackInfo ci) {
		this.addSlot(new EmblemSlot(owner));
	}

	@Inject(method = "quickMoveStack", at = @At("HEAD"), cancellable = true)
	private void randywinterclassic26$quickMoveToEmblem(Player player, int slotIndex, CallbackInfoReturnable<ItemStack> cir) {
		// Only from the main inventory / hotbar (9..44) or offhand (45); taking out of the emblem slot uses vanilla logic.
		if (slotIndex < 9 || slotIndex >= EmblemSlot.MENU_INDEX) {
			return;
		}
		Slot from = this.slots.get(slotIndex);
		Slot emblem = this.slots.get(EmblemSlot.MENU_INDEX);
		if (!from.hasItem() || emblem.hasItem() || !emblem.mayPlace(from.getItem())) {
			return;
		}
		ItemStack stack = from.getItem();
		ItemStack original = stack.copy();
		if (this.moveItemStackTo(stack, EmblemSlot.MENU_INDEX, EmblemSlot.MENU_INDEX + 1, false)) {
			if (stack.isEmpty()) {
				from.setByPlayer(ItemStack.EMPTY, original);
			} else {
				from.setChanged();
			}
			cir.setReturnValue(original);
		}
	}
}
