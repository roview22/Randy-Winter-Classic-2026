package org.roview.randywinterclassic26.emblem;

import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.flag.FeatureFlags;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

import org.roview.randywinterclassic26.RandyWinterClassic26;

/** The Totems menu: a row of nine totem slots above the player inventory (chest-like layout). */
public class TotemMenu extends AbstractContainerMenu {
	public static final MenuType<TotemMenu> TYPE = Registry.register(BuiltInRegistries.MENU, RandyWinterClassic26.id("totems"),
			new MenuType<>(TotemMenu::new, FeatureFlags.VANILLA_SET));
	public static final int UNLOCK_BUTTON = 0;
	public static final int TOTEMS_Y = 18;
	/** Leaves a row between totems and inventory for the notch meter. */
	public static final int INVENTORY_Y = 67;

	public TotemMenu(int containerId, Inventory inventory) {
		super(TYPE, containerId);
		EmblemContainer totems = new EmblemContainer(inventory.player);
		for (int i = 0; i < Emblem.SLOTS; i++) {
			this.addSlot(new EmblemSlot(totems, i, 8 + i * 18, TOTEMS_Y));
		}
		this.addStandardInventorySlots(inventory, 8, INVENTORY_Y);
	}

	static void init() {
		// Loading the class registers TYPE.
	}

	@Override
	public ItemStack quickMoveStack(Player player, int slotIndex) {
		Slot slot = this.slots.get(slotIndex);
		if (!slot.hasItem()) {
			return ItemStack.EMPTY;
		}
		ItemStack stack = slot.getItem();
		ItemStack original = stack.copy();
		boolean moved = slotIndex < Emblem.SLOTS
				? this.moveItemStackTo(stack, Emblem.SLOTS, this.slots.size(), true)
				: this.moveItemStackTo(stack, 0, Emblem.SLOTS, false);
		if (!moved) {
			return ItemStack.EMPTY;
		}
		if (stack.isEmpty()) {
			slot.setByPlayer(ItemStack.EMPTY, original);
		} else {
			slot.setChanged();
		}
		return original;
	}

	/** Button 0 (the next locked notch pip): unlock a notch. */
	@Override
	public boolean clickMenuButton(Player player, int buttonId) {
		return buttonId == UNLOCK_BUTTON && player instanceof ServerPlayer serverPlayer && Emblem.tryUnlockNotch(serverPlayer);
	}

	@Override
	public boolean stillValid(Player player) {
		return true;
	}
}
