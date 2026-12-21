package org.roview.randywinterclassic26.client.zoom;

import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;

import org.roview.randywinterclassic26.client.CharmKeys;
import org.roview.randywinterclassic26.charm.Charm;
import org.roview.randywinterclassic26.item.ModItems;

/** Zoom Charm: hold C to zoom, scroll to change how far. Purely visual, so it all happens on the client. */
public final class ZoomClient {
	public static final float DEFAULT_ZOOM = 4.0F;
	public static final float MIN_ZOOM = 2.0F;
	public static final float MAX_ZOOM = 6.0F;
	public static final float SCROLL_STEP = 1.0F;
	/** How much of the way to the target zoom each tick covers. */
	private static final float EASING = 0.6F;

	private static KeyMapping zoomKey;
	private static float target = DEFAULT_ZOOM;
	private static float previous = 1.0F;
	private static float current = 1.0F;

	private ZoomClient() {
	}

	public static void init() {
		zoomKey = KeyMappingHelper.registerKeyMapping(new KeyMapping("key.randywinterclassic26.zoom",
				InputConstants.Type.KEYBOARD, InputConstants.KEY_X, CharmKeys.CATEGORY));
		ClientTickEvents.END_CLIENT_TICK.register(ZoomClient::tick);
		// The magnification, under the crosshair while zooming, so the scroll wheel has something to show.
		net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry.attachElementAfter(
				net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements.CROSSHAIR,
				org.roview.randywinterclassic26.RandyWinterClassic26.id("zoom_level"), graphics -> {
					Minecraft client = Minecraft.getInstance();
					if (zooming() && current > 1.05F) {
						net.minecraft.network.chat.Component text = net.minecraft.network.chat.Component.translatable(
								"hud.randywinterclassic26.zoom", String.format(java.util.Locale.ROOT, "%.1f", current));
						graphics.text(client.font, text, (graphics.guiWidth() - client.font.width(text)) / 2, graphics.guiHeight() / 2 + 14, 0xFFFFFFFF, true);
					}
				});
	}

	public static boolean zooming() {
		Minecraft client = Minecraft.getInstance();
		return zoomKey.isDown() && client.player != null && client.gui.screen() == null
				&& Charm.isWearing(client.player, ModItems.ZOOM_CHARM);
	}

	/** How many times magnified the view is right now; 1 when not zooming. */
	public static float magnification(float partialTicks) {
		return Mth.lerp(partialTicks, previous, current);
	}

	/** A scroll while zooming changes the zoom instead of the hotbar slot. */
	public static void scroll(int steps) {
		target = Math.clamp(target + steps * SCROLL_STEP, MIN_ZOOM, MAX_ZOOM);
	}

	private static void tick(Minecraft client) {
		previous = current;
		boolean zooming = zooming();
		if (!zooming) {
			target = DEFAULT_ZOOM;
		}
		current = Mth.lerp(EASING, current, zooming ? target : 1.0F);
		if (Math.abs(current - 1.0F) < 0.01F) {
			current = 1.0F;
		}
	}
}
