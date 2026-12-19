package org.roview.randywinterclassic26.emblem;

import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

/** A Container view of a player's nine totem slots (the attachment), so they can sit in a menu. */
public class EmblemContainer implements Container {
	private final Player owner;

	public EmblemContainer(Player owner) {
		this.owner = owner;
	}

	public Player owner() {
		return this.owner;
	}

	@Override
	public int getContainerSize() {
		return Emblem.SLOTS;
	}

	@Override
	public boolean isEmpty() {
		return Emblem.worn(this.owner).isEmpty();
	}

	@Override
	public ItemStack getItem(int slot) {
		return Emblem.get(this.owner, slot);
	}

	@Override
	public ItemStack removeItem(int slot, int count) {
		ItemStack current = Emblem.get(this.owner, slot);
		if (current.isEmpty() || count <= 0) {
			return ItemStack.EMPTY;
		}
		ItemStack rest = current.copy();
		ItemStack taken = rest.split(count);
		Emblem.set(this.owner, slot, rest);
		return taken;
	}

	@Override
	public ItemStack removeItemNoUpdate(int slot) {
		ItemStack current = Emblem.get(this.owner, slot);
		Emblem.set(this.owner, slot, ItemStack.EMPTY);
		return current;
	}

	@Override
	public void setItem(int slot, ItemStack itemStack) {
		Emblem.set(this.owner, slot, itemStack);
	}

	@Override
	public int getMaxStackSize() {
		return 1;
	}

	/** Re-set copies so in-place changes to a stack get saved and synced. */
	@Override
	public void setChanged() {
		for (int i = 0; i < Emblem.SLOTS; i++) {
			Emblem.set(this.owner, i, Emblem.get(this.owner, i).copy());
		}
	}

	@Override
	public boolean stillValid(Player player) {
		return true;
	}

	@Override
	public void clearContent() {
		for (int i = 0; i < Emblem.SLOTS; i++) {
			Emblem.set(this.owner, i, ItemStack.EMPTY);
		}
	}
}
