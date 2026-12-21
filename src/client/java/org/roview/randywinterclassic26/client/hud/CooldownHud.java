package org.roview.randywinterclassic26.client.hud;

import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

import org.roview.randywinterclassic26.RandyWinterClassic26;
import org.roview.randywinterclassic26.charm.Charm;
import org.roview.randywinterclassic26.item.ModItems;
import org.roview.randywinterclassic26.power.Cooldowns;
import org.roview.randywinterclassic26.power.MorphPower;
import org.roview.randywinterclassic26.power.WaypointTeleportPower;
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
		y = row(graphics, player, ModItems.HEARTBEAM_CHARM, Cooldowns.HEARTBEAM, "hud.randywinterclassic26.ready_key", "key.randywinterclassic26.heartbeam", y);
		y = row(graphics, player, ModItems.PHOENIX_CHARM, Cooldowns.PHOENIX, "hud.randywinterclassic26.ready", null, y);
		y = phase(graphics, player, y);
		y = row(graphics, player, ModItems.ENDERMAN_CHARM, Cooldowns.ENDERMAN, "hud.randywinterclassic26.teleport_ready", "key.randywinterclassic26.teleport", y);
		y = row(graphics, player, ModItems.IRONCLAD_CHARM, Cooldowns.IRONCLAD, "hud.randywinterclassic26.ironclad_ready", null, y);
		y = row(graphics, player, ModItems.TOOTHBRUSH_CHARM, Cooldowns.TOOTHBRUSH, "hud.randywinterclassic26.brush_ready", "key.randywinterclassic26.brush", y);
		y = morph(graphics, player, y);
		if (WaypointTeleportPower.mayUse(player)) {
			y = row(graphics, player, ModItems.ENDERMAN_CHARM, Cooldowns.WAYPOINT_TELEPORT, "hud.randywinterclassic26.waypoint_ready", null, y);
		}
		y = viltrumite(graphics, player, y);
		flight(graphics, player, y);
	}

	/** Mimic and Prop Charms: how long the disguise lasts, or the wait for the next. */
	private static int morph(GuiGraphicsExtractor graphics, LocalPlayer player, int y) {
		var charm = Charm.isWearing(player, ModItems.PROP_CHARM) ? ModItems.PROP_CHARM
				: Charm.isWearing(player, ModItems.MIMIC_CHARM) ? ModItems.MIMIC_CHARM : null;
		if (charm == null) {
			return y;
		}
		int left = MorphPower.remainingTicks(player);
		int wait = MorphPower.cooldownTicks(player);
		Component key = Component.keybind("key.randywinterclassic26.morph");
		if (left > 0) {
			draw(graphics, charm, Component.translatable("hud.randywinterclassic26.morph_left", time(left), key), READY, y);
		} else if (wait > 0) {
			draw(graphics, charm, Component.literal(time(wait)), RECHARGING, y);
		} else {
			draw(graphics, charm, Component.translatable("hud.randywinterclassic26.morph_ready", key), READY, y);
		}
		return y - 18;
	}

	/** The Viltrumite's moves, each with its key. */
	private static int viltrumite(GuiGraphicsExtractor graphics, LocalPlayer player, int y) {
		if (!Charm.isWearing(player, ModItems.SHRIMP_CHARM)) {
			return y;
		}
		boolean gentle = org.roview.randywinterclassic26.power.ViltrumiteCombat.gentle(player);
		draw(graphics, ModItems.SHRIMP_CHARM, Component.translatable(gentle ? "hud.randywinterclassic26.gentle_on" : "hud.randywinterclassic26.gentle_off",
				Component.keybind("key.randywinterclassic26.gentle")), gentle ? READY : RECHARGING, y);
		y -= 18;
		if (!gentle) {
			y = move(graphics, player, Cooldowns.SLAM, "hud.randywinterclassic26.slam", "key.randywinterclassic26.slam", y);
		}
		y = move(graphics, player, Cooldowns.GRAB, "hud.randywinterclassic26.grab", "key.randywinterclassic26.grab", y);
		y = move(graphics, player, Cooldowns.PUNCH, "hud.randywinterclassic26.punch", "key.attack", y);
		draw(graphics, ModItems.SHRIMP_CHARM, Component.translatable("hud.randywinterclassic26.fly",
				Component.keybind("key.jump"), Component.keybind("key.sprint")), RECHARGING, y);
		return y - 18;
	}

	private static int move(GuiGraphicsExtractor graphics, LocalPlayer player, AttachmentType<Long> cooldown, String name, String key, int y) {
		int ticks = Cooldowns.remainingTicks(player, cooldown);
		Component text = Component.translatable(name, Component.keybind(key));
		if (ticks > 0) {
			text = Component.translatable("hud.randywinterclassic26.recharging", text, time(ticks));
		}
		draw(graphics, ModItems.SHRIMP_CHARM, text, ticks > 0 ? RECHARGING : READY, y);
		return y - 18;
	}

	/** Draws one charm's row at {@code y} if it's worn; returns where the next row goes. */
	private static int row(GuiGraphicsExtractor graphics, LocalPlayer player, Item charm, AttachmentType<Long> cooldown, String readyKey, String key, int y) {
		if (!Charm.isWearing(player, charm)) {
			return y;
		}
		int ticks = Cooldowns.remainingTicks(player, cooldown);
		draw(graphics, charm, ticks > 0 ? Component.literal(time(ticks))
				: key == null ? Component.translatable(readyKey) : Component.translatable(readyKey, Component.keybind(key)), ticks > 0 ? RECHARGING : READY, y);
		return y - 18;
	}

	/** The Rival's phasing: how much is left. */
	private static int phase(GuiGraphicsExtractor graphics, LocalPlayer player, int y) {
		if (!Charm.isWearing(player, ModItems.RIVAL_CHARM)) {
			return y;
		}
		int left = 100 - player.getAttachedOrElse(RivalPower.PHASE_USED, 0) * 100 / RivalPower.PHASE_TICKS;
		draw(graphics, ModItems.RIVAL_CHARM, Component.translatable("hud.randywinterclassic26.phase", Math.max(left, 0), Component.keybind("key.randywinterclassic26.phase")), left < 30 ? LOW : RECHARGING, y);
		return y - 18;
	}

	/** Icarus' Charm: ready, broken, or how long the wings still need to mend. */
	private static void flight(GuiGraphicsExtractor graphics, LocalPlayer player, int y) {
		if (!Charm.isWearing(player, ModItems.ICARUS_CHARM)) {
			return;
		}
		switch (IcarusPower.state(player)) {
			case IcarusPower.FALLING -> draw(graphics, ModItems.ICARUS_CHARM, Component.translatable("hud.randywinterclassic26.broken"), LOW, y);
			case IcarusPower.MENDING -> draw(graphics, ModItems.ICARUS_CHARM,
					Component.translatable("hud.randywinterclassic26.mending", time(IcarusPower.mendTicks(player))), LOW, y);
			default -> draw(graphics, ModItems.ICARUS_CHARM, Component.translatable("hud.randywinterclassic26.ready"), READY, y);
		}
	}

	private static void draw(GuiGraphicsExtractor graphics, Item charm, Component text, int color, int y) {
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
