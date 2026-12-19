package org.roview.randywinterclassic26.power;

import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Abilities;

/**
 * Grants flight to whoever wears the Shrimp Charm, and takes it away when they stop.
 * The flight itself (jet physics) is simulated client-side; see ViltrumiteFlight / ViltrumiteCombat.
 */
public final class ViltrumitePower {
	/** Vanilla default. Viltrumite flight uses its own physics (client-side), not this value. */
	private static final float DEFAULT_FLYING_SPEED = 0.05F;

	private ViltrumitePower() {
	}

	public static void init() {
		ServerTickEvents.END_SERVER_TICK.register(ViltrumitePower::tick);
	}

	private static void tick(MinecraftServer server) {
		for (ServerPlayer player : server.getPlayerList().getPlayers()) {
			// Creative and spectator manage their own flight.
			if (player.isCreative() || player.isSpectator()) {
				continue;
			}

			Abilities abilities = player.getAbilities();
			if (ViltrumiteFlight.isViltrumite(player) || IcarusPower.canFly(player)) {
				if (!abilities.mayfly || abilities.getFlyingSpeed() != DEFAULT_FLYING_SPEED) {
					abilities.mayfly = true;
					abilities.setFlyingSpeed(DEFAULT_FLYING_SPEED);
					player.onUpdateAbilities();
				}
			} else if (abilities.mayfly || abilities.getFlyingSpeed() != DEFAULT_FLYING_SPEED) {
				// Took the charm off: no more flying. Survival players get no flight from anywhere else.
				abilities.mayfly = false;
				abilities.flying = false;
				abilities.setFlyingSpeed(DEFAULT_FLYING_SPEED);
				player.onUpdateAbilities();
			}
		}
	}
}
