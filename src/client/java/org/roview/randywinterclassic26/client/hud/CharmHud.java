package org.roview.randywinterclassic26.client.hud;

import java.util.List;

import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElement;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

import org.roview.randywinterclassic26.RandyWinterClassic26;
import org.roview.randywinterclassic26.charm.Charm;
import org.roview.randywinterclassic26.charm.CharmItem;
import org.roview.randywinterclassic26.item.ModItems;
import org.roview.randywinterclassic26.power.DeathGuidePower;

/**
 * The worn charms are shown top left. Satiety hides the hunger bar; Infinity writes an infinity sign where the level number goes; Remembrance says (top
 * left) where you died when that was in another dimension.
 */
public final class CharmHud {
	private static final int MARGIN = 4;
	/** Clear of Xaero's minimap at its default size, with the text under it. */
	private static final int BELOW_MINIMAP = 150;

	private CharmHud() {
	}

	public static void init() {
		// Top left: the worn charms, then Remembrance's note about a death in another dimension.
		HudElementRegistry.addLast(RandyWinterClassic26.id("worn_charms"), new HudElement() {
			@Override
			public void extractRenderState(GuiGraphicsExtractor graphics) {
				Minecraft client = Minecraft.getInstance();
				LocalPlayer player = client.player;
				if (player == null || client.gui.hud.isHidden() || client.getDebugOverlay().showDebugScreen()) {
					return;
				}
				int y = top(player);
				y = row(graphics, Charm.equippedNormal(player), y, false);
				y = row(graphics, Charm.equippedPure(player), y, true);
				deathNote(graphics, client, player, y);
			}
		});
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

	/** Where the icons start: under Xaero's minimap (top left by default) when the player has one. */
	private static int top(LocalPlayer player) {
		boolean minimap = player.isCreative() || player.isSpectator()
				|| Charm.isWearing(player, ModItems.BASIC_MAP_CHARM) || Charm.isWearing(player, ModItems.SUPER_MAP_CHARM);
		return minimap ? BELOW_MINIMAP : MARGIN;
	}

	/** A row of charm icons, Pure ones washed pale as in the menu; returns where the next row goes. */
	private static int row(GuiGraphicsExtractor graphics, List<CharmItem> charms, int y, boolean pure) {
		if (charms.isEmpty()) {
			return y;
		}
		for (int i = 0; i < charms.size(); i++) {
			graphics.item(new ItemStack(charms.get(i)), MARGIN + i * 17, y);
		}
		if (pure) {
			graphics.nextStratum();
			for (int i = 0; i < charms.size(); i++) {
				graphics.fill(MARGIN + i * 17, y, MARGIN + i * 17 + 16, y + 16, 0x90F4F8FF);
			}
		}
		return y + 18;
	}

	private static void deathNote(GuiGraphicsExtractor graphics, Minecraft client, LocalPlayer player, int y) {
		if (!Charm.isWearing(player, ModItems.REMEMBRANCE_CHARM) || !DeathGuidePower.diedElsewhere(player)) {
			return;
		}
		GlobalPos death = player.getLastDeathLocation().orElseThrow();
		BlockPos target = DeathGuidePower.target(player);
		Component dimension = death.dimension() == Level.NETHER ? Component.translatable("gui.randywinterclassic26.death.nether")
				: death.dimension() == Level.END ? Component.translatable("gui.randywinterclassic26.death.end")
				: death.dimension() == Level.OVERWORLD ? Component.translatable("gui.randywinterclassic26.death.overworld")
				: Component.literal(death.dimension().identifier().toString());
		BlockPos at = death.pos();
		graphics.text(client.font, Component.translatable("gui.randywinterclassic26.death.where", dimension, at.getX(), at.getY(), at.getZ()), MARGIN, y, 0xFF8FE9FF, true);
		if (target != null) {
			graphics.text(client.font, Component.translatable("gui.randywinterclassic26.death.portal", target.getX(), target.getZ()), MARGIN, y + 10, 0xFF8FE9FF, true);
		}
	}
}
