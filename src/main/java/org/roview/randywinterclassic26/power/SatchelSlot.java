package org.roview.randywinterclassic26.power;

import net.minecraft.world.Container;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

/** One satchel slot in the inventory menu; only there while a big enough satchel is worn. */
public class SatchelSlot extends Slot {
	private final Player owner;

	public SatchelSlot(Player owner, int index, int x, int y) {
		super(new Contents(owner), index, x, y, Slot.Section.CONTAINER);
		this.owner = owner;
	}

	@Override
	public boolean isActive() {
		return this.getContainerSlot() < SatchelPower.size(this.owner) && !this.owner.hasInfiniteMaterials();
	}

	@Override
	public boolean mayPlace(ItemStack stack) {
		return this.isActive();
	}

	@Override
	public boolean mayPickup(Player player) {
		return this.isActive();
	}

	/** The saved list, read each time: the menu is made before the player's data is loaded. */
	private record Contents(Player owner) implements Container {
		@Override
		public int getContainerSize() {
			return SatchelPower.SUPER_SLOTS;
		}

		@Override
		public boolean isEmpty() {
			return SatchelPower.contents(this.owner).stream().allMatch(ItemStack::isEmpty);
		}

		@Override
		public ItemStack getItem(int slot) {
			return SatchelPower.contents(this.owner).get(slot);
		}

		@Override
		public ItemStack removeItem(int slot, int count) {
			return ContainerHelper.removeItem(SatchelPower.contents(this.owner), slot, count);
		}

		@Override
		public ItemStack removeItemNoUpdate(int slot) {
			return ContainerHelper.takeItem(SatchelPower.contents(this.owner), slot);
		}

		@Override
		public void setItem(int slot, ItemStack stack) {
			SatchelPower.contents(this.owner).set(slot, stack);
		}

		@Override
		public void setChanged() {
		}

		@Override
		public boolean stillValid(Player player) {
			return true;
		}

		@Override
		public void clearContent() {
			SatchelPower.contents(this.owner).clear();
		}
	}
}
