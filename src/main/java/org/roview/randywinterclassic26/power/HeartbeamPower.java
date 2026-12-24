package org.roview.randywinterclassic26.power;

import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.WeakHashMap;

import net.fabricmc.fabric.api.gamerule.v1.GameRuleBuilder;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.protocol.game.ClientboundSetEntityMotionPacket;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.Container;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.Display;
import net.minecraft.world.entity.Interaction;
import net.minecraft.world.entity.Marker;
import net.minecraft.world.entity.boss.enderdragon.EnderDragonPart;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.gamerules.GameRule;
import net.minecraft.world.level.gamerules.GameRuleCategory;

import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.PlayerLookup;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.ExperienceOrb;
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
 * One Shot (item id heartbeam_charm, its old name): press the beam key to charge, then fire a red beam from the chest
 * along your view. It kills what it touches and carves a 3x3 tunnel; only unbreakable blocks stop it. Damage goes
 * through the normal death checks, so Phoenix and a held Totem of Undying still save. The wearer is slowed while it
 * runs. Clients draw the beam themselves from a BeamPayload (HeartbeamClient), so no per-tick particle packets.
 */
public final class HeartbeamPower {
	public static final int CHARGE_TICKS = 20;
	public static final int FIRE_TICKS = 10;
	public static final double RANGE = 64.0;
	/** How close to the beam's centre line an entity has to be. */
	public static final double RADIUS = 1.0;
	/** The tunnel reaches this many blocks out from the beam's centre block: 1 is 3x3. */
	private static final int TUNNEL = 1;
	/** With griefing off the beam passes through this many solid blocks (a thin wall) and stops at the next. */
	public static final int PIERCED_BLOCKS = 2;
	/** Enough to kill anything. */
	public static final float DAMAGE = 1_000_000.0F;
	/** A Viltrumite survives one shot, barely: 70 of their 100 hearts. */
	public static final float VILTRUMITE_DAMAGE = 140.0F;
	/** How hard firing shoves the shooter back, in blocks per tick. */
	public static final double RECOIL = 1.1;
	public static final int COOLDOWN_TICKS = 60 * 20;
	public static final ResourceKey<DamageType> DAMAGE_TYPE = ResourceKey.create(Registries.DAMAGE_TYPE, RandyWinterClassic26.id("one_shot"));
	public static final GameRule<Boolean> GRIEFING = GameRuleBuilder.forBoolean(true)
			.category(GameRuleCategory.PLAYER)
			.buildAndRegister(RandyWinterClassic26.id("one_shot_griefing"));
	private static final AttributeModifier SLOW = new AttributeModifier(RandyWinterClassic26.id("heartbeam_slow"), -0.6,
			AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL);

	/** A beam in progress. Each entity is struck once per shot, so whatever saves it isn't immediately overrun. */
	private static final class Shot {
		int ticks;
		final Set<UUID> struck = new HashSet<>();
	}

	/** The running beam per player; absent when idle. */
	private static final Map<ServerPlayer, Shot> ACTIVE = new WeakHashMap<>();

	private HeartbeamPower() {
	}

	public static void init() {
		PayloadTypeRegistry.serverboundPlay().register(FireBeamPayload.TYPE, FireBeamPayload.CODEC);
		PayloadTypeRegistry.clientboundPlay().register(BeamPayload.TYPE, BeamPayload.CODEC);
		ServerPlayNetworking.registerGlobalReceiver(FireBeamPayload.TYPE, (payload, context) -> fire(context.player()));
		ServerTickEvents.END_SERVER_TICK.register(server -> {
			for (ServerPlayer player : server.getPlayerList().getPlayers()) {
				Shot shot = ACTIVE.get(player);
				if (shot != null) {
					tick(player, shot);
				}
			}
		});
	}

