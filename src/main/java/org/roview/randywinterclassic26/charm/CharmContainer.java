package org.roview.randywinterclassic26.charm;

import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

/** A Container view of a player's nine charm slots (the attachment), so they can sit in a menu. */
public class CharmContainer implements Container {
	private final Player owner;

	public CharmContainer(Player owner) {
		this.owner = owner;
	}

	public Player owner() {
		return this.owner;
	}

	@Override
	public int getContainerSize() {
		return Charm.SLOTS;
	}

	@Override
	public boolean isEmpty() {
		return Charm.worn(this.owner).isEmpty();
	}

	@Override
	public ItemStack getItem(int slot) {
		return Charm.get(this.owner, slot);
	}

	@Override
	public ItemStack removeItem(int slot, int count) {
		ItemStack current = Charm.get(this.owner, slot);
		if (current.isEmpty() || count <= 0) {
			return ItemStack.EMPTY;
		}
		ItemStack rest = current.copy();
		ItemStack taken = rest.split(count);
		Charm.set(this.owner, slot, rest);
		return taken;
	}

	@Override
	public ItemStack removeItemNoUpdate(int slot) {
		ItemStack current = Charm.get(this.owner, slot);
		Charm.set(this.owner, slot, ItemStack.EMPTY);
		return current;
	}

	@Override
	public void setItem(int slot, ItemStack itemStack) {
		Charm.set(this.owner, slot, itemStack);
	}

	@Override
	public int getMaxStackSize() {
		return 1;
	}

	/** Re-set copies so in-place changes to a stack get saved and synced. */
	@Override
	public void setChanged() {
		for (int i = 0; i < Charm.SLOTS; i++) {
			Charm.set(this.owner, i, Charm.get(this.owner, i).copy());
		}
	}

	@Override
	public boolean stillValid(Player player) {
		return true;
	}

	@Override
	public void clearContent() {
		for (int i = 0; i < Charm.SLOTS; i++) {
			Charm.set(this.owner, i, ItemStack.EMPTY);
		}
	}
}
