package org.roview.randywinterclassic26.power;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.gamerule.v1.GameRuleBuilder;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.protocol.game.ClientboundBlockUpdatePacket;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Explosion;
import net.minecraft.world.level.ExplosionDamageCalculator;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.gamerules.GameRule;
import net.minecraft.world.level.gamerules.GameRuleCategory;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import org.roview.randywinterclassic26.RandyWinterClassic26;
import org.roview.randywinterclassic26.network.ImpactPayload;
import org.roview.randywinterclassic26.network.SmashBlocksPayload;

/**
 * Server side of Viltrumite flight: validates client smash/impact reports, breaks blocks,
 * makes impact shockwaves, rams entities in the flight path and plays the sonic boom.
 */
public final class ViltrumiteCombat {
	/** /gamerule randywinterclassic26:viltrumite_griefing false  -> no terrain damage from flying or impacts. */
	public static final GameRule<Boolean> GRIEFING = GameRuleBuilder.forBoolean(true)
			.category(GameRuleCategory.PLAYER)
			.buildAndRegister(RandyWinterClassic26.id("viltrumite_griefing"));

	private static final double SMASH_REACH = 7.0;
	private static final int IMPACT_COOLDOWN = 10;
	private static final int RAM_COOLDOWN = 10;

	private static final Map<UUID, FlightState> STATES = new HashMap<>();

	private ViltrumiteCombat() {
	}

	private static final class FlightState {
		Vec3 lastPos;
		double speed;
		/** Highest observed speed over the last few ticks; tolerates uneven packet timing. */
		double recentPeak;
		int peakAge;
		boolean boomArmed = true;
		int impactCooldown;
		int smashBudget;
		final Map<Integer, Integer> ramCooldowns = new HashMap<>();

		FlightState(Vec3 pos) {
			this.lastPos = pos;
		}
	}

