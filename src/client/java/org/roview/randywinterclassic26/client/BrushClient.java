package org.roview.randywinterclassic26.client;

import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.KeyMapping;

import org.roview.randywinterclassic26.charm.Charm;
import org.roview.randywinterclassic26.item.ModItems;
import org.roview.randywinterclassic26.network.BrushPayload;

/** The brush key (Toothbrush Charm): the server is told when it goes down and when it comes up. */
public final class BrushClient {
	private static boolean sent;

	private BrushClient() {
	}

	public static void init() {
		KeyMapping key = KeyMappingHelper.registerKeyMapping(new KeyMapping("key.randywinterclassic26.brush",
				InputConstants.Type.KEYBOARD, InputConstants.KEY_LBRACKET, CharmKeys.CATEGORY));
		ClientTickEvents.END_CLIENT_TICK.register(client -> {
			boolean holding = client.player != null && client.gui.screen() == null && key.isDown()
					&& Charm.isWearing(client.player, ModItems.TOOTHBRUSH_CHARM);
			if (holding != sent) {
				sent = holding;
				ClientPlayNetworking.send(new BrushPayload(holding));
			}
		});
	}
}
