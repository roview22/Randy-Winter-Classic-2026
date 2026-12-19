package org.roview.randywinterclassic26.charm;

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

/** The Charms menu: a row of nine charm slots above the player inventory (chest-like layout). */
public class CharmMenu extends AbstractContainerMenu {
	public static final MenuType<CharmMenu> TYPE = Registry.register(BuiltInRegistries.MENU, RandyWinterClassic26.id("charms"),
			new MenuType<>(CharmMenu::new, FeatureFlags.VANILLA_SET));
	public static final int UNLOCK_BUTTON = 0;
	public static final int CHARMS_Y = 18;
	/** Leaves a row between charms and inventory for the notch meter. */
	public static final int INVENTORY_Y = 67;

	public CharmMenu(int containerId, Inventory inventory) {
		super(TYPE, containerId);
		CharmContainer charms = new CharmContainer(inventory.player);
		for (int i = 0; i < Charm.SLOTS; i++) {
			this.addSlot(new CharmSlot(charms, i, 8 + i * 18, CHARMS_Y));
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
		boolean moved = slotIndex < Charm.SLOTS
				? this.moveItemStackTo(stack, Charm.SLOTS, this.slots.size(), true)
				: this.moveItemStackTo(stack, 0, Charm.SLOTS, false);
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
		return buttonId == UNLOCK_BUTTON && player instanceof ServerPlayer serverPlayer && Charm.tryUnlockNotch(serverPlayer);
	}

	@Override
	public boolean stillValid(Player player) {
		return true;
	}
}
