package org.roview.randywinterclassic26.power;

import java.util.Map;
import java.util.WeakHashMap;

import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.PlayerLookup;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

import org.roview.randywinterclassic26.RandyWinterClassic26;
import org.roview.randywinterclassic26.charm.Charm;
import org.roview.randywinterclassic26.item.ModItems;
import org.roview.randywinterclassic26.network.BeamPayload;
import org.roview.randywinterclassic26.network.FireBeamPayload;

/**
 * Heartbeam Charm: press the beam key to charge, then fire a red beam from the chest along your view. Everything
 * in its path (through a thin wall) takes damage and is pushed away. The wearer is slowed while it runs.
 * Clients draw the beam themselves from a BeamPayload (HeartbeamClient), so no per-tick particle packets.
 */
public final class HeartbeamPower {
	public static final int CHARGE_TICKS = 10;
	public static final int FIRE_TICKS = 40;
	public static final double RANGE = 64.0;
	/** Beam thickness used for hitting entities. */
	public static final double RADIUS = 0.45;
	private static final int PULSE_INTERVAL = 5;
	/** The beam passes through this many solid blocks (a thin wall) and stops at the next. */
	public static final int PIERCED_BLOCKS = 2;
	/** Each of the 8 pulses: normal damage, plus some that ignores armor. 56 (28 hearts) in all. */
	public static final float PULSE_DAMAGE = 5.0F;
	public static final float PULSE_PIERCING_DAMAGE = 2.0F;
	public static final int COOLDOWN_TICKS = 15 * 20;
	private static final AttributeModifier SLOW = new AttributeModifier(RandyWinterClassic26.id("heartbeam_slow"), -0.6,
			AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL);

	/** Ticks since the beam started, per player; absent when idle. */
	private static final Map<ServerPlayer, Integer> ACTIVE = new WeakHashMap<>();

	private HeartbeamPower() {
	}

	public static void init() {
		PayloadTypeRegistry.serverboundPlay().register(FireBeamPayload.TYPE, FireBeamPayload.CODEC);
		PayloadTypeRegistry.clientboundPlay().register(BeamPayload.TYPE, BeamPayload.CODEC);
		ServerPlayNetworking.registerGlobalReceiver(FireBeamPayload.TYPE, (payload, context) -> fire(context.player()));
		ServerTickEvents.END_SERVER_TICK.register(server -> {
			for (ServerPlayer player : server.getPlayerList().getPlayers()) {
				Integer ticks = ACTIVE.get(player);
				if (ticks != null) {
					tick(player, ticks);
				}
			}
		});
	}

	/** Where the beam leaves the body: the middle of the chest, a little in front. Same math on client and server. */
	public static Vec3 origin(Player player, float partialTicks) {
		Vec3 look = player.getViewVector(partialTicks);
		return player.getPosition(partialTicks).add(0, player.getBbHeight() * 0.62, 0).add(look.scale(0.45));
	}

	/** Beam end: RANGE blocks along the view, or the first solid block past the {@link #PIERCED_BLOCKS} it goes through. */
	public static Vec3 end(Player player, Vec3 origin, float partialTicks) {
		Vec3 target = origin.add(player.getViewVector(partialTicks).scale(RANGE));
		int[] passed = {0};
		return BlockGetter.traverseBlocks(origin, target, player, (context, pos) -> {
			VoxelShape shape = context.level().getBlockState(pos).getCollisionShape(context.level(), pos, CollisionContext.of(context));
			BlockHitResult hit = shape.clip(origin, target, pos);
			return hit != null && ++passed[0] > PIERCED_BLOCKS ? hit.getLocation() : null;
		}, context -> target);
	}

	/** Start the beam if the player can fire it now. Returns whether it started. */
	public static boolean fire(ServerPlayer player) {
		if (!Charm.isWearing(player, ModItems.HEARTBEAM_CHARM) || ACTIVE.containsKey(player) || player.isSpectator()
				|| Cooldowns.remainingTicks(player, Cooldowns.HEARTBEAM) > 0) {
			return false;
		}
		ACTIVE.put(player, 0);
		Cooldowns.start(player, ModItems.HEARTBEAM_CHARM, Cooldowns.HEARTBEAM, COOLDOWN_TICKS);
		AttributeInstance speed = player.getAttribute(Attributes.MOVEMENT_SPEED);
		if (speed != null) {
			speed.addOrUpdateTransientModifier(SLOW);
		}
		BeamPayload payload = new BeamPayload(player.getId());
		ServerPlayNetworking.send(player, payload);
		for (ServerPlayer watcher : PlayerLookup.tracking(player)) {
			if (watcher != player) {
				ServerPlayNetworking.send(watcher, payload);
			}
		}
		player.level().playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.BEACON_ACTIVATE, SoundSource.PLAYERS, 1.5F, 1.6F);
		return true;
	}

	private static void tick(ServerPlayer player, int ticks) {
		ServerLevel level = player.level();
		boolean done = ticks >= CHARGE_TICKS + FIRE_TICKS || !player.isAlive() || !Charm.isWearing(player, ModItems.HEARTBEAM_CHARM);
		if (done) {
			stop(player);
			return;
		}
		ACTIVE.put(player, ticks + 1);
		if (ticks == CHARGE_TICKS) {
			level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.WARDEN_SONIC_BOOM, SoundSource.PLAYERS, 1.2F, 1.5F);
		}
		if (ticks < CHARGE_TICKS || (ticks - CHARGE_TICKS) % PULSE_INTERVAL != 0) {
			return;
		}

		Vec3 from = origin(player, 1.0F);
		Vec3 to = end(player, from, 1.0F);
		Vec3 direction = to.subtract(from).normalize();
		AABB sweep = new AABB(from, to).inflate(RADIUS);
		for (Entity entity : level.getEntities(player, sweep, e -> e instanceof LivingEntity && e.isAlive() && !e.isSpectator())) {
			if (entity.getBoundingBox().inflate(RADIUS).clip(from, to).isEmpty()) {
				continue;
			}
			LivingEntity living = (LivingEntity) entity;
			// Every pulse lands: without this, vanilla's damage cooldown swallows every other one.
			living.damageCooldownTime = 0;
			boolean hit = ViltrumitePower.legendary(() -> living.hurtServer(level, player.damageSources().playerAttack(player), PULSE_DAMAGE));
			living.damageCooldownTime = 0;
			hit |= ViltrumitePower.legendary(() -> living.hurtServer(level, player.damageSources().indirectMagic(player, player), PULSE_PIERCING_DAMAGE));
			if (hit) {
				entity.push(direction.x * 0.6, 0.1 + direction.y * 0.3, direction.z * 0.6);
				// Players move client-side; make sure the push reaches them.
				entity.syncVelocity = true;
			}
		}
	}

	private static void stop(ServerPlayer player) {
		ACTIVE.remove(player);
		AttributeInstance speed = player.getAttribute(Attributes.MOVEMENT_SPEED);
		if (speed != null) {
			speed.removeModifier(SLOW.id());
		}
		player.level().playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.BEACON_DEACTIVATE, SoundSource.PLAYERS, 1.0F, 1.6F);
	}
}
