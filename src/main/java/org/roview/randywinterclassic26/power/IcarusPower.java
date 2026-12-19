package org.roview.randywinterclassic26.power;

import com.mojang.serialization.Codec;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentSyncPredicate;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Abilities;
import net.minecraft.world.entity.player.Player;

import org.roview.randywinterclassic26.RandyWinterClassic26;
import org.roview.randywinterclassic26.charm.Charm;
import org.roview.randywinterclassic26.item.ModItems;

/**
 * Icarus' Charm: creative-style flight for survival players. The wings fail after {@link #FLIGHT_TICKS} in the air
 * or above the build limit, and the wearer falls. ViltrumitePower takes flight away from anyone not allowed it,
 * so it asks {@link #canFly}. Hooks: PlayerFallMixin (falls still hurt), DoubleJumpPower (no saving jump).
 */
public final class IcarusPower {
	/** Two minutes of flight on full wings. */
	public static final int FLIGHT_TICKS = 20 * 60 * 2;
	/** On the ground, one tick of flight comes back every this many ticks: four minutes from empty. */
	public static final int REFILL_INTERVAL = 2;
	/** Time left at which the wearer is warned. */
	private static final int LOW_TICKS = 20 * 20;
	/** How far below the build limit the height warning starts. */
	private static final int HEIGHT_WARNING = 24;

	public static final int WHOLE = 0;
	/** Failed, and the wearer hasn't landed yet. */
	public static final int FALLING = 1;
	/** Landed; no flight until the wings are completely refilled. */
	public static final int MENDING = 2;

	/** Flight used up, in ticks (0 is full). Saved, so relogging doesn't refill it. */
	public static final AttachmentType<Integer> USED = AttachmentRegistry.create(RandyWinterClassic26.id("icarus_used"), builder -> builder
			.persistent(Codec.INT)
			.copyOnDeath()
			.syncWith(ByteBufCodecs.VAR_INT, AttachmentSyncPredicate.targetOnly()));
	/** {@link #WHOLE}, {@link #FALLING} or {@link #MENDING}. Everyone sees it: broken wings look charred. */
	public static final AttachmentType<Integer> STATE = AttachmentRegistry.create(RandyWinterClassic26.id("icarus_state"), builder -> builder
			.persistent(Codec.INT)
			.copyOnDeath()
			.syncWith(ByteBufCodecs.VAR_INT, AttachmentSyncPredicate.all()));

	private IcarusPower() {
	}

	public static void init() {
		ServerTickEvents.END_SERVER_TICK.register(server -> server.getPlayerList().getPlayers().forEach(IcarusPower::tick));
	}

	public static int used(Player player) {
		return player.getAttachedOrElse(USED, 0);
	}

	public static int state(Player player) {
		return player.getAttachedOrElse(STATE, WHOLE);
	}

	public static boolean canFly(Player player) {
		return Charm.isWearing(player, ModItems.ICARUS_CHARM) && state(player) == WHOLE && used(player) < FLIGHT_TICKS;
	}

	/** Creative flight ignores falls; these wings only do while actually flying. */
	public static boolean fallsStillHurt(Player player) {
		return Charm.isWearing(player, ModItems.ICARUS_CHARM) && !player.isCreative() && !player.isSpectator()
				&& !player.getAbilities().flying;
	}

	private static void tick(ServerPlayer player) {
		if (player.isCreative() || player.isSpectator()) {
			return;
		}
		boolean grounded = player.onGround() || player.isInWater();
		int state = state(player);
		if (state == FALLING && (grounded || !player.isAlive())) {
			player.setAttached(STATE, MENDING);
			state = MENDING;
		}
		int used = used(player);
		if (player.getAbilities().flying && canFly(player)) {
			fly(player, used + 1);
		} else if (grounded && !player.getAbilities().flying && used > 0 && player.tickCount % REFILL_INTERVAL == 0) {
			player.setAttached(USED, used - 1);
			if (used == 1 && state == MENDING) {
				player.setAttached(STATE, WHOLE);
			}
		}
	}

	private static void fly(ServerPlayer player, int used) {
		player.setAttached(USED, used);
		int ceiling = player.level().getMaxY() + 1;
		if (used >= FLIGHT_TICKS || player.getY() > ceiling) {
			fail(player);
		} else if (player.getY() > ceiling - HEIGHT_WARNING && player.tickCount % 10 == 0) {
			player.sendOverlayMessage(Component.translatable("gui.randywinterclassic26.icarus_high"));
		} else if (used == FLIGHT_TICKS - LOW_TICKS) {
			player.sendOverlayMessage(Component.translatable("gui.randywinterclassic26.icarus_low"));
		}
	}

	private static void fail(ServerPlayer player) {
		player.setAttached(STATE, FALLING);
		Abilities abilities = player.getAbilities();
		abilities.flying = false;
		abilities.mayfly = false;
		player.onUpdateAbilities();
		player.resetFallDistance();
		ServerLevel level = player.level();
		level.sendParticles(ParticleTypes.FLAME, player.getX(), player.getY() + 1.0, player.getZ(), 40, 0.8, 0.4, 0.8, 0.05);
		level.sendParticles(ParticleTypes.LARGE_SMOKE, player.getX(), player.getY() + 1.0, player.getZ(), 30, 0.8, 0.5, 0.8, 0.02);
		level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.FIRE_EXTINGUISH, SoundSource.PLAYERS, 1.5F, 0.7F);
		player.sendOverlayMessage(Component.translatable("gui.randywinterclassic26.icarus_failed"));
	}
}
