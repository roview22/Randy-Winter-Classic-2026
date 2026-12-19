package org.roview.randywinterclassic26.power;

import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.core.Holder;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;

import org.roview.randywinterclassic26.charm.Charm;
import org.roview.randywinterclassic26.item.ModItems;

/** Tide Charm: breathe underwater, swim fast, and be stronger and tougher while in water. */
public final class TidePower {
	/** Effect levels, counting from 0. */
	public static final int STRENGTH_LEVEL = 1;
	public static final int RESISTANCE_LEVEL = 1;
	/** Effects are topped up this often and outlast leaving the water by under two seconds. */
	private static final int REFRESH = 10;
	private static final int DURATION = 40;

	private TidePower() {
	}

	public static void init() {
		ServerTickEvents.END_SERVER_TICK.register(server -> server.getPlayerList().getPlayers().forEach(TidePower::tick));
	}

	private static void tick(ServerPlayer player) {
		if (!Charm.isWearing(player, ModItems.TIDE_CHARM) || !player.isAlive() || player.isSpectator()) {
			return;
		}
		player.setAirSupply(player.getMaxAirSupply());
		if (player.isInWater() && player.tickCount % REFRESH == 0) {
			give(player, MobEffects.STRENGTH, STRENGTH_LEVEL, true);
			give(player, MobEffects.RESISTANCE, RESISTANCE_LEVEL, true);
			give(player, MobEffects.DOLPHINS_GRACE, 0, false);
		}
	}

	private static void give(ServerPlayer player, Holder<MobEffect> effect, int level, boolean icon) {
		player.addEffect(new MobEffectInstance(effect, DURATION, level, true, false, icon));
	}
}
