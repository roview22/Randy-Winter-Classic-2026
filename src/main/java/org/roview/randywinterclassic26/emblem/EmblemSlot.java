package org.roview.randywinterclassic26.emblem;

import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

import org.roview.randywinterclassic26.RandyWinterClassic26;

/** One of the nine totem slots. A totem only fits if the notch budget and the one-per-family rule allow it. */
public class EmblemSlot extends Slot {
	public static final Identifier EMPTY_ICON = RandyWinterClassic26.id("container/slot/emblem");

	private final EmblemContainer totems;

	public EmblemSlot(EmblemContainer totems, int index, int x, int y) {
		super(totems, index, x, y, Slot.Section.CONTAINER);
		this.totems = totems;
	}

	@Override
	public boolean mayPlace(ItemStack itemStack) {
		return Emblem.canEquip(this.totems.owner(), this.getContainerSlot(), itemStack);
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
		return Component.translatable("slot.randywinterclassic26.emblem");
	}
}
