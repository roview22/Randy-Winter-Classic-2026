package org.roview.randywinterclassic26.power;

import net.minecraft.network.chat.Component;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.effect.MobEffectInstance;
import net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents;
import java.util.Optional;
import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.UUID;

import org.jspecify.annotations.Nullable;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.PositionMoveRotation;
import net.minecraft.world.entity.Relative;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Explosion;
import net.minecraft.world.level.ExplosionDamageCalculator;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import org.roview.randywinterclassic26.network.ViltrumiteMovePayload;

/**
 * The Viltrumite's three moves: a charged punch, grab-carry-throw, and the ground slam. All server side; the client
 * only says which was used (ViltrumiteClient). Terrain damage follows the same rules as flying: natural blocks only,
 * and none with the viltrumite_griefing gamerule off.
 */
public final class ViltrumiteMoves {
	public static final float PUNCH_DAMAGE = 60.0F;
	public static final double PUNCH_LAUNCH = 4.0;
	public static final double PUNCH_REACH = 6.0;
	private static final int PUNCH_COOLDOWN = 30;

	public static final double GRAB_REACH = 5.0;
	public static final double THROW_SPEED = 3.5;
	/** A victim is let go after this long. */
	public static final int MAX_HOLD_TICKS = 20 * 8;
	private static final int GRAB_COOLDOWN = 20 * 3;
	/** Damage per half second to a victim dragged through blocks. */
	private static final float DRAG_DAMAGE = 8.0F;

	/** Damage per block/tick of speed when a thrown or punched victim hits something. */
	public static final float CRASH_DAMAGE_PER_SPEED = 8.0F;

	public static final float SLAM_DAMAGE = 40.0F;
	public static final double SLAM_RADIUS = 10.0;
	private static final float SLAM_CRATER = 7.0F;
	private static final int SLAM_COOLDOWN = 20 * 5;

	private static final Map<UUID, Hold> HELD = new HashMap<>();
	private static final Map<LivingEntity, Flight> THROWN = new HashMap<>();

	private ViltrumiteMoves() {
	}

	private static final class Hold {
		final LivingEntity victim;
		int ticks;

		Hold(LivingEntity victim) {
			this.victim = victim;
		}
	}

	private static final class Flight {
		final ServerPlayer thrower;
		Vec3 velocity;
		int ticks;

		Flight(ServerPlayer thrower, Vec3 velocity) {
			this.thrower = thrower;
			this.velocity = velocity;
		}
	}

	public static void init() {
		PayloadTypeRegistry.serverboundPlay().register(ViltrumiteMovePayload.TYPE, ViltrumiteMovePayload.CODEC);
		ServerPlayNetworking.registerGlobalReceiver(ViltrumiteMovePayload.TYPE, (payload, context) -> {
			switch (payload.move()) {
				case ViltrumiteMovePayload.PUNCH -> punch(context.player());
				case ViltrumiteMovePayload.GRAB -> grab(context.player());
				case ViltrumiteMovePayload.SLAM -> slam(context.player());
				case ViltrumiteMovePayload.GENTLE -> toggleGentle(context.player());
				default -> {
				}
			}
		});
		// Logging out lets go; otherwise the hold would resume, wherever the victim is, on the next login.
		ServerPlayerEvents.LEAVE.register(player -> HELD.remove(player.getUUID()));
		ServerTickEvents.END_SERVER_TICK.register(server -> {
			for (ServerPlayer player : server.getPlayerList().getPlayers()) {
				Hold hold = HELD.get(player.getUUID());
				if (hold != null) {
					carry(player, hold);
				}
			}
			for (Iterator<Map.Entry<LivingEntity, Flight>> it = THROWN.entrySet().iterator(); it.hasNext(); ) {
				Map.Entry<LivingEntity, Flight> entry = it.next();
				if (!fly(entry.getKey(), entry.getValue())) {
					it.remove();
				}
			}
		});
	}

	public static boolean isHeldBy(Entity entity, ServerPlayer holder) {
		Hold hold = HELD.get(holder.getUUID());
		return hold != null && hold.victim == entity;
	}

	public static @Nullable LivingEntity held(ServerPlayer holder) {
		Hold hold = HELD.get(holder.getUUID());
		return hold == null ? null : hold.victim;
	}

