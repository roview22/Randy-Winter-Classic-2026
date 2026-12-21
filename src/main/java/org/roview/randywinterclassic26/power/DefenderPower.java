package org.roview.randywinterclassic26.power;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.animal.golem.IronGolem;
import net.minecraft.world.entity.animal.wolf.Wolf;
import net.minecraft.world.entity.animal.wolf.WolfSoundVariants;
import net.minecraft.world.item.Item;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

import org.roview.randywinterclassic26.charm.Charm;
import org.roview.randywinterclassic26.item.ModItems;

/**
 * Ironclad Charm (an iron golem comes when you're hurt, 5 minute wait) and Wolfpack Charm (a tamed wolf for each
 * heart you lose, at most 30 alive, each gone after 30 seconds). The helpers are real mobs, loyal to their owner, that
 * pick on whoever hurt them. They vanish when the owner dies, logs out or takes the charm off, they leave no drops or
 * experience, and the golem is also replaced by the next one.
 */
public final class DefenderPower {
	public static final int IRONCLAD_COOLDOWN_TICKS = 6000;
	public static final int WOLF_LIFETIME_TICKS = 600;
	public static final int MAX_WOLVES = 30;
	/** A helper this far from its owner is brought back. */
	private static final double LEASH = 24.0;
	private static final String TAG = "randywinterclassic26_summon";

	private record Summon(Mob mob, long expires) {
	}

	private static final Map<UUID, List<Summon>> GOLEMS = new HashMap<>();
	private static final Map<UUID, List<Summon>> WOLVES = new HashMap<>();

	private DefenderPower() {
	}

	public static int wolves(Entity owner) {
		return WOLVES.getOrDefault(owner.getUUID(), List.of()).size();
	}

	public static @Nullable Mob golem(Entity owner) {
		List<Summon> list = GOLEMS.get(owner.getUUID());
		return list == null || list.isEmpty() ? null : list.get(0).mob();
	}

	/** For tests: every wolf of this owner is due to leave now. */
	public static void expireWolves(Entity owner) {
		List<Summon> list = WOLVES.get(owner.getUUID());
		if (list != null) {
			list.replaceAll(s -> new Summon(s.mob(), 0L));
		}
	}

	public static void init() {
		ServerLivingEntityEvents.AFTER_DAMAGE.register((entity, source, base, taken, blocked) -> {
			if (entity instanceof ServerPlayer player && taken > 0.0F && player.isAlive()) {
				LivingEntity attacker = source.getEntity() instanceof LivingEntity living && living != player ? living : null;
				hurt(player, taken, attacker);
			}
		});
		// A helper that dies just disappears: no iron, no experience.
		ServerLivingEntityEvents.ALLOW_DEATH.register((entity, source, amount) -> {
			if (entity instanceof Mob mob && mob.entityTags().contains(TAG)) {
				mob.discard();
				return false;
			}
			return true;
		});
		ServerTickEvents.END_SERVER_TICK.register(DefenderPower::tick);
		ServerPlayerEvents.LEAVE.register(player -> dismiss(player.getUUID()));
		ServerLivingEntityEvents.AFTER_DEATH.register((entity, source) -> {
			if (entity instanceof ServerPlayer player) {
				dismiss(player.getUUID());
			}
		});
		ServerLifecycleEvents.SERVER_STOPPING.register(server -> {
			GOLEMS.keySet().forEach(id -> discard(GOLEMS.get(id)));
			WOLVES.keySet().forEach(id -> discard(WOLVES.get(id)));
			GOLEMS.clear();
			WOLVES.clear();
		});
		// One left in the world by a crash belongs to nobody.
		ServerEntityEvents.ENTITY_LOAD.register((entity, level) -> {
			if (entity.entityTags().contains(TAG) && !tracked(entity)) {
				entity.discard();
			}
		});
	}

	/** The helper being added to the world right now (it is tracked a moment later). */
	private static @Nullable Entity spawning;

	private static boolean tracked(Entity entity) {
		return entity == spawning || GOLEMS.values().stream().anyMatch(l -> l.stream().anyMatch(s -> s.mob() == entity))
				|| WOLVES.values().stream().anyMatch(l -> l.stream().anyMatch(s -> s.mob() == entity));
	}

	private static void dismiss(UUID owner) {
		discard(GOLEMS.remove(owner));
		discard(WOLVES.remove(owner));
	}

	private static void discard(@Nullable List<Summon> list) {
		if (list != null) {
			list.forEach(s -> s.mob().discard());
		}
	}

	/** The player lost {@code taken} health to {@code attacker} (or to nothing living). */
	public static void hurt(ServerPlayer player, float taken, @Nullable LivingEntity attacker) {
		LivingEntity target = attacker != null && !(attacker instanceof Mob m && m.entityTags().contains(TAG)) && !ViltrumitePower.spared(player, attacker) ? attacker : null;
		if (Charm.isWearing(player, ModItems.IRONCLAD_CHARM) && Cooldowns.remainingTicks(player, Cooldowns.IRONCLAD) == 0) {
			summonGolem(player, target);
		}
		if (Charm.isWearing(player, ModItems.WOLFPACK_CHARM)) {
			summonWolves(player, (int) Math.ceil(taken / 2.0F), target);
		}
	}

