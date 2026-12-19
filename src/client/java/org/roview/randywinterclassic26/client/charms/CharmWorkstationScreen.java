package org.roview.randywinterclassic26.client.charms;

import java.util.List;

import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

import org.roview.randywinterclassic26.charm.CharmWorkstationMenu;

/** Charm Workstation: the crafting table layout, plus a line saying whether the charm can be crafted. */
public class CharmWorkstationScreen extends AbstractContainerScreen<CharmWorkstationMenu> {
	private static final Identifier TEXTURE = Identifier.withDefaultNamespace("textures/gui/container/crafting_table.png");
	private static final int RESULT_X = 124;
	private static final int RESULT_Y = 35;

	public CharmWorkstationScreen(CharmWorkstationMenu menu, Inventory inventory, Component title) {
		super(menu, inventory, title, 176, 166);
		this.titleLabelX = 29;
	}

	@Override
	public void extractBackground(GuiGraphicsExtractor graphics) {
		super.extractBackground(graphics);
		graphics.blit(GuiPipeline.TEXTURED, TEXTURE, this.leftPos, this.topPos, 0.0F, 0.0F, this.imageWidth, this.imageHeight, 256, 256);
	}

	@Override
	public void extractRenderState(GuiGraphicsExtractor graphics) {
		super.extractRenderState(graphics);
		int status = this.menu.status();
		if (status == CharmWorkstationMenu.STATUS_OWNED || status == CharmWorkstationMenu.STATUS_MISSING) {
			// Grey out a result that can't be taken.
			graphics.nextStratum();
			int x = this.leftPos + RESULT_X;
			int y = this.topPos + RESULT_Y;
			graphics.fill(x, y, x + 16, y + 16, 0xA08B8B8B);
		}
	}

	@Override
	protected void extractLabels(GuiGraphicsExtractor graphics) {
		super.extractLabels(graphics);
		Component line = switch (this.menu.status()) {
			case CharmWorkstationMenu.STATUS_READY -> Component.translatable("gui.randywinterclassic26.workstation.ready").withStyle(ChatFormatting.DARK_GREEN);
			case CharmWorkstationMenu.STATUS_OWNED -> Component.translatable("gui.randywinterclassic26.workstation.owned").withStyle(ChatFormatting.DARK_RED);
			case CharmWorkstationMenu.STATUS_MISSING -> {
				Item missing = this.menu.missingCharm();
				yield Component.translatable("gui.randywinterclassic26.workstation.missing",
						missing == null ? Component.literal("?") : missing.getName(new ItemStack(missing))).withStyle(ChatFormatting.DARK_RED);
			}
			default -> null;
		};
		if (line == null) {
			return;
		}
		List<FormattedCharSequence> lines = this.font.split(line, 76);
		int y = 56;
		for (FormattedCharSequence text : lines) {
			graphics.text(this.font, text, 92, y, 0xFF404040, false);
			y += 9;
		}
	}
}
