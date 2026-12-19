package org.roview.randywinterclassic26.power;

import net.minecraft.world.entity.Entity;
import java.util.function.Supplier;

import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.player.Abilities;

/**
 * Grants flight to whoever wears the Shrimp Charm, and takes it away when they stop.
 * The flight itself (jet physics) is simulated client-side; see ViltrumiteFlight / ViltrumiteCombat.
 */
public final class ViltrumitePower {
	/** Vanilla default. Viltrumite flight uses its own physics (client-side), not this value. */
	private static final float DEFAULT_FLYING_SPEED = 0.05F;

	/** Damage a Viltrumite shrugs off, after armor. Legendary powers and other Viltrumites get through. */
	public static final float DAMAGE_REDUCTION = 0.9F;
	/** Healing: this much health (2 = one heart) every {@link #HEAL_INTERVAL} ticks. */
	public static final float HEAL_AMOUNT = 2.0F;
	public static final int HEAL_INTERVAL = 10;

	private static boolean legendaryStrike;

	private ViltrumitePower() {
	}

	/** Runs a Legendary charm's damage, which a Viltrumite's toughness doesn't reduce. */
	public static <T> T legendary(Supplier<T> damage) {
		legendaryStrike = true;
		try {
			return damage.get();
		} finally {
			legendaryStrike = false;
		}
	}

	/**
	 * Whether area powers should leave this alone entirely (no damage, fire or knockback): a player who is creative, or
	 * whom {@code user} isn't allowed to hurt (PvP off, or a teammate without friendly fire).
	 */
	public static boolean spared(ServerPlayer user, Entity entity) {
		return entity instanceof Player other && (other.isCreative() || !user.canHarmPlayer(other));
	}

	/** Fraction of this damage a Viltrumite ignores. */
	public static float reduction(Player player, DamageSource source) {
		if (!ViltrumiteFlight.isViltrumite(player) || legendaryStrike
				|| (source.getDirectEntity() instanceof Player attacker && attacker != player && ViltrumiteFlight.isViltrumite(attacker))) {
			return 0.0F;
		}
		return DAMAGE_REDUCTION;
	}

	private static void sustain(ServerPlayer player) {
		if (!ViltrumiteFlight.isViltrumite(player) || !player.isAlive()) {
			return;
		}
		if (player.tickCount % HEAL_INTERVAL == 0 && player.getHealth() < player.getMaxHealth()) {
			player.heal(HEAL_AMOUNT);
		}
		player.getFoodData().setFoodLevel(20);
		player.setAirSupply(player.getMaxAirSupply());
	}

	public static void init() {
		ServerTickEvents.END_SERVER_TICK.register(ViltrumitePower::tick);
	}

	private static void tick(MinecraftServer server) {
		for (ServerPlayer player : server.getPlayerList().getPlayers()) {
			sustain(player);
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
