package org.roview.randywinterclassic26.power;

import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.server.level.ServerPlayer;

import org.roview.randywinterclassic26.charm.Charm;
import org.roview.randywinterclassic26.item.ModItems;

/**
 * Health charms: extra hearts are charm attributes (ModItems); this adds the Rare and Epic tiers' regeneration,
 * which works on an empty stomach and fills the new hearts after you put the charm on.
 */
public final class HealthPower {
	/** Ticks per half-heart healed: Health Charm 4 s, Super Health Charm 1.5 s. */
	public static final int REGEN_INTERVAL = 80;
	public static final int SUPER_REGEN_INTERVAL = 30;

	private HealthPower() {
	}

	/** Ticks between heals, or 0 for none. */
	public static int regenInterval(ServerPlayer player) {
		if (Charm.isWearing(player, ModItems.SUPER_HEALTH_CHARM)) return SUPER_REGEN_INTERVAL;
		if (Charm.isWearing(player, ModItems.HEALTH_CHARM)) return REGEN_INTERVAL;
		return 0;
	}

	public static void init() {
		ServerTickEvents.END_SERVER_TICK.register(server -> {
			for (ServerPlayer player : server.getPlayerList().getPlayers()) {
				int interval = regenInterval(player);
				if (interval > 0 && !player.isDeadOrDying() && player.getHealth() < player.getMaxHealth()
						&& player.tickCount % interval == 0) {
					player.heal(1.0F);
				}
			}
		});
	}
}
