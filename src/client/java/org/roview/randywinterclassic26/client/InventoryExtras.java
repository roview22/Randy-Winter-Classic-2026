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
import org.roview.randywinterclassic26.network.OpenEnderChestPayload;

/** The Ender Chest Charm's button on the inventory screen, beside the recipe book button. */
public final class InventoryExtras {
	public static final int BUTTON_X = 128;
	public static final int BUTTON_Y = 61;

	private InventoryExtras() {
	}

	public static void init() {
		ScreenEvents.AFTER_INIT.register((client, screen, width, height) -> {
			if (!(screen instanceof InventoryScreen inventory) || client.player == null
					|| !Charm.isWearing(client.player, ModItems.ENDER_CHEST_CHARM)) {
				return;
			}
			AbstractContainerScreenAccessor pos = (AbstractContainerScreenAccessor) inventory;
			Button button = Button.builder(Component.empty(), b -> ClientPlayNetworking.send(OpenEnderChestPayload.INSTANCE))
					.bounds(pos.randywinterclassic26$getLeftPos() + BUTTON_X, pos.randywinterclassic26$getTopPos() + BUTTON_Y, 18, 18)
					.tooltip(Tooltip.create(Component.translatable("gui.randywinterclassic26.open_ender_chest")))
					.build();
			// It must stay clear of the slots' boxes: vanilla treats the whole rectangle around the armor and offhand
			// slots (x 8-93) as one click target, and a widget added inside it never gets clicked.
			Screens.getWidgets(screen).add(button);
			ScreenEvents.beforeExtract(screen).register((s, graphics) -> button.setX(pos.randywinterclassic26$getLeftPos() + BUTTON_X));
			ScreenEvents.afterExtract(screen).register((s, graphics) ->
					graphics.item(new ItemStack(Items.ENDER_CHEST), button.getX() + 1, button.getY() + 1));
		});
	}
}