	/** Where the beam leaves the body: the middle of the chest, a little in front. Same math on client and server. */
	public static Vec3 origin(Player player, float partialTicks) {
		Vec3 look = player.getViewVector(partialTicks);
		return player.getPosition(partialTicks).add(0, player.getBbHeight() * 0.62, 0).add(look.scale(0.45));
	}

	/** Whether this player's beam destroys things. */
	public static boolean destroys(ServerPlayer player) {
		return player.level().getGameRules().get(GRIEFING) && player.mayBuild();
	}

	/**
	 * Beam end: RANGE blocks along the view, or the first block that stops it. A destroying beam is only stopped by
	 * unbreakable blocks; otherwise it stops at the first solid block past the {@link #PIERCED_BLOCKS} it goes through.
	 */
	public static Vec3 end(Player player, Vec3 origin, float partialTicks, boolean destroys) {
		Vec3 target = origin.add(player.getViewVector(partialTicks).scale(RANGE));
		int[] passed = {0};
		return BlockGetter.traverseBlocks(origin, target, player, (context, pos) -> {
			BlockState state = context.level().getBlockState(pos);
			VoxelShape shape = state.getCollisionShape(context.level(), pos, CollisionContext.of(context));
			BlockHitResult hit = shape.clip(origin, target, pos);
			if (hit == null) {
				return null;
			}
			boolean stops = destroys ? state.getDestroySpeed(context.level(), pos) < 0 : ++passed[0] > PIERCED_BLOCKS;
			return stops ? hit.getLocation() : null;
		}, context -> target);
	}

