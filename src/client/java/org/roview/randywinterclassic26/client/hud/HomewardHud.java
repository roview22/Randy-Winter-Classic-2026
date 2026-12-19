package org.roview.randywinterclassic26.client.hud;

import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.GlobalPos;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;

import org.roview.randywinterclassic26.RandyWinterClassic26;
import org.roview.randywinterclassic26.emblem.EmblemRarity;
import org.roview.randywinterclassic26.item.ModItems;
import org.roview.randywinterclassic26.network.HomePayload;
import org.roview.randywinterclassic26.power.CommonPowers;

/** Homeward Totem: a small "⌂ 152m ↗" pointer to your respawn point in the top-left corner. */
public final class HomewardHud {
	private static final String[] ARROWS = {"↑", "↗", "→", "↘", "↓", "↙", "←", "↖"};
	private static GlobalPos home;

	private HomewardHud() {
	}

	public static void init() {
		ClientPlayNetworking.registerGlobalReceiver(HomePayload.TYPE, (payload, context) -> home = payload.home());
		HudElementRegistry.attachElementAfter(VanillaHudElements.BOSS_BAR, RandyWinterClassic26.id("homeward"), HomewardHud::draw);
	}

	private static void draw(GuiGraphicsExtractor graphics) {
		Minecraft minecraft = Minecraft.getInstance();
		LocalPlayer player = minecraft.player;
		if (player == null || home == null || !CommonPowers.wears(player, ModItems.HOMEWARD_TOTEM)) {
			return;
		}
		Component text;
		if (!home.dimension().equals(player.level().dimension())) {
			text = Component.translatable("hud.randywinterclassic26.home_elsewhere", home.dimension().identifier().getPath().replace('_', ' '));
		} else {
			double dx = home.pos().getX() + 0.5 - player.getX();
			double dz = home.pos().getZ() + 0.5 - player.getZ();
			int distance = (int) Math.sqrt(dx * dx + dz * dz);
			// Minecraft yaw: 0 = south (+Z), increasing clockwise.
			float targetYaw = (float) Math.toDegrees(Math.atan2(-dx, dz));
			float relative = Mth.wrapDegrees(targetYaw - player.getYRot());
			String arrow = distance < 2 ? "•" : ARROWS[Math.floorMod(Math.round(relative / 45.0F), 8)];
			text = Component.translatable("hud.randywinterclassic26.home", distance, arrow);
		}
		graphics.text(minecraft.font, text, 4, 4, 0xFF000000 | EmblemRarity.COMMON.color(), true);
	}
}
