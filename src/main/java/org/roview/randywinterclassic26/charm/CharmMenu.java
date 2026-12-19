package org.roview.randywinterclassic26.charm;

import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.flag.FeatureFlags;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.ItemStack;

import org.roview.randywinterclassic26.RandyWinterClassic26;
import org.roview.randywinterclassic26.item.ModItems;

/**
 * The Charms menu: the equipped charms, the notch meter and the whole collection. It has no item slots
 * (charms aren't items); the screen sends button clicks and the server checks and applies them.
 */
public class CharmMenu extends AbstractContainerMenu {
	public static final MenuType<CharmMenu> TYPE = Registry.register(BuiltInRegistries.MENU, RandyWinterClassic26.id("charms"),
			new MenuType<>(CharmMenu::new, FeatureFlags.VANILLA_SET));
	/** Button 0: unlock the next notch. */
	public static final int UNLOCK_BUTTON = 0;
	/** Button TOGGLE_BUTTON + i: equip or take off ModItems.CHARMS.get(i). */
	public static final int TOGGLE_BUTTON = 100;

	public CharmMenu(int containerId, Inventory inventory) {
		super(TYPE, containerId);
	}

	static void init() {
		// Loading the class registers TYPE.
	}

	public static int toggleButton(int charmIndex) {
		return TOGGLE_BUTTON + charmIndex;
	}

	@Override
	public boolean clickMenuButton(Player player, int buttonId) {
		if (!(player instanceof ServerPlayer serverPlayer)) {
			return false;
		}
		if (buttonId == UNLOCK_BUTTON) {
			return Charm.tryUnlockNotch(serverPlayer);
		}
		int index = buttonId - TOGGLE_BUTTON;
		return index >= 0 && index < ModItems.CHARMS.size() && Charm.toggle(serverPlayer, ModItems.CHARMS.get(index));
	}

	@Override
	public ItemStack quickMoveStack(Player player, int slotIndex) {
		return ItemStack.EMPTY;
	}

	@Override
	public boolean stillValid(Player player) {
		return true;
	}
}
