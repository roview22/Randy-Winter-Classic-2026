package org.roview.randywinterclassic26.emblem;

import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

import org.roview.randywinterclassic26.RandyWinterClassic26;

public class EmblemSlot extends Slot {
	/** Index in InventoryMenu: vanilla ends at the offhand slot (45), so ours is appended after it. */
	public static final int MENU_INDEX = 46;
	/** Survival inventory position: directly above the offhand slot (77, 62). */
	public static final int X = 77;
	public static final int Y = 44;
	public static final Identifier EMPTY_ICON = RandyWinterClassic26.id("container/slot/emblem");

	public EmblemSlot(Player owner) {
		super(new EmblemContainer(owner), 0, X, Y, Slot.Section.EQUIPMENT);
	}

	@Override
	public boolean mayPlace(ItemStack itemStack) {
		return itemStack.is(Emblem.EMBLEMS);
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
