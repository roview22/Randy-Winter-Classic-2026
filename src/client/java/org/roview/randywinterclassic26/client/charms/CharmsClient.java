package org.roview.randywinterclassic26.client.charms;

import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.core.registries.BuiltInClientRegistries;
import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraft.core.WritableRegistry;

import org.roview.randywinterclassic26.client.CharmKeys;
import org.roview.randywinterclassic26.charm.CharmMenu;
import org.roview.randywinterclassic26.network.OpenCharmsPayload;

/** Charms screen registration and its keybind (K). */
public final class CharmsClient {
	private static KeyMapping openKey;

	private CharmsClient() {
	}

	@SuppressWarnings("unchecked")
	public static void init() {
		MenuScreens.register((WritableRegistry<MenuScreens.ScreenConstructor<?, ?>>) BuiltInClientRegistries.MENU_SCREEN, CharmMenu.TYPE, CharmScreen::new);
		CharmRecipesClient.init();

		openKey = KeyMappingHelper.registerKeyMapping(new KeyMapping("key.randywinterclassic26.charms",
				InputConstants.Type.KEYBOARD, InputConstants.KEY_K, CharmKeys.CATEGORY));
		ClientTickEvents.END_CLIENT_TICK.register(client -> {
			while (openKey.consumeClick()) {
				if (client.player != null && client.gui.screen() == null) {
					ClientPlayNetworking.send(OpenCharmsPayload.INSTANCE);
				}
			}
		});
	}
}
