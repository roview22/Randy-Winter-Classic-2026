package org.roview.randywinterclassic26.client;

import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.KeyMapping;

import org.roview.randywinterclassic26.charm.Charm;
import org.roview.randywinterclassic26.item.ModItems;
import org.roview.randywinterclassic26.network.PortalPayload;
import org.roview.randywinterclassic26.power.PortalPower;

/** The two portal keys (Portal Charm). */
public final class PortalClient {
	private PortalClient() {
	}

	public static void init() {
		KeyMapping blue = CharmKeys.shared(ModItems.PORTAL_CHARM, KeyMappingHelper.registerKeyMapping(new KeyMapping("key.randywinterclassic26.portal_blue",
				InputConstants.Type.KEYBOARD, InputConstants.KEY_V, CharmKeys.CATEGORY)));
		KeyMapping orange = CharmKeys.shared(ModItems.PORTAL_CHARM, KeyMappingHelper.registerKeyMapping(new KeyMapping("key.randywinterclassic26.portal_orange",
				InputConstants.Type.KEYBOARD, InputConstants.KEY_C, CharmKeys.CATEGORY)));
		ClientTickEvents.END_CLIENT_TICK.register(client -> {
			boolean ready = client.player != null && client.gui.screen() == null && Charm.isWearing(client.player, ModItems.PORTAL_CHARM);
			while (blue.consumeClick()) {
				if (ready && !CharmKeys.takenByShrimp(client.player, blue)) {
					ClientPlayNetworking.send(new PortalPayload(PortalPower.BLUE));
				}
			}
			while (orange.consumeClick()) {
				if (ready && !CharmKeys.takenByShrimp(client.player, orange)) {
					ClientPlayNetworking.send(new PortalPayload(PortalPower.ORANGE));
				}
			}
		});
	}
}
