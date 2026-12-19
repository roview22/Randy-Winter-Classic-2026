package org.roview.randywinterclassic26.client.hud;

import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

import org.roview.randywinterclassic26.RandyWinterClassic26;
import org.roview.randywinterclassic26.charm.Charm;
import org.roview.randywinterclassic26.item.ModItems;
import org.roview.randywinterclassic26.power.Cooldowns;
import org.roview.randywinterclassic26.power.IcarusPower;
import org.roview.randywinterclassic26.power.RivalPower;

/**
 * Bottom-right corner: the icon of each worn charm that has a cooldown, with the time left beside it, or
 * "Ready" (and the key to press, for Heartbeam).
 */
public final class CooldownHud {
	private static final int RECHARGING = 0xFFFFFFFF;
	private static final int READY = 0xFF55FF55;
	private static final int LOW = 0xFFFF5555;

	private CooldownHud() {
	}

	public static void init() {
		HudElementRegistry.attachElementAfter(VanillaHudElements.BOSS_BAR, RandyWinterClassic26.id("cooldowns"), CooldownHud::draw);
	}

	private static void draw(GuiGraphicsExtractor graphics) {
		LocalPlayer player = Minecraft.getInstance().player;
		if (player == null || player.isSpectator()) {
			return;
		}
		int y = graphics.guiHeight() - 20;
		y = row(graphics, player, ModItems.HEARTBEAM_CHARM, Cooldowns.HEARTBEAM, "hud.randywinterclassic26.ready_key", y);
		y = row(graphics, player, ModItems.PHOENIX_CHARM, Cooldowns.PHOENIX, "hud.randywinterclassic26.ready", y);
		y = row(graphics, player, ModItems.RIVAL_CHARM, Cooldowns.FLASHTIME, "hud.randywinterclassic26.flashtime_ready", y);
		y = phase(graphics, player, y);
		y = row(graphics, player, ModItems.ENDERMAN_CHARM, Cooldowns.ENDERMAN, "hud.randywinterclassic26.teleport_ready", y);
		flight(graphics, player, y);
	}

	/** Draws one charm's row at {@code y} if it's worn; returns where the next row goes. */
	private static int row(GuiGraphicsExtractor graphics, LocalPlayer player, Item charm, AttachmentType<Long> cooldown, String readyKey, int y) {
		if (!Charm.isWearing(player, charm)) {
			return y;
		}
		int ticks = Cooldowns.remainingTicks(player, cooldown);
		draw(graphics, charm, ticks > 0 ? time(ticks) : I18n.get(readyKey), ticks > 0 ? RECHARGING : READY, y);
		return y - 18;
	}

	/** The Rival's phasing: how much is left. */
	private static int phase(GuiGraphicsExtractor graphics, LocalPlayer player, int y) {
		if (!Charm.isWearing(player, ModItems.RIVAL_CHARM)) {
			return y;
		}
		int left = 100 - player.getAttachedOrElse(RivalPower.PHASE_USED, 0) * 100 / RivalPower.PHASE_TICKS;
		draw(graphics, ModItems.RIVAL_CHARM, I18n.get("hud.randywinterclassic26.phase", Math.max(left, 0)), left < 30 ? LOW : RECHARGING, y);
		return y - 18;
	}

	/** Icarus' Charm: ready, broken, or how long the wings still need to mend. */
	private static void flight(GuiGraphicsExtractor graphics, LocalPlayer player, int y) {
		if (!Charm.isWearing(player, ModItems.ICARUS_CHARM)) {
			return;
		}
		switch (IcarusPower.state(player)) {
			case IcarusPower.FALLING -> draw(graphics, ModItems.ICARUS_CHARM, I18n.get("hud.randywinterclassic26.broken"), LOW, y);
			case IcarusPower.MENDING -> draw(graphics, ModItems.ICARUS_CHARM,
					I18n.get("hud.randywinterclassic26.mending", time(IcarusPower.mendTicks(player))), LOW, y);
			default -> draw(graphics, ModItems.ICARUS_CHARM, I18n.get("hud.randywinterclassic26.ready"), READY, y);
		}
	}

	private static void draw(GuiGraphicsExtractor graphics, Item charm, String text, int color, int y) {
		Minecraft minecraft = Minecraft.getInstance();
		int x = graphics.guiWidth() - 20;
		ItemStack icon = new ItemStack(charm);
		graphics.item(icon, x, y);
		graphics.itemDecorations(minecraft.font, icon, x, y);
		graphics.text(minecraft.font, text, x - 4 - minecraft.font.width(text), y + 4, color, true);
	}

	private static String time(int ticks) {
		int seconds = (ticks + 19) / 20;
		return seconds < 60 ? seconds + "s" : "%d:%02d".formatted(seconds / 60, seconds % 60);
	}
}
