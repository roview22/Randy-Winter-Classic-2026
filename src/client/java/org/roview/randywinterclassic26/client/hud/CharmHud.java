package org.roview.randywinterclassic26.client.hud;

import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElement;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.player.LocalPlayer;

import org.roview.randywinterclassic26.charm.Charm;
import org.roview.randywinterclassic26.item.ModItems;

/** Satiety hides the hunger bar; Infinity writes an infinity sign where the level number goes. */
public final class CharmHud {
	private CharmHud() {
	}

	public static void init() {
		HudElementRegistry.replaceElement(VanillaHudElements.FOOD_BAR, vanilla -> new HudElement() {
			@Override
			public void update(DeltaTracker deltaTracker) {
				vanilla.update(deltaTracker);
			}

			@Override
			public void extractRenderState(GuiGraphicsExtractor graphics) {
				LocalPlayer player = Minecraft.getInstance().player;
				if (player == null || !Charm.isWearing(player, ModItems.SATIETY_CHARM)) {
					vanilla.extractRenderState(graphics);
				}
			}
		});
		HudElementRegistry.replaceElement(VanillaHudElements.EXPERIENCE_LEVEL, vanilla -> new HudElement() {
			@Override
			public void update(DeltaTracker deltaTracker) {
				vanilla.update(deltaTracker);
			}

			@Override
			public void extractRenderState(GuiGraphicsExtractor graphics) {
				Minecraft client = Minecraft.getInstance();
				LocalPlayer player = client.player;
				if (player == null || player.isCreative() || player.isSpectator() || !Charm.isWearing(player, ModItems.INFINITY_CHARM)) {
					vanilla.extractRenderState(graphics);
					return;
				}
				String sign = "\u221e";
				int x = (graphics.guiWidth() - client.font.width(sign)) / 2;
				int y = graphics.guiHeight() - 36;
				// Outlined, like the level number.
				graphics.text(client.font, sign, x + 1, y, 0xFF000000, false);
				graphics.text(client.font, sign, x - 1, y, 0xFF000000, false);
				graphics.text(client.font, sign, x, y + 1, 0xFF000000, false);
				graphics.text(client.font, sign, x, y - 1, 0xFF000000, false);
				graphics.text(client.font, sign, x, y, 0xFF80FF20, false);
			}
		});
	}
}
