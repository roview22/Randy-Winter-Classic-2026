package org.roview.randywinterclassic26.client.totems;

import java.util.List;
import java.util.Optional;
import java.util.Set;

import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

import org.roview.randywinterclassic26.emblem.Emblem;
import org.roview.randywinterclassic26.emblem.EmblemItem;
import org.roview.randywinterclassic26.emblem.TotemMenu;

/**
 * Totems screen: nine totem slots, a notch meter under them (one pip per notch, colored by the totem using it;
 * locked notches are dark, and clicking the next one unlocks it), and the player inventory. Background is vanilla's chest texture, with its second row covered for the meter.
 */
public class TotemScreen extends AbstractContainerScreen<TotemMenu> {
	private static final Identifier CHEST = Identifier.withDefaultNamespace("textures/gui/container/generic_54.png");
	/** Chest texture rows drawn above the inventory: one for the totem slots, one for the notch meter. */
	private static final int ROWS = 2;
	private static final int PANEL = 0xFFC6C6C6;
	private static final int PIP_Y = 40;
	private static final int PIP_WIDTH = 16;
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
		int capacity = Emblem.capacity(this.player);
		for (int i = 0; i < Emblem.NOTCHES; i++) {
			int px = x + pipX(i);
			int py = y + PIP_Y;
			if (i < capacity) {
				graphics.fill(px, py, px + PIP_WIDTH, py + PIP_HEIGHT, 0xFF373737);
				graphics.fill(px + 1, py + 1, px + PIP_WIDTH - 1, py + PIP_HEIGHT - 1, i < filled ? colors[i] : 0xFF8B8B8B);
			} else {
				// Locked: a dark recessed pip. The next one to unlock is outlined and clickable.
				boolean next = i == capacity;
				boolean hovered = next && this.isOverPip(i, this.mouseX(), this.mouseY());
				graphics.fill(px, py, px + PIP_WIDTH, py + PIP_HEIGHT, next ? (hovered ? 0xFFFFFFFF : 0xFFFFD34A) : 0xFF555555);
				graphics.fill(px + 1, py + 1, px + PIP_WIDTH - 1, py + PIP_HEIGHT - 1, 0xFF262626);
			}
		}
	}

	@Override
	public void extractRenderState(GuiGraphicsExtractor graphics) {
		super.extractRenderState(graphics);
		int capacity = Emblem.capacity(this.player);
		Item cost = Emblem.nextUnlockCost(this.player);
		if (cost != null && this.isOverPip(capacity, this.mouseX(), this.mouseY())) {
			boolean affordable = this.player.hasInfiniteMaterials() || this.player.getInventory().hasAnyOf(Set.of(cost));
			graphics.setTooltipForNextFrame(this.font, List.of(
					Component.translatable("gui.randywinterclassic26.unlock_notch", capacity + 1).withStyle(ChatFormatting.GOLD),
					Component.translatable("gui.randywinterclassic26.unlock_cost", cost.getName(cost.getDefaultInstance())).withStyle(ChatFormatting.GRAY),
					affordable
							? Component.translatable("gui.randywinterclassic26.unlock_click").withStyle(ChatFormatting.GREEN)
							: Component.translatable("gui.randywinterclassic26.unlock_missing").withStyle(ChatFormatting.RED)),
					Optional.empty(), (int) this.mouseX(), (int) this.mouseY());
		}
	}

	@Override
	public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
		if (Emblem.nextUnlockCost(this.player) != null && this.isOverPip(Emblem.capacity(this.player), event.x(), event.y())) {
			this.minecraft.gameMode.handleInventoryButtonClick(this.menu.containerId, TotemMenu.UNLOCK_BUTTON);
			return true;
		}
		return super.mouseClicked(event, doubleClick);
	}

	private static int pipX(int index) {
		return 8 + index * 18 + 1;
	}

	private boolean isOverPip(int index, double mouseX, double mouseY) {
		double px = this.leftPos + pipX(index);
		double py = this.topPos + PIP_Y;
		return mouseX >= px && mouseX < px + PIP_WIDTH && mouseY >= py - 2 && mouseY < py + PIP_HEIGHT + 2;
	}

	private double mouseX() {
		return this.minecraft.mouseHandler.getScaledXPos(this.minecraft.getWindow());
	}

	private double mouseY() {
		return this.minecraft.mouseHandler.getScaledYPos(this.minecraft.getWindow());
	}

	@Override
	protected void extractLabels(GuiGraphicsExtractor graphics) {
		super.extractLabels(graphics);
		Component notches = Component.translatable("gui.randywinterclassic26.notches", Emblem.usedNotches(this.player, -1), Emblem.capacity(this.player));
		graphics.text(this.font, notches, this.imageWidth - 8 - this.font.width(notches), this.titleLabelY, 0xFF404040, false);
	}
}
