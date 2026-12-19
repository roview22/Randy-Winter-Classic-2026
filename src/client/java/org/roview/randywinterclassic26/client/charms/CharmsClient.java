package org.roview.randywinterclassic26.client.charms;

import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.Screens;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.core.registries.BuiltInClientRegistries;
import net.minecraft.client.gui.components.ImageButton;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.components.WidgetSprites;
import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.core.WritableRegistry;
import net.minecraft.network.chat.Component;

import org.roview.randywinterclassic26.RandyWinterClassic26;
import org.roview.randywinterclassic26.client.mixin.AbstractContainerScreenAccessor;
import org.roview.randywinterclassic26.charm.CharmMenu;
import org.roview.randywinterclassic26.charm.CharmWorkstationMenu;
import org.roview.randywinterclassic26.network.OpenCharmsPayload;

/** Charms screen registration, its keybind (K) and the button on the survival inventory. */
public final class CharmsClient {
	/** Beside the player model, directly above the offhand slot. */
	private static final int BUTTON_X = 76;
	private static final int BUTTON_Y = 43;
	private static final WidgetSprites BUTTON_SPRITES = new WidgetSprites(
			RandyWinterClassic26.id("charms_button"), RandyWinterClassic26.id("charms_button_highlighted"));

	private static KeyMapping openKey;

	private CharmsClient() {
	}

	@SuppressWarnings("unchecked")
	public static void init() {
		MenuScreens.register((WritableRegistry<MenuScreens.ScreenConstructor<?, ?>>) BuiltInClientRegistries.MENU_SCREEN, CharmMenu.TYPE, CharmScreen::new);
		MenuScreens.register((WritableRegistry<MenuScreens.ScreenConstructor<?, ?>>) BuiltInClientRegistries.MENU_SCREEN, CharmWorkstationMenu.TYPE,
				CharmWorkstationScreen::new);
		CharmRecipesClient.init();

		openKey = KeyMappingHelper.registerKeyMapping(new KeyMapping("key.randywinterclassic26.charms",
				InputConstants.Type.KEYBOARD, InputConstants.KEY_K, KeyMapping.Category.INVENTORY));
		ClientTickEvents.END_CLIENT_TICK.register(client -> {
			while (openKey.consumeClick()) {
				if (client.player != null && client.gui.screen() == null) {
					ClientPlayNetworking.send(OpenCharmsPayload.INSTANCE);
				}
			}
		});

		ScreenEvents.AFTER_INIT.register((client, screen, width, height) -> {
			if (!(screen instanceof InventoryScreen inventory)) {
				return;
			}
			AbstractContainerScreenAccessor pos = (AbstractContainerScreenAccessor) inventory;
			ImageButton button = new ImageButton(pos.randywinterclassic26$getLeftPos() + BUTTON_X, pos.randywinterclassic26$getTopPos() + BUTTON_Y,
					18, 18, BUTTON_SPRITES, b -> ClientPlayNetworking.send(OpenCharmsPayload.INSTANCE),
					Component.translatable("container.randywinterclassic26.charms"));
			button.setTooltip(Tooltip.create(Component.translatable("gui.randywinterclassic26.open_charms")));
			Screens.getWidgets(screen).add(button);
			// The recipe book shifts the inventory sideways: follow it.
			ScreenEvents.beforeExtract(screen).register((s, graphics) ->
					button.setX(pos.randywinterclassic26$getLeftPos() + BUTTON_X));
		});
	}
}
