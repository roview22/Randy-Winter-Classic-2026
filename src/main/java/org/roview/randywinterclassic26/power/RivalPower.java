package org.roview.randywinterclassic26.power;

import net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;

import com.mojang.serialization.Codec;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentSyncPredicate;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.Holder;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.phys.Vec3;

import org.roview.randywinterclassic26.RandyWinterClassic26;
import org.roview.randywinterclassic26.charm.Charm;
import org.roview.randywinterclassic26.item.ModItems;
import org.roview.randywinterclassic26.network.RivalPayload;

/**
 * The Rival, the speedster charm. Running (gears, walls, water) is client movement (RivalMovement); this class has
 * what the server decides: healing, the lightning trail, Flashtime and phasing.
 * Hooks: LivingEntityMixin (running on fluids), ServerLevelMixin and ClientLevelMixin (Flashtime),
 * PlayerPhaseMixin and EntityMixin (phasing).
 */
public final class RivalPower {
	/** Healing: one health point (half a heart) every this many ticks. */
	public static final int HEAL_INTERVAL = 10;

	public static final double FLASHTIME_RADIUS = 24.0;
	public static final int FLASHTIME_TICKS = 20 * 6;
	public static final int FLASHTIME_COOLDOWN = 20 * 30;
	/** A slowed mob or projectile only gets one tick in this many. */
	public static final int SLOW_FACTOR = 10;
	/** How much of their speed, attack speed and jump a slowed player loses. */
	private static final double PLAYER_SLOW = -0.85;
	private static final List<Holder<Attribute>> SLOWED_ATTRIBUTES =
			List.of(Attributes.MOVEMENT_SPEED, Attributes.ATTACK_SPEED, Attributes.JUMP_STRENGTH, Attributes.GRAVITY);

	/** Longest phase, and how many ticks of rest give one tick back. */
	public static final int PHASE_TICKS = 20 * 3;
	public static final int PHASE_REFILL_INTERVAL = 3;

	/** Game time Flashtime ends, while one is running. */
	public static final AttachmentType<Long> FLASHTIME_END = AttachmentRegistry.create(RandyWinterClassic26.id("flashtime_end"), builder -> builder
			.syncWith(ByteBufCodecs.VAR_LONG, AttachmentSyncPredicate.all()));
	public static final AttachmentType<Boolean> PHASING = AttachmentRegistry.create(RandyWinterClassic26.id("phasing"), builder -> builder
			.syncWith(ByteBufCodecs.BOOL, AttachmentSyncPredicate.all()));
	/** Phase time used up, in ticks (0 is full). */
	public static final AttachmentType<Integer> PHASE_USED = AttachmentRegistry.create(RandyWinterClassic26.id("phase_used"), builder -> builder
			.persistent(Codec.INT)
			.copyOnDeath()
			.syncWith(ByteBufCodecs.VAR_INT, AttachmentSyncPredicate.targetOnly()));

	private static final Map<ServerPlayer, Vec3> LAST_POS = new WeakHashMap<>();
	/** Where each phasing player was last outside every block. */
	private static final Map<ServerPlayer, Vec3> LAST_CLEAR = new WeakHashMap<>();

	private RivalPower() {
	}

	public static boolean wears(Player player) {
		return Charm.isWearing(player, ModItems.RIVAL_CHARM);
	}

	/** Runs on both client and server: water and lava are solid under a sprinting speedster. */
	public static boolean canRunOn(Player player, FluidState fluid) {
		return player.isSprinting() && !player.isSpectator() && wears(player)
				&& (fluid.is(FluidTags.WATER) || fluid.is(FluidTags.LAVA));
	}

	public static boolean isPhasing(Player player) {
		return player.getAttachedOrElse(PHASING, false);
	}

	public static boolean inFlashtime(Player player) {
		// It ends early if the speedster dies or takes the charm off.
		return player.getAttachedOrElse(FLASHTIME_END, 0L) > player.level().getGameTime() && wears(player) && player.isAlive();
	}

	/** Whether another player's Flashtime is slowing this. Same answer on client and server. */
	public static boolean isSlowed(Entity entity) {
		if (entity.level().players().isEmpty() || (entity instanceof Player player && (wears(player) || player.isCreative() || player.isSpectator()))) {
			return false;
		}
		// Carrying a player would freeze them in place, so leave mounts alone.
		if (entity.hasExactlyOnePlayerPassenger()) {
			return false;
		}
		for (Player speedster : entity.level().players()) {
			if (speedster != entity && inFlashtime(speedster) && speedster.distanceToSqr(entity) <= FLASHTIME_RADIUS * FLASHTIME_RADIUS) {
				return true;
			}
		}
		return false;
	}

	/** For the level tick mixins: true if this entity should skip this tick. */
	public static boolean skipTick(Entity entity) {
		if (entity instanceof Player || !isSlowed(entity) || entity.level().getGameTime() % SLOW_FACTOR == 0) {
			return false;
		}
		entity.setOldPosAndRot();
		// Keep hit immunity running at full speed, or the speedster's quick blows would bounce off.
		if (entity instanceof LivingEntity living && living.damageCooldownTime > 0) {
			living.damageCooldownTime--;
		}
		return true;
	}

