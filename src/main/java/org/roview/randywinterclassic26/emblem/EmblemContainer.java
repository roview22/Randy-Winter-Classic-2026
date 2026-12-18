package org.roview.randywinterclassic26.emblem;

import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

/** A one-slot Container view of a player's emblem attachment, so it can sit in the inventory menu. */
public class EmblemContainer implements Container {
	private final Player owner;

	public EmblemContainer(Player owner) {
		this.owner = owner;
	}

	@Override
	public int getContainerSize() {
		return 1;
	}

	@Override
	public boolean isEmpty() {
		return Emblem.get(this.owner).isEmpty();
	}

	@Override
	public ItemStack getItem(int slot) {
		return Emblem.get(this.owner);
	}

	@Override
	public ItemStack removeItem(int slot, int count) {
		ItemStack current = Emblem.get(this.owner);
		if (current.isEmpty() || count <= 0) {
			return ItemStack.EMPTY;
		}
		ItemStack taken = current.split(count);
		Emblem.set(this.owner, current.copy());
		return taken;
	}

	@Override
	public ItemStack removeItemNoUpdate(int slot) {
		ItemStack current = Emblem.get(this.owner);
		Emblem.set(this.owner, ItemStack.EMPTY);
		return current;
	}

	@Override
	public void setItem(int slot, ItemStack itemStack) {
		Emblem.set(this.owner, itemStack);
	}

	@Override
	public int getMaxStackSize() {
		return 1;
	}

	/** Re-set a copy so in-place changes to the stack get saved and synced. */
	@Override
	public void setChanged() {
		Emblem.set(this.owner, Emblem.get(this.owner).copy());
	}

	@Override
	public boolean stillValid(Player player) {
		return true;
	}

	@Override
	public void clearContent() {
		Emblem.set(this.owner, ItemStack.EMPTY);
	}
}
