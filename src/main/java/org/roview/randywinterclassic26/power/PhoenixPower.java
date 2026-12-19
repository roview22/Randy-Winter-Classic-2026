package org.roview.randywinterclassic26.power;

import com.mojang.serialization.Codec;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.DeathProtection;
import net.minecraft.world.phys.Vec3;

import org.roview.randywinterclassic26.RandyWinterClassic26;
import org.roview.randywinterclassic26.emblem.Emblem;
import org.roview.randywinterclassic26.item.ModItems;

/**
 * Phoenix Totem: cheats death like a Totem of Undying without being used up, then recharges.
 * The rebirth bursts into flame, setting nearby creatures alight and throwing them back.
 * Hook: LivingEntityMixin (checkTotemDeathProtection).
 */
public final class PhoenixPower {
	/** 10 minutes. */
	public static final int RECHARGE_TICKS = 20 * 60 * 10;
	private static final double BURST_RADIUS = 5.0;
	private static final int BURST_FIRE_TICKS = 100;

	/** Game time when the Phoenix Totem is ready again. Saved, so relogging or dying doesn't reset it. */
	private static final AttachmentType<Long> READY_AT = AttachmentRegistry.create(RandyWinterClassic26.id("phoenix_ready_at"), builder -> builder
			.persistent(Codec.LONG)
			.copyOnDeath());

	private PhoenixPower() {
	}

	public static void init() {
		// Keep the cooldown overlay on the totem's icon in step with the saved timer (it is lost on relog otherwise).
		ServerTickEvents.END_SERVER_TICK.register(server -> {
			for (ServerPlayer player : server.getPlayerList().getPlayers()) {
				int remaining = remainingTicks(player);
				ItemStack icon = new ItemStack(ModItems.PHOENIX_TOTEM);
				if (remaining > 0 && Emblem.isWearing(player, ModItems.PHOENIX_TOTEM) && !player.getCooldowns().isOnCooldown(icon)) {
					player.getCooldowns().addCooldown(icon, remaining);
				}
			}
		});
	}

	public static int remainingTicks(ServerPlayer player) {
		long readyAt = player.getAttachedOrElse(READY_AT, 0L);
		return (int) Math.max(0L, readyAt - player.level().getGameTime());
	}

	/** Called when the player would die. Returns true if the Phoenix Totem saved them. */
	public static boolean tryRebirth(ServerPlayer player, DamageSource source) {
		if (source.is(DamageTypeTags.BYPASSES_INVULNERABILITY) || !Emblem.isWearing(player, ModItems.PHOENIX_TOTEM) || remainingTicks(player) > 0) {
			return false;
		}
		ItemStack icon = new ItemStack(ModItems.PHOENIX_TOTEM);
		player.setHealth(1.0F);
		DeathProtection.TOTEM_OF_UNDYING.applyEffects(icon, player);
		ServerLevel level = player.level();
		level.broadcastEntityEvent(player, (byte) 35);
		player.setAttached(READY_AT, level.getGameTime() + RECHARGE_TICKS);
		player.getCooldowns().addCooldown(icon, RECHARGE_TICKS);

		// Rise from the flames.
		level.sendParticles(ParticleTypes.FLAME, player.getX(), player.getY() + 1.0, player.getZ(), 120, 0.6, 1.0, 0.6, 0.25);
		level.sendParticles(ParticleTypes.LAVA, player.getX(), player.getY() + 1.0, player.getZ(), 20, 0.8, 0.8, 0.8, 0.0);
		level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.BLAZE_SHOOT, SoundSource.PLAYERS, 1.5F, 0.6F);
		for (LivingEntity target : level.getEntitiesOfClass(LivingEntity.class, player.getBoundingBox().inflate(BURST_RADIUS),
				target -> target != player && target.isAlive() && !target.isSpectator())) {
			target.igniteForTicks(BURST_FIRE_TICKS);
			Vec3 away = target.position().subtract(player.position()).multiply(1, 0, 1).normalize();
			target.push(away.x * 1.2, 0.45, away.z * 1.2);
			// Players move client-side; make sure the push reaches them.
			target.syncVelocity = true;
		}
		return true;
	}
}