	public static void init() {
		PayloadTypeRegistry.serverboundPlay().register(RivalPayload.TYPE, RivalPayload.CODEC);
		ServerPlayNetworking.registerGlobalReceiver(RivalPayload.TYPE, (payload, context) -> {
			switch (payload.action()) {
				case RivalPayload.FLASHTIME -> flashtime(context.player());
				case RivalPayload.PHASE_ON -> startPhasing(context.player());
				case RivalPayload.PHASE_OFF -> stopPhasing(context.player());
				default -> {
				}
			}
		});
		ServerTickEvents.END_SERVER_TICK.register(server -> server.getPlayerList().getPlayers().forEach(RivalPower::tick));
		// Phasing isn't saved: leaving from inside a wall would log you back in stuck in it.
		ServerPlayerEvents.LEAVE.register(RivalPower::stopPhasing);
		ServerLifecycleEvents.SERVER_STOPPING.register(server -> server.getPlayerList().getPlayers().forEach(RivalPower::stopPhasing));
	}

	public static boolean flashtime(ServerPlayer player) {
		if (!wears(player) || !player.isAlive() || player.isSpectator() || Cooldowns.remainingTicks(player, Cooldowns.FLASHTIME) > 0) {
			return false;
		}
		player.setAttached(FLASHTIME_END, player.level().getGameTime() + FLASHTIME_TICKS);
		Cooldowns.start(player, ModItems.RIVAL_CHARM, Cooldowns.FLASHTIME, FLASHTIME_COOLDOWN);
		player.level().playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.BEACON_DEACTIVATE, SoundSource.PLAYERS, 2.0F, 0.5F);
		return true;
	}

	public static boolean startPhasing(ServerPlayer player) {
		if (!wears(player) || !player.isAlive() || player.isSpectator() || player.isPassenger() || isPhasing(player)
				|| player.getAttachedOrElse(PHASE_USED, 0) >= PHASE_TICKS) {
			return false;
		}
		LAST_CLEAR.put(player, player.position());
		player.setAttached(PHASING, true);
		player.level().playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.BEE_LOOP_AGGRESSIVE, SoundSource.PLAYERS, 1.0F, 2.0F);
		return true;
	}

	/** Stop vibrating. Ending inside a wall puts the player back where they were last clear of it. */
	public static void stopPhasing(ServerPlayer player) {
		if (!isPhasing(player)) {
			return;
		}
		player.setAttached(PHASING, false);
		player.noPhysics = player.isSpectator();
		Vec3 clear = LAST_CLEAR.remove(player);
		if (clear != null && !player.level().noCollision(player)) {
			player.teleportTo(clear.x, clear.y, clear.z);
		}
	}

	private static void tick(ServerPlayer player) {
		slow(player, player.isAlive() && isSlowed(player));
		Vec3 pos = player.position();
		Vec3 last = LAST_POS.put(player, pos);
		int used = player.getAttachedOrElse(PHASE_USED, 0);
		if (isPhasing(player)) {
			if (!wears(player) || !player.isAlive() || used >= PHASE_TICKS) {
				stopPhasing(player);
			} else {
				player.setAttached(PHASE_USED, used + 1);
				if (player.level().noCollision(player)) {
					LAST_CLEAR.put(player, pos);
				}
			}
		} else if (used > 0 && player.tickCount % PHASE_REFILL_INTERVAL == 0) {
			player.setAttached(PHASE_USED, used - 1);
		}
		if (!wears(player) || !player.isAlive() || player.isSpectator()) {
			return;
		}

		if (player.tickCount % HEAL_INTERVAL == 0 && player.getHealth() < player.getMaxHealth()) {
			player.heal(1.0F);
		}
		// Running this fast would empty the hunger bar in seconds.
		player.getFoodData().setFoodLevel(20);
		if (last != null && player.isSprinting() && pos.distanceToSqr(last) > 0.35 * 0.35 && pos.distanceToSqr(last) < 100) {
			trail(player.level(), last, pos);
		}
	}

	private static void trail(ServerLevel level, Vec3 from, Vec3 to) {
		int points = (int) Math.ceil(from.distanceTo(to) * 2);
		for (int i = 0; i < points; i++) {
			Vec3 at = from.lerp(to, (double) i / points).add(0, 0.9, 0);
			level.sendParticles(new DustParticleOptions(i % 2 == 0 ? 0xFF7A14 : 0xB0200E, 1.1F), at.x, at.y, at.z, 2, 0.1, 0.45, 0.1, 0.0);
		}
		level.sendParticles(ParticleTypes.ELECTRIC_SPARK, to.x, to.y + 0.9, to.z, 6, 0.3, 0.5, 0.3, 0.1);
	}

	private static void slow(ServerPlayer player, boolean slowed) {
		for (Holder<Attribute> attribute : SLOWED_ATTRIBUTES) {
			AttributeInstance instance = player.getAttribute(attribute);
			if (instance == null) {
				continue;
			}
			if (slowed) {
				instance.addOrUpdateTransientModifier(new AttributeModifier(RandyWinterClassic26.id("flashtime_slow"), PLAYER_SLOW,
						AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
			} else {
				instance.removeModifier(RandyWinterClassic26.id("flashtime_slow"));
			}
		}
	}
}