	/** Switch gentle mode on or off (see {@link ViltrumiteCombat#GENTLE}). Returns the new state. */
	public static boolean toggleGentle(ServerPlayer player) {
		if (!able(player)) {
			return false;
		}
		boolean now = !ViltrumiteCombat.gentle(player);
		player.setAttached(ViltrumiteCombat.GENTLE, now);
		player.level().playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 1.0F, now ? 1.4F : 0.8F);
		player.sendOverlayMessage(Component.translatable(now ? "gui.randywinterclassic26.gentle_on" : "gui.randywinterclassic26.gentle_off"));
		return now;
	}

	private static boolean able(ServerPlayer player) {
		return ViltrumiteFlight.isViltrumite(player) && player.isAlive() && !player.isSpectator();
	}

	private static boolean ready(AttachmentType<Long> move, ServerPlayer player) {
		return Cooldowns.remainingTicks(player, move) == 0;
	}

	// Not Cooldowns.start: these shouldn't grey out the charm's icon.
	private static void cooldown(AttachmentType<Long> move, ServerPlayer player, int ticks) {
		player.setAttached(move, player.level().getGameTime() + ticks);
	}

	/** The nearest creature along the player's view within {@code reach}, not behind a block. */
	private static @Nullable LivingEntity target(ServerPlayer player, double reach) {
		Vec3 from = player.getEyePosition();
		Vec3 to = from.add(player.getViewVector(1.0F).scale(reach));
		HitResult wall = player.level().clip(new ClipContext(from, to, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player));
		double nearest = wall.getType() == HitResult.Type.MISS ? reach * reach : from.distanceToSqr(wall.getLocation());
		LivingEntity found = null;
		for (Entity entity : player.level().getEntities(player, new AABB(from, to).inflate(1.0),
				e -> e instanceof LivingEntity && e.isAlive() && !e.isSpectator())) {
			AABB box = entity.getBoundingBox().inflate(0.4);
			double distance = box.contains(from) ? 0.0 : box.clip(from, to).map(from::distanceToSqr).orElse(Double.MAX_VALUE);
			if (distance < nearest) {
				nearest = distance;
				found = (LivingEntity) entity;
			}
		}
		return found;
	}

	/** A fully charged punch: huge damage, and the target flies, through walls if they are natural. */
	public static boolean punch(ServerPlayer player) {
		if (!able(player) || !ready(Cooldowns.PUNCH, player)) {
			return false;
		}
		LivingEntity victim = target(player, PUNCH_REACH);
		if (victim == null) {
			return false;
		}
		cooldown(Cooldowns.PUNCH, player, PUNCH_COOLDOWN);
		ServerLevel level = player.level();
		if (!victim.hurtServer(level, player.damageSources().playerAttack(player), PUNCH_DAMAGE)) {
			return false;
		}
		level.sendParticles(ParticleTypes.SONIC_BOOM, victim.getX(), victim.getY(0.5), victim.getZ(), 1, 0, 0, 0, 0);
		level.playSound(null, victim.getX(), victim.getY(), victim.getZ(), SoundEvents.WARDEN_SONIC_BOOM, SoundSource.PLAYERS, 2.0F, 0.7F);
		if (victim.isAlive()) {
			launch(player, victim, player.getViewVector(1.0F).scale(PUNCH_LAUNCH).add(0, 0.25, 0));
		}
		return true;
	}

	/** Grab what's in front; or, already holding something, throw it. */
	public static boolean grab(ServerPlayer player) {
		if (!able(player)) {
			return false;
		}
		Hold hold = HELD.remove(player.getUUID());
		if (hold != null) {
			if (hold.victim.isAlive() && hold.victim.level() == player.level() && ViltrumiteCombat.gentle(player)) {
				// Put down gently: a slow fall, and no cooldown.
				hold.victim.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, 200, 0, true, false));
				hold.victim.resetFallDistance();
				return true;
			}
			if (hold.victim.isAlive() && hold.victim.level() == player.level()) {
				launch(player, hold.victim, player.getViewVector(1.0F).scale(THROW_SPEED));
				player.level().playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.PLAYER_ATTACK_SWEEP, SoundSource.PLAYERS, 1.5F, 0.6F);
			}
			cooldown(Cooldowns.GRAB, player, GRAB_COOLDOWN);
			return true;
		}
		if (!ready(Cooldowns.GRAB, player)) {
			return false;
		}
		LivingEntity victim = target(player, GRAB_REACH);
		if (victim == null || victim.getType() == EntityTypes.ENDER_DRAGON || victim.isPassenger()
				|| (victim instanceof ServerPlayer other && (other.isCreative() || !player.canHarmPlayer(other) || HELD.containsKey(other.getUUID())))
				|| HELD.values().stream().anyMatch(h -> h.victim == victim)) {
			return false;
		}
		THROWN.remove(victim);
		HELD.put(player.getUUID(), new Hold(victim));
		player.level().playSound(null, victim.getX(), victim.getY(), victim.getZ(), SoundEvents.PLAYER_ATTACK_STRONG, SoundSource.PLAYERS, 1.5F, 0.8F);
		return true;
	}

	private static void carry(ServerPlayer player, Hold hold) {
		LivingEntity victim = hold.victim;
		boolean gentle = ViltrumiteCombat.gentle(player);
		if (!able(player) || !victim.isAlive() || victim.isRemoved() || victim.level() != player.level() || (!gentle && ++hold.ticks > MAX_HOLD_TICKS)) {
			HELD.remove(player.getUUID());
			if (victim.isAlive() && gentle) {
				victim.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, 200, 0, true, false));
			} else {
				cooldown(Cooldowns.GRAB, player, GRAB_COOLDOWN);
			}
			return;
		}
		ServerLevel level = player.level();
		Vec3 look = player.getViewVector(1.0F);
		Vec3 spot = player.getEyePosition().add(look.scale(1.6)).subtract(0, victim.getBbHeight() * 0.6, 0);
		AABB there = victim.getDimensions(victim.getPose()).makeBoundingBox(spot);
		if (!level.noCollision(victim, there)) {
			// Dragged through the terrain: the victim does the digging, and it hurts. (Gentle: nothing breaks, nobody is hurt.)
			smash(player, level, there);
			if (hold.ticks % 10 == 0 && !gentle) {
				victim.hurtServer(level, player.damageSources().playerAttack(player), DRAG_DAMAGE);
			}
			if (!level.noCollision(victim, there)) {
				spot = player.position();
			}
		}
		move(victim, spot);
	}

	private static void move(LivingEntity victim, Vec3 to) {
		victim.resetFallDistance();
		victim.setDeltaMovement(Vec3.ZERO);
		if (victim instanceof ServerPlayer player) {
			// Keep their own view direction.
			player.connection.teleport(new PositionMoveRotation(to, Vec3.ZERO, 0.0F, 0.0F), Relative.ROTATION);
			// Or vanilla disconnects them for flying after four seconds in the air.
			player.connection.resetFlyingTicks();
		} else {
			victim.teleportTo(to.x, to.y, to.z);
		}
	}

	private static void launch(ServerPlayer thrower, LivingEntity victim, Vec3 velocity) {
		Flight flight = new Flight(thrower, velocity);
		THROWN.put(victim, flight);
		if (!victim.level().noCollision(victim, victim.getBoundingBox().move(velocity))) {
			smash(thrower, thrower.level(), victim.getBoundingBox().expandTowards(velocity));
		}
		victim.setDeltaMovement(velocity);
		// Players move client-side; make sure the launch reaches them.
		victim.syncVelocity = true;
	}

	/** One tick of a thrown victim's path, predicted: clear it, or crash. Returns false once the flight is over. */
	private static boolean fly(LivingEntity victim, Flight flight) {
		if (!victim.isAlive() || victim.isRemoved() || victim.level() != flight.thrower.level()) {
			return false;
		}
		ServerLevel level = flight.thrower.level();
		double speed = flight.velocity.length();
		if (speed < 0.8 || ++flight.ticks > 40) {
			return false;
		}
		AABB next = victim.getBoundingBox().move(flight.velocity);
		smash(flight.thrower, level, victim.getBoundingBox().expandTowards(flight.velocity));
		if (ViltrumiteCombat.gentle(flight.thrower) && !level.noCollision(victim, next)) {
			return false;
		}
		level.sendParticles(ParticleTypes.CLOUD, victim.getX(), victim.getY(0.5), victim.getZ(), 4, 0.2, 0.2, 0.2, 0.01);
		if (!level.noCollision(victim, next)) {
			// Or the punch that launched them would still be shielding them from the crash.
			victim.damageCooldownTime = 0;
			victim.hurtServer(level, flight.thrower.damageSources().playerAttack(flight.thrower), (float) speed * CRASH_DAMAGE_PER_SPEED);
			crater(flight.thrower, victim.position(), (float) Math.min(speed, 3.0));
			return false;
		}
		flight.velocity = flight.velocity.scale(0.92).subtract(0, 0.08, 0);
		return true;
	}

	/** Break the breakable blocks in a box. */
	private static void smash(ServerPlayer player, ServerLevel level, AABB box) {
		if (!ViltrumiteCombat.maySmash(player)) {
			return;
		}
		int broken = 0;
		for (BlockPos pos : BlockPos.betweenClosed(box)) {
			BlockState state = level.getBlockState(pos);
			if (ViltrumiteFlight.canSmash(state, level, pos) && level.mayInteract(player, pos)) {
				if (broken++ % 8 == 0) {
					level.destroyBlock(pos, true, player);
				} else {
					ViltrumiteFlight.breakDropping(level, player, pos, state, state.getFluidState().createLegacyBlock());
				}
			}
		}
	}

	/** An explosion that tears up anything breakable and leaves the Viltrumite alone. */
	static void crater(ServerPlayer player, Vec3 at, float power) {
		ServerLevel level = player.level();
		Level.ExplosionInteraction terrain = ViltrumiteCombat.maySmash(player)
				? Level.ExplosionInteraction.BLOCK
				: Level.ExplosionInteraction.NONE;
		ExplosionDamageCalculator calculator = new ExplosionDamageCalculator() {
			@Override
			public boolean shouldBlockExplode(Explosion explosion, BlockGetter getter, BlockPos pos, BlockState state, float strength) {
				return ViltrumiteFlight.canSmash(state, getter, pos);
			}

			@Override
			public Optional<Float> getBlockExplosionResistance(Explosion explosion, BlockGetter getter, BlockPos pos, BlockState state,
					FluidState fluid) {
				// No tougher than stone, or the blast would spare obsidian and the like.
				Optional<Float> resistance = super.getBlockExplosionResistance(explosion, getter, pos, state, fluid);
				return ViltrumiteFlight.canSmash(state, getter, pos) ? resistance.map(value -> Math.min(value, 6.0F)) : resistance;
			}

			@Override
			public boolean shouldDamageEntity(Explosion explosion, Entity entity) {
				return entity != player && !ViltrumitePower.spared(player, entity) && super.shouldDamageEntity(explosion, entity);
			}

			@Override
			public float getKnockbackMultiplier(Entity entity) {
				return entity == player || ViltrumitePower.spared(player, entity) ? 0.0F : super.getKnockbackMultiplier(entity);
			}
		};
		// The blast itself only hurts and throws: an explosion's drops mostly decay away, so the terrain is broken
		// by hand below and gives its full drops.
		level.explode(player, null, calculator, at.x, at.y, at.z, power, false, Level.ExplosionInteraction.NONE);
		if (terrain == Level.ExplosionInteraction.BLOCK) {
			int radius = (int) Math.ceil(power);
			BlockPos centre = BlockPos.containing(at);
			for (BlockPos pos : BlockPos.betweenClosed(centre.offset(-radius, -radius, -radius), centre.offset(radius, radius, radius))) {
				if (pos.distToCenterSqr(at) > power * power) {
					continue;
				}
				BlockState state = level.getBlockState(pos);
				if (ViltrumiteFlight.canSmash(state, level, pos) && level.mayInteract(player, pos)) {
					ViltrumiteFlight.breakDropping(level, player, pos.immutable(), state, state.getFluidState().createLegacyBlock());
				}
			}
		}
	}

	/** The end of a slam dive: a crater, and everything around is hurt and thrown. */
	public static boolean slam(ServerPlayer player) {
		if (!able(player) || ViltrumiteCombat.gentle(player) || !ready(Cooldowns.SLAM, player)) {
			return false;
		}
		cooldown(Cooldowns.SLAM, player, SLAM_COOLDOWN);
		ServerLevel level = player.level();
		Vec3 at = player.position();
		// Hurt first: afterwards the explosion's brief damage immunity would swallow the hit.
		for (LivingEntity target : level.getEntitiesOfClass(LivingEntity.class, player.getBoundingBox().inflate(SLAM_RADIUS),
				e -> e != player && e.isAlive() && !e.isSpectator() && !ViltrumitePower.spared(player, e))) {
			double distance = target.position().distanceTo(at);
			if (distance > SLAM_RADIUS) {
				continue;
			}
			// Full damage up close, half at the edge.
			float damage = SLAM_DAMAGE * (float) (1.0 - 0.5 * distance / SLAM_RADIUS);
			target.hurtServer(level, player.damageSources().playerAttack(player), damage);
			Vec3 away = target.position().subtract(at).multiply(1, 0, 1).normalize();
			target.push(away.x * 1.5, 0.9, away.z * 1.5);
			target.syncVelocity = true;
		}
		crater(player, at, SLAM_CRATER);
		level.sendParticles(ParticleTypes.EXPLOSION_EMITTER, at.x, at.y, at.z, 3, 2.0, 0.2, 2.0, 0);
		level.sendParticles(ParticleTypes.POOF, at.x, at.y + 0.2, at.z, 150, 4.0, 0.3, 4.0, 0.1);
		level.playSound(null, at.x, at.y, at.z, SoundEvents.GENERIC_EXPLODE.value(), SoundSource.PLAYERS, 4.0F, 0.5F);
		return true;
	}
}