	public static void init() {
		PayloadTypeRegistry.serverboundPlay().register(SmashBlocksPayload.TYPE, SmashBlocksPayload.CODEC);
		PayloadTypeRegistry.serverboundPlay().register(ImpactPayload.TYPE, ImpactPayload.CODEC);
		ServerPlayNetworking.registerGlobalReceiver(SmashBlocksPayload.TYPE, (payload, context) -> onSmash(context.player(), payload));
		ServerPlayNetworking.registerGlobalReceiver(ImpactPayload.TYPE, (payload, context) -> onImpact(context.player(), payload));
		ServerTickEvents.END_SERVER_TICK.register(ViltrumiteCombat::tick);
		ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> STATES.remove(handler.player.getUUID()));
	}

	private static FlightState state(ServerPlayer player) {
		return STATES.computeIfAbsent(player.getUUID(), uuid -> new FlightState(player.position()));
	}

	private static void tick(MinecraftServer server) {
		for (ServerPlayer player : server.getPlayerList().getPlayers()) {
			FlightState state = state(player);
			Vec3 pos = player.position();
			Vec3 motion = pos.subtract(state.lastPos);
			state.lastPos = pos;
			// Teleports and dimension changes are not flight.
			state.speed = motion.length() > ViltrumiteFlight.MAX_SPEED * 2 ? 0.0 : motion.length();
			if (state.speed >= state.recentPeak || ++state.peakAge > 5) {
				state.recentPeak = state.speed;
				state.peakAge = 0;
			}
			state.smashBudget = ViltrumiteFlight.MAX_SMASH_PER_TICK * 2;
			if (state.impactCooldown > 0) {
				state.impactCooldown--;
			}
			state.ramCooldowns.values().removeIf(ticks -> ticks <= 0);
			state.ramCooldowns.replaceAll((id, ticks) -> ticks - 1);

			if (!ViltrumiteFlight.isFlying(player)) {
				state.boomArmed = true;
				continue;
			}

			ServerLevel level = player.level();
			if (state.speed >= ViltrumiteFlight.TRAIL_SPEED) {
				Vec3 behind = pos.subtract(motion.scale(0.5)).add(0, player.getBbHeight() * 0.5, 0);
				level.sendParticles(ParticleTypes.CLOUD, behind.x, behind.y, behind.z, 3, 0.15, 0.15, 0.15, 0.01);
			}

			if (state.boomArmed && state.speed >= ViltrumiteFlight.SONIC_BOOM_SPEED) {
				state.boomArmed = false;
				level.sendParticles(ParticleTypes.SONIC_BOOM, pos.x, pos.y + 1, pos.z, 1, 0, 0, 0, 0);
				level.sendParticles(ParticleTypes.EXPLOSION, pos.x, pos.y + 1, pos.z, 2, 0.5, 0.5, 0.5, 0);
				level.playSound(null, pos.x, pos.y, pos.z, SoundEvents.WARDEN_SONIC_BOOM, SoundSource.PLAYERS, 3.0F, 1.3F);
			} else if (state.speed < ViltrumiteFlight.SONIC_BOOM_SPEED * 0.7) {
				state.boomArmed = true;
			}

			if (state.speed >= ViltrumiteFlight.RAM_MIN_SPEED) {
				ram(player, level, state, motion);
			}
		}
	}

	/** Hit everything in the swept path between last tick's and this tick's position. */
	private static void ram(ServerPlayer player, ServerLevel level, FlightState state, Vec3 motion) {
		AABB path = player.getBoundingBox().expandTowards(motion.reverse()).inflate(0.5);
		Vec3 direction = motion.normalize();
		for (Entity entity : level.getEntities(player, path, e -> e instanceof LivingEntity && e.isAlive() && !e.isSpectator())) {
			if (state.ramCooldowns.containsKey(entity.getId())) {
				continue;
			}
			state.ramCooldowns.put(entity.getId(), RAM_COOLDOWN);
			float damage = (float) (state.speed * ViltrumiteFlight.RAM_DAMAGE_PER_SPEED);
			if (entity.hurtServer(level, player.damageSources().playerAttack(player), damage)) {
				entity.push(direction.x * state.speed * 0.9, 0.35 + Math.max(0, direction.y) * state.speed * 0.5, direction.z * state.speed * 0.9);
				// Players move client-side; make sure the launch is sent to them.
				entity.syncVelocity = true;
			}
			level.playSound(null, entity.getX(), entity.getY(), entity.getZ(), SoundEvents.PLAYER_ATTACK_KNOCKBACK, SoundSource.PLAYERS, 1.5F, 0.6F);
			level.sendParticles(ParticleTypes.EXPLOSION, entity.getX(), entity.getY(0.5), entity.getZ(), 1, 0, 0, 0, 0);
		}
	}

	private static void onSmash(ServerPlayer player, SmashBlocksPayload payload) {
		if (payload.positions().isEmpty()) {
			return;
		}
		FlightState state = state(player);
		ServerLevel level = player.level();
		boolean allowed = ViltrumiteFlight.isFlying(player)
				&& Math.max(state.speed, state.recentPeak) >= ViltrumiteFlight.SMASH_MIN_SPEED * 0.6
				&& level.getGameRules().get(GRIEFING);
		Vec3 center = player.getBoundingBox().getCenter();

		for (BlockPos pos : payload.positions()) {
			BlockState blockState = level.getBlockState(pos);
			if (blockState.isAir()) {
				continue;
			}
			boolean ok = allowed
					&& state.smashBudget > 0
					&& center.distanceToSqr(Vec3.atCenterOf(pos)) <= SMASH_REACH * SMASH_REACH
					&& ViltrumiteFlight.canSmash(blockState, level, pos)
					&& level.mayInteract(player, pos);
			if (ok) {
				state.smashBudget--;
				// Pulverized: no drops, so flying through mountains doesn't flood the server with items.
				level.destroyBlock(pos, false, player);
			} else {
				// The client already removed it locally; put it back.
				player.connection.send(new ClientboundBlockUpdatePacket(pos, blockState));
			}
		}
	}

	private static void onImpact(ServerPlayer player, ImpactPayload payload) {
		FlightState state = state(player);
		if (state.impactCooldown > 0 || !ViltrumiteFlight.isViltrumite(player) || player.isSpectator()) {
			return;
		}
		// Never trust the client for more speed than we actually saw it moving.
		double speed = Math.min(payload.speed(), Math.min(Math.max(state.speed, state.recentPeak) * 1.25 + 0.2, ViltrumiteFlight.MAX_SPEED));
		if (speed < ViltrumiteFlight.IMPACT_MIN_SPEED) {
			return;
		}
		state.impactCooldown = IMPACT_COOLDOWN;

		ServerLevel level = player.level();
		float power = (float) Math.clamp((speed - 0.6) * 1.6, 1.0, 4.5);
		Level.ExplosionInteraction terrain = level.getGameRules().get(GRIEFING)
				? Level.ExplosionInteraction.BLOCK
				: Level.ExplosionInteraction.NONE;
		ExplosionDamageCalculator sparePlayer = new ExplosionDamageCalculator() {
			@Override
			public boolean shouldDamageEntity(Explosion explosion, Entity entity) {
				return entity != player && super.shouldDamageEntity(explosion, entity);
			}

			@Override
			public float getKnockbackMultiplier(Entity entity) {
				return entity == player ? 0.0F : super.getKnockbackMultiplier(entity);
			}
		};
		Vec3 pos = player.position();
		level.explode(player, null, sparePlayer, pos.x, pos.y, pos.z, power, false, terrain);
		level.sendParticles(ParticleTypes.POOF, pos.x, pos.y + 0.2, pos.z, 40, power * 0.6, 0.2, power * 0.6, 0.05);
	}
}
