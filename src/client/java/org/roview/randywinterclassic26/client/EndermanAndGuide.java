package org.roview.randywinterclassic26.client;

import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.phys.Vec3;

import org.roview.randywinterclassic26.charm.Charm;
import org.roview.randywinterclassic26.item.ModItems;
import org.roview.randywinterclassic26.network.TeleportPayload;
import org.roview.randywinterclassic26.power.DeathGuidePower;

/** The Enderman Charm's key (N), and the Remembrance Charm's trail, which only you see. */
public final class EndermanAndGuide {
	private static final int TRAIL_INTERVAL = 5;
	private static KeyMapping teleportKey;

	private EndermanAndGuide() {
	}

	public static void init() {
		teleportKey = CharmKeys.shared(ModItems.ENDERMAN_CHARM, KeyMappingHelper.registerKeyMapping(new KeyMapping("key.randywinterclassic26.teleport",
				InputConstants.Type.KEYBOARD, InputConstants.KEY_V, CharmKeys.CATEGORY)));
		ClientTickEvents.END_CLIENT_TICK.register(EndermanAndGuide::tick);
	}

	private static void tick(Minecraft client) {
		while (teleportKey.consumeClick()) {
			if (client.player != null && client.gui.screen() == null && Charm.isWearing(client.player, ModItems.ENDERMAN_CHARM)
					&& !CharmKeys.takenByShrimp(client.player, teleportKey)) {
				ClientPlayNetworking.send(TeleportPayload.INSTANCE);
			}
		}
		if (client.level == null || client.player == null || client.isPaused() || client.player.tickCount % TRAIL_INTERVAL != 0
				|| !Charm.isWearing(client.player, ModItems.REMEMBRANCE_CHARM)) {
			return;
		}
		for (Vec3 point : DeathGuidePower.trail(client.player)) {
			client.level.addParticle(ParticleTypes.SOUL_FIRE_FLAME, point.x, point.y, point.z, 0, 0, 0);
		}
	}
}
