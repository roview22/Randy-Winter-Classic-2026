package org.roview.randywinterclassic26.charm;

import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.flag.FeatureFlags;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

import org.roview.randywinterclassic26.RandyWinterClassic26;
import org.roview.randywinterclassic26.item.ModItems;
import org.roview.randywinterclassic26.recipe.CharmRecipe;

/**
 * The Charms menu: the equipped charms, the notch meter and the whole collection. It has no item slots
 * (charms aren't items); the screen sends button clicks and the server checks and applies them. Clicking a charm
 * you own equips or takes it off; clicking one you don't own crafts it from the items in your inventory.
 */
public class CharmMenu extends AbstractContainerMenu {
	public static final MenuType<CharmMenu> TYPE = Registry.register(BuiltInRegistries.MENU, RandyWinterClassic26.id("charms"),
			new MenuType<>(CharmMenu::new, FeatureFlags.VANILLA_SET));
	/** Button UNLOCK_BUTTON + i: unlock a notch by spending Charm.UNLOCK_COSTS.get(i). */
	public static final int UNLOCK_BUTTON = 0;
	/** Button TOGGLE_BUTTON + i: craft, equip or take off ModItems.CHARMS.get(i). */
	public static final int TOGGLE_BUTTON = 100;

	/** Button PURIFY_BUTTON + i: make ModItems.CHARMS.get(i) Pure (shift + click). */
	public static final int PURIFY_BUTTON = 200;

	private final Player player;

	public CharmMenu(int containerId, Inventory inventory) {
		super(TYPE, containerId);
		this.player = inventory.player;
	}

	/**
	 * The server only syncs the open menu's slots, and this menu has none. Sync the player's inventory too, so the
	 * screen's "can craft" checks see items picked up or used by a craft while it's open.
	 */
	@Override
	public void broadcastChanges() {
		super.broadcastChanges();
		this.player.inventoryMenu.broadcastChanges();
	}

	static void init() {
		// Loading the class registers TYPE.
	}

	public static int unlockButton(int costIndex) {
		return UNLOCK_BUTTON + costIndex;
	}

	public static int toggleButton(int charmIndex) {
		return TOGGLE_BUTTON + charmIndex;
	}

	public static int purifyButton(int charmIndex) {
		return PURIFY_BUTTON + charmIndex;
	}

	@Override
	public boolean clickMenuButton(Player player, int buttonId) {
		if (!(player instanceof ServerPlayer serverPlayer)) {
			return false;
		}
		if (buttonId >= UNLOCK_BUTTON && buttonId < UNLOCK_BUTTON + Charm.UNLOCK_COSTS.size()) {
			return Charm.tryUnlockNotch(serverPlayer, Charm.UNLOCK_COSTS.get(buttonId - UNLOCK_BUTTON));
		}
		if (buttonId >= PURIFY_BUTTON) {
			int pureIndex = buttonId - PURIFY_BUTTON;
			if (pureIndex >= ModItems.CHARMS.size()) {
				return false;
			}
			Item charm = ModItems.CHARMS.get(pureIndex);
			boolean made = CharmRecipe.pureFor(serverPlayer.level().getServer(), charm).map(recipe -> recipe.craft(serverPlayer)).orElse(false);
			this.broadcastChanges();
			return made;
		}
		int index = buttonId - TOGGLE_BUTTON;
		if (index < 0 || index >= ModItems.CHARMS.size()) {
			return false;
		}
		Item charm = ModItems.CHARMS.get(index);
		if (!Charm.owns(serverPlayer, charm)) {
			boolean crafted = CharmRecipe.forCharm(serverPlayer.level().getServer(), charm).map(recipe -> recipe.craft(serverPlayer)).orElse(false);
			this.broadcastChanges();
			return crafted;
		}
		int locked = org.roview.randywinterclassic26.power.CombatLock.remaining(serverPlayer);
		if (locked > 0) {
			serverPlayer.sendOverlayMessage(net.minecraft.network.chat.Component.translatable("gui.randywinterclassic26.charms_locked", (locked + 19) / 20));
			return false;
		}
		return Charm.toggle(serverPlayer, charm);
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
