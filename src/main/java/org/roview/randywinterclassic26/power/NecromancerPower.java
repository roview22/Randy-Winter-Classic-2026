package org.roview.randywinterclassic26.power;

import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.EntityTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import org.jspecify.annotations.Nullable;

import org.roview.randywinterclassic26.charm.Charm;
import org.roview.randywinterclassic26.item.ModItems;

/**
 * Necromancer Charm: undead mobs never target the wearer, and those within {@link #RALLY_RANGE} turn on whoever the
 * wearer fights (hits or is hit by). Against another Necromancer they stay neutral: they help neither side.
 */
public final class NecromancerPower {
	public static final double RALLY_RANGE = 16.0;
	private static final int CLEAR_INTERVAL = 10;

	private NecromancerPower() {
	}

	public static boolean wears(@Nullable Entity entity) {
		return entity instanceof Player player && Charm.isWearing(player, ModItems.NECROMANCER_CHARM);
	}

	private static boolean undead(Entity entity) {
		return entity.is(EntityTypeTags.UNDEAD);
	}

	/** Whether this mob may not target this entity (used by the setTarget mixin). */
	public static boolean spares(Mob mob, @Nullable LivingEntity target) {
		return target != null && wears(target) && undead(mob);
	}

	public static void init() {
		ServerLivingEntityEvents.AFTER_DAMAGE.register((entity, source, base, taken, blocked) -> fought(entity, source));
		ServerLivingEntityEvents.AFTER_DEATH.register(NecromancerPower::fought);
		// Undead that were already angry when the charm went on calm down.
		ServerTickEvents.END_SERVER_TICK.register(server -> {
			if (server.getTickCount() % CLEAR_INTERVAL != 0) {
				return;
			}
			for (ServerPlayer player : server.getPlayerList().getPlayers()) {
				if (wears(player) && player.isAlive()) {
					for (Mob mob : player.level().getEntitiesOfClass(Mob.class, player.getBoundingBox().inflate(RALLY_RANGE * 2),
							m -> undead(m) && m.getTarget() == player)) {
						mob.setTarget(null);
					}
				}
			}
		});
	}

	private static void fought(LivingEntity victim, DamageSource source) {
		Entity attacker = source.getEntity();
		if (victim instanceof ServerPlayer player && wears(player) && attacker instanceof LivingEntity enemy) {
			rally(player, enemy);
		} else if (attacker instanceof ServerPlayer player && wears(player)) {
			rally(player, victim);
		}
	}

	private static void rally(ServerPlayer necromancer, LivingEntity enemy) {
		// Neutral in a fight between Necromancers; and the dead don't turn on their own kind.
		if (enemy == necromancer || wears(enemy) || undead(enemy) || !enemy.isAlive()) {
			return;
		}
		if (enemy instanceof Player other && (other.isCreative() || other.isSpectator() || !necromancer.canHarmPlayer(other))) {
			return;
		}
		for (Mob mob : necromancer.level().getEntitiesOfClass(Mob.class, necromancer.getBoundingBox().inflate(RALLY_RANGE),
				m -> m != enemy && undead(m) && m.isAlive())) {
			mob.setTarget(enemy);
		}
	}
}
