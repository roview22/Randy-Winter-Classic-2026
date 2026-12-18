package org.roview.randywinterclassic26.power;

import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Abilities;

import org.roview.randywinterclassic26.item.ModItems;

/**
 * Grants survival flight to whoever holds the Pink Shrimp, and takes it away when they stop.
 */
public final class ViltrumitePower {
	/** Vanilla creative flying speed is 0.05. */
	private static final float VILTRUMITE_FLYING_SPEED = 0.1F;
	private static final float DEFAULT_FLYING_SPEED = 0.05F;

	private ViltrumitePower() {
	}

	public static void init() {
		ServerTickEvents.END_SERVER_TICK.register(ViltrumitePower::tick);
	}

	public static boolean isViltrumite(ServerPlayer player) {
		return player.isHolding(ModItems.PINK_SHRIMP);
	}

	private static void tick(MinecraftServer server) {
		for (ServerPlayer player : server.getPlayerList().getPlayers()) {
			// Creative and spectator manage their own flight.
			if (player.isCreative() || player.isSpectator()) {
				continue;
			}

			Abilities abilities = player.getAbilities();
			if (isViltrumite(player)) {
				if (!abilities.mayfly || abilities.getFlyingSpeed() != VILTRUMITE_FLYING_SPEED) {
					abilities.mayfly = true;
					abilities.setFlyingSpeed(VILTRUMITE_FLYING_SPEED);
					player.onUpdateAbilities();
				}
			} else if (abilities.mayfly || abilities.getFlyingSpeed() != DEFAULT_FLYING_SPEED) {
				// Lost the shrimp: no more flying. Survival players get no flight from anywhere else.
				abilities.mayfly = false;
				abilities.flying = false;
				abilities.setFlyingSpeed(DEFAULT_FLYING_SPEED);
				player.onUpdateAbilities();
			}
		}
	}
}
