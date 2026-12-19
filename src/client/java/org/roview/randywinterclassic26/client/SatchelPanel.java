package org.roview.randywinterclassic26.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.player.LocalPlayer;

import org.roview.randywinterclassic26.client.mixin.AbstractContainerScreenAccessor;
import org.roview.randywinterclassic26.power.SatchelPower;

/** The panel behind the satchel slots, to the right of the inventory. */
public final class SatchelPanel {
	private static final int INVENTORY_WIDTH = 176;
	private static final int BORDER = 7;
	/** How far the recipe book's tabs stick out left of it. */
	private static final int TAB_WIDTH = 30;

	private SatchelPanel() {
	}

	/** How much room the panel takes to the right of the inventory; 0 without a satchel. */
	public static int width() {
		return rows() == 0 ? 0 : SatchelPower.SLOT_X - INVENTORY_WIDTH + SatchelPower.COLUMNS * 18 + BORDER;
	}

	/**
	 * How far the inventory and recipe book move left so the panel stays on screen, without pushing the book's tabs
	 * off the other side. Zero without a satchel. Narrow windows (under 448 GUI pixels) still clip a little.
	 */
	public static int shift(int screenWidth) {
		if (rows() == 0) {
			return 0;
		}
		int overflow = 177 + (screenWidth - INVENTORY_WIDTH - 200) / 2 + INVENTORY_WIDTH + width() - screenWidth;
		int spare = (screenWidth - 147) / 2 - 86 - TAB_WIDTH;
		return Math.clamp(overflow, 0, Math.max(spare, 0));
	}

	private static int rows() {
		LocalPlayer player = Minecraft.getInstance().player;
		return player == null || player.hasInfiniteMaterials() ? 0 : SatchelPower.size(player) / SatchelPower.COLUMNS;
	}

	public static boolean contains(AbstractContainerScreenAccessor screen, double mouseX, double mouseY) {
		double x = mouseX - screen.randywinterclassic26$getLeftPos() - INVENTORY_WIDTH;
		double y = mouseY - screen.randywinterclassic26$getTopPos();
		return x >= 0 && x < width() && y >= 0 && y < rows() * 18 + 2 * BORDER;
	}

	public static void draw(GuiGraphicsExtractor graphics, AbstractContainerScreenAccessor screen) {
		int rows = rows();
		if (rows == 0) {
			return;
		}
		int left = screen.randywinterclassic26$getLeftPos() + INVENTORY_WIDTH + 1;
		int top = screen.randywinterclassic26$getTopPos();
		int right = left + width() - 1;
		int bottom = top + rows * 18 + 2 * BORDER;
		graphics.fill(left, top, right, bottom, 0xFF000000);
		graphics.fill(left + 1, top + 1, right - 1, bottom - 1, 0xFFC6C6C6);
		for (int i = 0; i < rows * SatchelPower.COLUMNS; i++) {
			int x = screen.randywinterclassic26$getLeftPos() + SatchelPower.SLOT_X + i % SatchelPower.COLUMNS * 18;
			int y = top + SatchelPower.SLOT_Y + i / SatchelPower.COLUMNS * 18;
			graphics.fill(x - 1, y - 1, x + 17, y + 17, 0xFFFFFFFF);
			graphics.fill(x - 1, y - 1, x + 16, y + 16, 0xFF373737);
			graphics.fill(x, y, x + 16, y + 16, 0xFF8B8B8B);
		}
	}
}
