package org.roview.randywinterclassic26.client;

import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.Screens;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import org.roview.randywinterclassic26.charm.Charm;
import org.roview.randywinterclassic26.client.mixin.AbstractContainerScreenAccessor;
import org.roview.randywinterclassic26.item.ModItems;
import org.roview.randywinterclassic26.network.OpenCharmsPayload;
import org.roview.randywinterclassic26.network.OpenEnderChestPayload;

/** Inventory screen buttons: the Charms menu (always) and the Ender Chest Charm's chest, beside the recipe book button. */
public final class InventoryExtras {
	public static final int BUTTON_X = 128;
	public static final int BUTTON_Y = 61;

	private InventoryExtras() {
	}

	/** The Charms button sits to the right of the Ender Chest button's place, so the two never overlap. */
	public static final int CHARMS_BUTTON_X = BUTTON_X + 24;

	public static void init() {
		ScreenEvents.AFTER_INIT.register((client, screen, width, height) -> {
			if (!(screen instanceof InventoryScreen inventory) || client.player == null) {
				return;
			}
			AbstractContainerScreenAccessor pos = (AbstractContainerScreenAccessor) inventory;
			if (Charm.isWearing(client.player, ModItems.ENDER_CHEST_CHARM)) {
				addButton(screen, pos, BUTTON_X, new ItemStack(Items.ENDER_CHEST), "gui.randywinterclassic26.open_ender_chest",
						b -> ClientPlayNetworking.send(OpenEnderChestPayload.INSTANCE));
			}
			// Always there: the Shrimp Charm's icon, a shortcut for the K key.
			addButton(screen, pos, CHARMS_BUTTON_X, new ItemStack(ModItems.SHRIMP_CHARM), "gui.randywinterclassic26.open_charms",
					b -> ClientPlayNetworking.send(OpenCharmsPayload.INSTANCE));
		});
	}

	private static void addButton(net.minecraft.client.gui.screens.Screen screen, AbstractContainerScreenAccessor pos, int x, ItemStack icon,
			String tooltip, Button.OnPress onPress) {
		Button button = Button.builder(Component.empty(), onPress)
				.bounds(pos.randywinterclassic26$getLeftPos() + x, pos.randywinterclassic26$getTopPos() + BUTTON_Y, 18, 18)
				.tooltip(Tooltip.create(Component.translatable(tooltip)))
				.build();
		// It must stay clear of the slots' boxes: vanilla treats the whole rectangle around the armor and offhand
		// slots (x 8-93) as one click target, and a widget added inside it never gets clicked.
		Screens.getWidgets(screen).add(button);
		// The recipe book moves the window sideways: follow it.
		ScreenEvents.beforeExtract(screen).register((s, graphics) -> button.setX(pos.randywinterclassic26$getLeftPos() + x));
		ScreenEvents.afterExtract(screen).register((s, graphics) -> graphics.item(icon, button.getX() + 1, button.getY() + 1));
	}
}
