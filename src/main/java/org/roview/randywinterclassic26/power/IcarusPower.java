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
 * Icarus' Charm: creative-style flight for survival players, for as long as they like. Above {@link #CEILING}, just
 * over the clouds, the wings fail and the wearer falls. ViltrumitePower takes flight away from anyone not allowed it,
 * so it asks {@link #canFly}. Hooks: PlayerFallMixin (falls still hurt), DoubleJumpPower (no saving jump).
 */
public final class IcarusPower {
	/** The highest the wings can go. Overworld clouds start at 192.33 and are 4 blocks thick. */
	public static final int CEILING = 200;
	/** How long failed wings need on the ground before they fly again. */
	public static final int MEND_TICKS = 20 * 30;
	/** How far below {@link #CEILING} the height warning starts. */
	private static final int HEIGHT_WARNING = 16;

	public static final int WHOLE = 0;
	/** Failed, and the wearer hasn't landed yet. */
	public static final int FALLING = 1;
	/** Landed; no flight until the wings have mended. */
	public static final int MENDING = 2;

	/** Ticks of mending left. Saved, so relogging or dying doesn't skip it. */
	public static final AttachmentType<Integer> MEND = AttachmentRegistry.create(RandyWinterClassic26.id("icarus_mend"), builder -> builder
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

	public static int mendTicks(Player player) {
		return player.getAttachedOrElse(MEND, 0);
	}

	public static int state(Player player) {
		return player.getAttachedOrElse(STATE, WHOLE);
	}

	public static boolean canFly(Player player) {
		return Charm.isWearing(player, ModItems.ICARUS_CHARM) && state(player) == WHOLE;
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
			player.setAttached(MEND, MEND_TICKS);
		} else if (state == MENDING && grounded && !player.getAbilities().flying) {
			int left = mendTicks(player) - 1;
			player.setAttached(MEND, Math.max(left, 0));
			if (left <= 0) {
				player.setAttached(STATE, WHOLE);
			}
		} else if (player.getAbilities().flying && canFly(player) && !ViltrumiteFlight.isViltrumite(player)) {
			// A Viltrumite's own flight has no ceiling, whatever else they wear.
			fly(player);
		}
	}

	private static void fly(ServerPlayer player) {
		if (player.getY() > CEILING) {
			fail(player);
		} else if (player.getY() > CEILING - HEIGHT_WARNING && player.tickCount % 10 == 0) {
			player.sendOverlayMessage(Component.translatable("gui.randywinterclassic26.icarus_high"));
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
