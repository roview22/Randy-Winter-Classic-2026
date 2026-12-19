package org.roview.randywinterclassic26.client.totems;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

import org.roview.randywinterclassic26.emblem.Emblem;
import org.roview.randywinterclassic26.emblem.EmblemItem;
import org.roview.randywinterclassic26.emblem.TotemMenu;

/**
 * Totems screen: nine totem slots, a notch meter under them (one pip per notch, colored by the totem using it),
 * and the player inventory. Background is vanilla's chest texture, with its second row covered for the meter.
 */
public class TotemScreen extends AbstractContainerScreen<TotemMenu> {
	private static final Identifier CHEST = Identifier.withDefaultNamespace("textures/gui/container/generic_54.png");
	/** Chest texture rows drawn above the inventory: one for the totem slots, one for the notch meter. */
	private static final int ROWS = 2;
	private static final int PANEL = 0xFFC6C6C6;
	private static final int PIP_Y = 40;
	private static final int PIP_HEIGHT = 7;

	private final Player player;

	public TotemScreen(TotemMenu menu, Inventory inventory, Component title) {
		super(menu, inventory, title, 176, 114 + ROWS * 18);
		this.inventoryLabelY = this.imageHeight - 94;
		this.player = inventory.player;
	}

	@Override
	public void extractBackground(GuiGraphicsExtractor graphics) {
		super.extractBackground(graphics);
		int x = this.leftPos;
		int y = this.topPos;
		graphics.blit(GuiPipeline.TEXTURED, CHEST, x, y, 0.0F, 0.0F, this.imageWidth, ROWS * 18 + 17, 256, 256);
		graphics.blit(GuiPipeline.TEXTURED, CHEST, x, y + ROWS * 18 + 17, 0.0F, 126.0F, this.imageWidth, 96, 256, 256);
		// Cover the second slot row: the notch meter goes there.
		graphics.fill(x + 7, y + 35, x + 169, y + 53, PANEL);

		// One pip per notch, aligned under the slot columns, filled in slot order with each totem's rarity color.
		int[] colors = new int[Emblem.NOTCHES];
		int filled = 0;
		for (int slot = 0; slot < Emblem.SLOTS; slot++) {
			ItemStack stack = Emblem.get(this.player, slot);
			if (stack.getItem() instanceof EmblemItem emblem) {
				for (int n = 0; n < emblem.rarity().notches() && filled < colors.length; n++) {
					colors[filled++] = 0xFF000000 | emblem.rarity().color();
				}
			}
		}
		for (int i = 0; i < Emblem.NOTCHES; i++) {
			int px = x + 8 + i * 18 + 1;
			int py = y + PIP_Y;
			graphics.fill(px, py, px + 16, py + PIP_HEIGHT, 0xFF373737);
			graphics.fill(px + 1, py + 1, px + 15, py + PIP_HEIGHT - 1, i < filled ? colors[i] : 0xFF8B8B8B);
		}
	}

	@Override
	protected void extractLabels(GuiGraphicsExtractor graphics) {
		super.extractLabels(graphics);
		Component notches = Component.translatable("gui.randywinterclassic26.notches", Emblem.usedNotches(this.player, -1), Emblem.NOTCHES);
		graphics.text(this.font, notches, this.imageWidth - 8 - this.font.width(notches), this.titleLabelY, 0xFF404040, false);
	}
}
