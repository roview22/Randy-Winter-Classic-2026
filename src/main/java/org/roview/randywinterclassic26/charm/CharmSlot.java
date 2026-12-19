package org.roview.randywinterclassic26.charm;

import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

import org.roview.randywinterclassic26.RandyWinterClassic26;

/** One of the nine charm slots. A charm only fits if the notch budget and the one-per-family rule allow it. */
public class CharmSlot extends Slot {
	public static final Identifier EMPTY_ICON = RandyWinterClassic26.id("container/slot/charm");

	private final CharmContainer charms;

	public CharmSlot(CharmContainer charms, int index, int x, int y) {
		super(charms, index, x, y, Slot.Section.CONTAINER);
		this.charms = charms;
	}

	@Override
	public boolean mayPlace(ItemStack itemStack) {
		return Charm.canEquip(this.charms.owner(), this.getContainerSlot(), itemStack);
	}

	@Override
	public int getMaxStackSize() {
		return 1;
	}

	@Override
	public Identifier getNoItemIcon() {
		return EMPTY_ICON;
	}

	@Override
	public Component getNarrationName() {
		return Component.translatable("slot.randywinterclassic26.charm");
	}
}
