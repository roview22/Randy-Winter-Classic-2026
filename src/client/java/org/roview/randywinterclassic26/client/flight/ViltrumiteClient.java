package org.roview.randywinterclassic26.client.flight;

import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.world.phys.HitResult;

import org.roview.randywinterclassic26.client.CharmKeys;
import org.roview.randywinterclassic26.RandyWinterClassic26;
import org.roview.randywinterclassic26.network.ViltrumiteMovePayload;
import org.roview.randywinterclassic26.power.ViltrumiteFlight;

/**
 * The Viltrumite's move keys. I: ground slam (in the air). V: grab, then throw. Hold attack with an empty hand,
 * not aiming at a block, and let go when it's full: charged punch.
 */
public final class ViltrumiteClient {
	public static final int CHARGE_TICKS = 20;
	private static final int BAR = 10;

	private static KeyMapping slamKey;
	private static KeyMapping grabKey;
	private static KeyMapping gentleKey;
	private static int charge;

	private ViltrumiteClient() {
	}

	public static void init() {
		slamKey = CharmKeys.shrimp(key("key.randywinterclassic26.slam", InputConstants.KEY_V));
		grabKey = CharmKeys.shrimp(key("key.randywinterclassic26.grab", InputConstants.KEY_C));
		gentleKey = key("key.randywinterclassic26.gentle", InputConstants.KEY_N);
		ClientTickEvents.END_CLIENT_TICK.register(ViltrumiteClient::tick);
		HudElementRegistry.attachElementAfter(VanillaHudElements.BOSS_BAR, RandyWinterClassic26.id("viltrumite"), ViltrumiteClient::draw);
	}

	private static KeyMapping key(String name, int code) {
		return KeyMappingHelper.registerKeyMapping(new KeyMapping(name, InputConstants.Type.KEYBOARD, code, CharmKeys.CATEGORY));
	}

	/** Under the crosshair, clear of a Viltrumite's ten rows of hearts: the punch charge, or else the speed gear. */
	private static void draw(GuiGraphicsExtractor graphics) {
		Component text = null;
		// A quick click is an ordinary hit; the bar only shows once it's clearly being held.
		if (charge > 5) {
			int filled = Math.min(charge * BAR / CHARGE_TICKS, BAR);
			text = Component.literal("\u25ae".repeat(filled) + "\u25af".repeat(BAR - filled));
		} else if (ClientViltrumiteFlight.gear() == 2) {
			text = Component.translatable("hud.randywinterclassic26.supersonic");
		} else if (ClientViltrumiteFlight.gear() == 3) {
			text = Component.translatable("hud.randywinterclassic26.hypersonic");
		}
		if (text != null) {
			Minecraft client = Minecraft.getInstance();
			graphics.text(client.font, text, (graphics.guiWidth() - client.font.width(text)) / 2, graphics.guiHeight() / 2 + 14, 0xFFFFFFFF, true);
		}
	}

	private static void tick(Minecraft client) {
		LocalPlayer player = client.player;
		boolean active = player != null && client.gui.screen() == null && ViltrumiteFlight.isViltrumite(player) && !player.isSpectator();
		while (slamKey.consumeClick()) {
			if (active && !CharmKeys.leftToOthers(player, slamKey) && !org.roview.randywinterclassic26.power.ViltrumiteCombat.gentle(player)) {
				ClientViltrumiteFlight.startSlam(player);
			}
		}
		while (gentleKey.consumeClick()) {
			if (active) {
				ClientPlayNetworking.send(new ViltrumiteMovePayload(ViltrumiteMovePayload.GENTLE));
			}
		}
		while (grabKey.consumeClick()) {
			if (active && !CharmKeys.leftToOthers(player, grabKey)) {
				ClientPlayNetworking.send(new ViltrumiteMovePayload(ViltrumiteMovePayload.GRAB));
			}
		}

		boolean charging = active && client.options.keyAttack.isDown() && player.getMainHandItem().isEmpty()
				&& (client.hitResult == null || client.hitResult.getType() != HitResult.Type.BLOCK);
		if (charging) {
			charge++;
		} else {
			if (charge >= CHARGE_TICKS && active && !client.options.keyAttack.isDown()) {
				ClientPlayNetworking.send(new ViltrumiteMovePayload(ViltrumiteMovePayload.PUNCH));
			}
			charge = 0;
		}
	}
}
