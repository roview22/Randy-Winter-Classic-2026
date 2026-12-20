package org.roview.randywinterclassic26.client;

import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.client.resources.DefaultPlayerSkin;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.player.PlayerSkin;
import org.jspecify.annotations.Nullable;

import org.roview.randywinterclassic26.charm.Charm;
import org.roview.randywinterclassic26.item.ModItems;
import org.roview.randywinterclassic26.network.MorphPayload;
import org.roview.randywinterclassic26.power.MorphPower;
import org.roview.randywinterclassic26.power.XrayPower;

/** The morph key (Mimic and Prop Charms), and what clients need to draw a Mimic. */
public final class MorphClient {
	private static KeyMapping key;

	private MorphClient() {
	}

	public static void init() {
		key = KeyMappingHelper.registerKeyMapping(new KeyMapping("key.randywinterclassic26.morph",
				InputConstants.Type.KEYBOARD, InputConstants.KEY_PERIOD, CharmKeys.CATEGORY));
		ClientTickEvents.END_CLIENT_TICK.register(client -> {
			while (key.consumeClick()) {
				if (client.player != null && client.gui.screen() == null
						&& (Charm.isWearing(client.player, ModItems.MIMIC_CHARM) || Charm.isWearing(client.player, ModItems.PROP_CHARM))) {
					ClientPlayNetworking.send(MorphPayload.INSTANCE);
				}
			}
		});
	}

	/** Whether this client sees the player's real self: an X-Ray wearer does. */
	public static boolean seesThrough(Player player) {
		Player viewer = Minecraft.getInstance().player;
		return viewer != null && XrayPower.outlines(viewer, player);
	}

	/** The skin a Mimic is drawn with, or null to draw the player's own. */
	public static @Nullable PlayerSkin mimicSkin(Player player) {
		MorphPower.Morph morph = MorphPower.morph(player);
		if (morph == null || morph.player().isEmpty() || seesThrough(player)) {
			return null;
		}
		var connection = Minecraft.getInstance().getConnection();
		PlayerInfo info = connection == null ? null : connection.getPlayerInfo(morph.player().get());
		return info == null ? DefaultPlayerSkin.get(morph.player().get()) : info.getSkin();
	}
}
