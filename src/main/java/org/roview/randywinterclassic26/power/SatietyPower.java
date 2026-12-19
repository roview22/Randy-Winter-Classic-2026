package org.roview.randywinterclassic26.power;

import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.server.level.ServerPlayer;

import org.roview.randywinterclassic26.charm.Charm;
import org.roview.randywinterclassic26.item.ModItems;

/** Satiety Charm: the hunger bar stays full (and is hidden, CharmHud). */
public final class SatietyPower {
	private SatietyPower() {
	}

	public static void init() {
		ServerTickEvents.END_SERVER_TICK.register(server -> {
			for (ServerPlayer player : server.getPlayerList().getPlayers()) {
				if (Charm.isWearing(player, ModItems.SATIETY_CHARM)) {
					player.getFoodData().setFoodLevel(20);
				}
			}
		});
	}
}