	private static void summonGolem(ServerPlayer player, @Nullable LivingEntity target) {
		ServerLevel level = player.level();
		discard(GOLEMS.remove(player.getUUID()));
		Mob golem = spawn(level, EntityTypes.IRON_GOLEM, player);
		if (golem == null) {
			return;
		}
		((IronGolem) golem).setPlayerCreated(true);
		if (target != null) {
			golem.setTarget(target);
		}
		GOLEMS.computeIfAbsent(player.getUUID(), id -> new ArrayList<>()).add(new Summon(golem, Long.MAX_VALUE));
		Cooldowns.start(player, ModItems.IRONCLAD_CHARM, Cooldowns.IRONCLAD, IRONCLAD_COOLDOWN_TICKS);
	}

	private static void summonWolves(ServerPlayer player, int wanted, @Nullable LivingEntity target) {
		ServerLevel level = player.level();
		List<Summon> list = WOLVES.computeIfAbsent(player.getUUID(), id -> new ArrayList<>());
		int count = Math.min(wanted, MAX_WOLVES - list.size());
		for (int i = 0; i < count; i++) {
			Mob wolf = spawn(level, EntityTypes.WOLF, player);
			if (wolf == null) {
				break;
			}
			randomBreed((Wolf) wolf, level);
			((Wolf) wolf).tame(player);
			((Wolf) wolf).setOrderedToSit(false);
			if (target != null) {
				wolf.setTarget(target);
			}
			list.add(new Summon(wolf, level.getGameTime() + WOLF_LIFETIME_TICKS));
		}
	}

	/** Gives the wolf any of the game's breeds (pale, spotted, snowy, black, ashen, rusty, woods, chestnut, striped) and a random voice. */
	private static void randomBreed(Wolf wolf, ServerLevel level) {
		var breeds = level.registryAccess().lookupOrThrow(Registries.WOLF_VARIANT).listElements().toList();
		if (!breeds.isEmpty()) {
			wolf.setComponent(DataComponents.WOLF_VARIANT, breeds.get(level.getRandom().nextInt(breeds.size())));
		}
		wolf.setComponent(DataComponents.WOLF_SOUND_VARIANT, WolfSoundVariants.pickRandomSoundVariant(level.registryAccess(), level.getRandom()));
	}

	/** A helper of this type near the player. */
	private static @Nullable Mob spawn(ServerLevel level, EntityType<? extends Mob> type, ServerPlayer player) {
		Mob mob = type.create(level, EntitySpawnReason.COMMAND);
		if (mob == null) {
			return null;
		}
		mob.addTag(TAG);
		mob.setPersistenceRequired();
		place(mob, player);
		spawning = mob;
		try {
			level.addFreshEntity(mob);
		} finally {
			spawning = null;
		}
		return mob;
	}

	/** Puts the mob on a free spot a few blocks from the player (on the player if there's none). */
	private static void place(Mob mob, ServerPlayer player) {
		ServerLevel level = player.level();
		Vec3 at = player.position();
		for (int tries = 0; tries < 12; tries++) {
			double angle = level.getRandom().nextDouble() * Math.PI * 2.0;
			double distance = 1.5 + level.getRandom().nextDouble() * 1.5;
			Vec3 spot = player.position().add(Math.cos(angle) * distance, 0.0, Math.sin(angle) * distance);
			mob.snapTo(spot.x, spot.y, spot.z, player.getYRot(), 0.0F);
			if (level.noCollision(mob) && !level.containsAnyLiquid(mob.getBoundingBox())) {
				return;
			}
		}
		mob.snapTo(at.x, at.y, at.z, player.getYRot(), 0.0F);
	}

	private static void tick(MinecraftServer server) {
		long now = server.overworld().getGameTime();
		sweep(server, GOLEMS, ModItems.IRONCLAD_CHARM, now);
		sweep(server, WOLVES, ModItems.WOLFPACK_CHARM, now);
	}

	private static void sweep(MinecraftServer server, Map<UUID, List<Summon>> all, Item charm, long now) {
		for (Iterator<Map.Entry<UUID, List<Summon>>> it = all.entrySet().iterator(); it.hasNext();) {
			Map.Entry<UUID, List<Summon>> entry = it.next();
			ServerPlayer owner = server.getPlayerList().getPlayer(entry.getKey());
			boolean gone = owner == null || !owner.isAlive() || !Charm.isWearing(owner, charm);
			entry.getValue().removeIf(s -> {
				boolean over = gone || s.mob().isRemoved() || now >= s.expires();
				if (over) {
					s.mob().discard();
				} else if (s.mob().level() != owner.level() || s.mob().distanceToSqr(owner) > LEASH * LEASH) {
					// Left behind (or in another dimension): catch up.
					if (s.mob().level() != owner.level()) {
						s.mob().teleport(new net.minecraft.world.level.portal.TeleportTransition(owner.level(), owner.position(), Vec3.ZERO,
								owner.getYRot(), 0.0F, net.minecraft.world.level.portal.TeleportTransition.DO_NOTHING));
					} else {
						place(s.mob(), owner);
					}
				}
				return over;
			});
			if (entry.getValue().isEmpty()) {
				it.remove();
			}
		}
	}
}
