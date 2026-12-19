package org.roview.randywinterclassic26.mixin;

import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import org.roview.randywinterclassic26.power.SatchelPower;
import org.roview.randywinterclassic26.power.SatchelSlot;

/** Adds the satchel slots after vanilla's, and lets shift-click move things into them. */
@Mixin(InventoryMenu.class)
abstract class InventoryMenuMixin extends AbstractContainerMenu {
	@Shadow
	@Final
	private Player owner;

	@Unique
	private int randywinterclassic26$first;

	private InventoryMenuMixin(@Nullable MenuType<?> type, int containerId) {
		super(type, containerId);
	}

	@Inject(method = "<init>", at = @At("TAIL"))
	private void randywinterclassic26$satchelSlots(Inventory inventory, boolean active, Player player, CallbackInfo ci) {
		this.randywinterclassic26$first = this.slots.size();
		for (int i = 0; i < SatchelPower.SUPER_SLOTS; i++) {
			this.addSlot(new SatchelSlot(player, i, SatchelPower.SLOT_X + i % SatchelPower.COLUMNS * 18,
					SatchelPower.SLOT_Y + i / SatchelPower.COLUMNS * 18));
		}
	}

	/** Shift-clicking in the main inventory sends the stack to the satchel, unless it's armor to put on. */
	@Inject(method = "quickMoveStack", at = @At("HEAD"), cancellable = true)
	private void randywinterclassic26$intoSatchel(Player player, int index, CallbackInfoReturnable<ItemStack> cir) {
		int size = SatchelPower.size(this.owner);
		if (index < 9 || index >= 36 || size == 0 || player.hasInfiniteMaterials()) {
			return;
		}
		Slot slot = this.slots.get(index);
		ItemStack stack = slot.getItem();
		if (stack.isEmpty() || (player.getEquipmentSlotForItem(stack).isArmor() && !player.hasItemInSlot(player.getEquipmentSlotForItem(stack)))) {
			return;
		}
		if (this.moveItemStackTo(stack, this.randywinterclassic26$first, this.randywinterclassic26$first + size, false)) {
			if (stack.isEmpty()) {
				slot.setByPlayer(ItemStack.EMPTY);
			} else {
				slot.setChanged();
			}
			cir.setReturnValue(ItemStack.EMPTY);
		}
	}
}
