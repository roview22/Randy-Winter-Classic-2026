package org.roview.randywinterclassic26.power;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.DeathProtection;
import net.minecraft.world.phys.Vec3;

import org.roview.randywinterclassic26.charm.Charm;
import org.roview.randywinterclassic26.item.ModItems;

/**
 * Phoenix Charm: cheats death like a Totem of Undying without being used up, then recharges.
 * The rebirth bursts into flame, setting nearby creatures alight and throwing them back.
 * Hook: LivingEntityMixin (checkTotemDeathProtection).
 */
public final class PhoenixPower {
	/** 5 minutes. */
	public static final int RECHARGE_TICKS = 20 * 60 * 5;
	public static final double BURST_RADIUS = 8.0;
	/** 6 hearts, before armor. */
	public static final float BURST_DAMAGE = 12.0F;
	private static final int BURST_FIRE_TICKS = 100;
	/** Strength and Speed after a rebirth. */
	public static final int FURY_TICKS = 20 * 8;

	private PhoenixPower() {
	}

	public static int remainingTicks(ServerPlayer player) {
		return Cooldowns.remainingTicks(player, Cooldowns.PHOENIX);
	}

	/** Called when the player would die. Returns true if the Phoenix Charm saved them. */
	public static boolean tryRebirth(ServerPlayer player, DamageSource source) {
		if (source.is(DamageTypeTags.BYPASSES_INVULNERABILITY) || !Charm.isWearing(player, ModItems.PHOENIX_CHARM) || remainingTicks(player) > 0) {
			return false;
		}
		ItemStack icon = new ItemStack(ModItems.PHOENIX_CHARM);
		player.setHealth(1.0F);
		DeathProtection.TOTEM_OF_UNDYING.applyEffects(icon, player);
		player.setHealth(player.getMaxHealth());
		// After the totem effects, which clear whatever was there.
		player.addEffect(new MobEffectInstance(MobEffects.STRENGTH, FURY_TICKS));
		player.addEffect(new MobEffectInstance(MobEffects.SPEED, FURY_TICKS));
		ServerLevel level = player.level();
		level.broadcastEntityEvent(player, (byte) 35);
		Cooldowns.start(player, ModItems.PHOENIX_CHARM, Cooldowns.PHOENIX, RECHARGE_TICKS);

		// Rise from the flames.
		level.sendParticles(ParticleTypes.FLAME, player.getX(), player.getY() + 1.0, player.getZ(), 120, 0.6, 1.0, 0.6, 0.25);
		level.sendParticles(ParticleTypes.LAVA, player.getX(), player.getY() + 1.0, player.getZ(), 20, 0.8, 0.8, 0.8, 0.0);
		level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.BLAZE_SHOOT, SoundSource.PLAYERS, 1.5F, 0.6F);
		for (LivingEntity target : level.getEntitiesOfClass(LivingEntity.class, player.getBoundingBox().inflate(BURST_RADIUS),
				target -> target != player && target.isAlive() && !target.isSpectator() && !(target instanceof ArmorStand)
						&& !ViltrumitePower.spared(player, target))) {
			// Your own pets are spared.
			if (target instanceof OwnableEntity pet && pet.getOwner() == player) {
				continue;
			}
			ViltrumitePower.legendary(() -> target.hurtServer(level, player.damageSources().playerAttack(player), BURST_DAMAGE));
			target.igniteForTicks(BURST_FIRE_TICKS);
			Vec3 away = target.position().subtract(player.position()).multiply(1, 0, 1).normalize();
			target.push(away.x * 1.2, 0.45, away.z * 1.2);
			// Players move client-side; make sure the push reaches them.
			target.syncVelocity = true;
		}
		return true;
	}
}