	/** Start the beam if the player can fire it now. Returns whether it started. */
	public static boolean fire(ServerPlayer player) {
		if (!Charm.isWearing(player, ModItems.HEARTBEAM_CHARM) || ACTIVE.containsKey(player) || player.isSpectator()
				|| Cooldowns.remainingTicks(player, Cooldowns.HEARTBEAM) > 0) {
			return false;
		}
		ACTIVE.put(player, new Shot());
		Cooldowns.start(player, ModItems.HEARTBEAM_CHARM, Cooldowns.HEARTBEAM, COOLDOWN_TICKS);
		AttributeInstance speed = player.getAttribute(Attributes.MOVEMENT_SPEED);
		if (speed != null) {
			speed.addOrUpdateTransientModifier(SLOW);
		}
		BeamPayload payload = new BeamPayload(player.getId(), destroys(player));
		ServerPlayNetworking.send(player, payload);
		for (ServerPlayer watcher : PlayerLookup.tracking(player)) {
			if (watcher != player) {
				ServerPlayNetworking.send(watcher, payload);
			}
		}
		player.level().playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.BEACON_ACTIVATE, SoundSource.PLAYERS, 1.5F, 1.6F);
		return true;
	}

	private static void tick(ServerPlayer player, Shot shot) {
		ServerLevel level = player.level();
		int ticks = shot.ticks++;
		boolean done = ticks >= CHARGE_TICKS + FIRE_TICKS || !player.isAlive() || !Charm.isWearing(player, ModItems.HEARTBEAM_CHARM);
		if (done) {
			stop(player);
			return;
		}
		if (ticks == CHARGE_TICKS) {
			level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.WARDEN_SONIC_BOOM, SoundSource.PLAYERS, 1.2F, 1.5F);
		}
		if (ticks < CHARGE_TICKS) {
			// A whine that climbs as the shot gathers.
			if (ticks % 4 == 0) {
				float along = ticks / (float) CHARGE_TICKS;
				level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.RESPAWN_ANCHOR_CHARGE, SoundSource.PLAYERS, 0.8F + along, 0.8F + along * 1.2F);
			}
			return;
		}
		if (ticks == CHARGE_TICKS) {
			recoil(player);
		}

		boolean destroys = destroys(player);
		Vec3 from = origin(player, 1.0F);
		Vec3 to = end(player, from, 1.0F, destroys);
		if (destroys) {
			carve(level, player, from, to);
		}
		Vec3 direction = to.subtract(from).normalize();
		AABB sweep = new AABB(from, to).inflate(RADIUS);
		for (Entity entity : level.getEntities(player, sweep, e -> e.isAlive() && !e.isSpectator())) {
			AABB box = entity.getBoundingBox().inflate(RADIUS);
			if (!box.contains(from) && box.clip(from, to).isEmpty()) {
				continue;
			}
			if (entity instanceof LivingEntity living && !(entity instanceof ArmorStand)) {
				if (shot.struck.add(living.getUUID())) {
					strike(level, player, living, direction);
				}
			} else if (destroys && isMatter(player, entity) && level.mayInteract(player, entity.blockPosition())) {
				// Storage minecarts and chest boats are erased with their contents, like storage blocks.
				if (entity instanceof Container container) {
					container.clearContent();
				}
				entity.discard();
			}
		}
	}

	/** Throws the shooter back from their own shot. Players move client-side, so the push has to be sent. */
	private static void recoil(ServerPlayer player) {
		Vec3 look = player.getViewVector(1.0F);
		// A little hop, and no more than that from aiming at the ground: it isn't a way to fly.
		double up = Math.clamp(0.25 - look.y * 0.5, -0.4, 0.6);
		player.stopRiding();
		player.setDeltaMovement(-look.x * RECOIL, up, -look.z * RECOIL);
		player.connection.send(new ClientboundSetEntityMotionPacket(player));
		player.resetFallDistance();
	}

	private static void strike(ServerLevel level, ServerPlayer player, LivingEntity living, Vec3 direction) {
		float damage = living instanceof Player target && ViltrumiteFlight.isMighty(target) ? VILTRUMITE_DAMAGE : DAMAGE;
		DamageSource source = level.damageSources().source(DAMAGE_TYPE, player);
		living.damageCooldownTime = 0;
		if (ViltrumitePower.legendary(() -> living.hurtServer(level, source, damage))) {
			living.push(direction.x * 0.6, 0.1 + direction.y * 0.3, direction.z * 0.6);
			// Players move client-side; make sure the push reaches them.
			living.syncVelocity = true;
		}
	}

	/** Non-living things the beam erases. Map markers aren't matter. */
	private static boolean isMatter(ServerPlayer player, Entity entity) {
		return !(entity instanceof Marker || entity instanceof Display || entity instanceof Interaction
				|| entity instanceof EnderDragonPart || entity == player.getRootVehicle()
				// Dropped items and experience are spared, or a victim's gear and levels would be gone with them.
				|| entity instanceof ItemEntity || entity instanceof ExperienceOrb);
	}

	/** Erases every breakable block and fluid around the beam's line. Blocks drop what they would (containers spill). */
	private static void carve(ServerLevel level, ServerPlayer player, Vec3 from, Vec3 to) {
		Vec3 delta = to.subtract(from);
		Direction.Axis along = Direction.getApproximateNearest(delta).getAxis();
		Set<BlockPos> tunnel = new LinkedHashSet<>();
		int steps = (int) Math.ceil(delta.length() * 2);
		for (int i = 0; i <= steps; i++) {
			BlockPos centre = BlockPos.containing(from.add(delta.scale((double) i / steps)));
			for (int a = -TUNNEL; a <= TUNNEL; a++) {
				for (int b = -TUNNEL; b <= TUNNEL; b++) {
					tunnel.add(switch (along) {
						case X -> centre.offset(0, a, b);
						case Y -> centre.offset(a, 0, b);
						case Z -> centre.offset(a, b, 0);
					});
				}
			}
		}
		for (BlockPos pos : tunnel) {
			BlockState state = level.getBlockState(pos);
			if (!state.isAir() && state.getDestroySpeed(level, pos) >= 0 && level.mayInteract(player, pos)) {
				ViltrumiteFlight.breakDropping(level, player, pos.immutable(), state, Blocks.AIR.defaultBlockState());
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
