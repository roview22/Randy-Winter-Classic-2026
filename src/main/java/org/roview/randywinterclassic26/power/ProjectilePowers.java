package org.roview.randywinterclassic26.power;

import net.fabricmc.fabric.api.gamerule.v1.GameRuleBuilder;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.entity.projectile.arrow.AbstractArrow;
import net.minecraft.world.entity.projectile.arrow.ThrownTrident;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Explosion;
import net.minecraft.world.level.ExplosionDamageCalculator;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.gamerules.GameRule;
import net.minecraft.world.level.gamerules.GameRuleCategory;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

import org.roview.randywinterclassic26.RandyWinterClassic26;
import org.roview.randywinterclassic26.charm.Charm;
import org.roview.randywinterclassic26.item.ModItems;

/**
 * Projectile charms. Hooks: AbstractArrowMixin (homing, explosive arrows), SnowballMixin (snowstorm).
 * Homing Charm: arrows and tridents curve toward the nearest player or hostile mob ahead of them.
 * Explosive Arrow Charm: fully drawn bow shots and crossbow shots explode where they land.
 * Snowstorm Charm: snowballs deal damage, slow and chill.
 */
public final class ProjectilePowers {
	/** Whether explosive arrows break blocks. Off by default so bases are safe. */
	public static final GameRule<Boolean> EXPLOSIVE_ARROW_GRIEFING = GameRuleBuilder.forBoolean(false)
			.category(GameRuleCategory.PLAYER)
			.buildAndRegister(RandyWinterClassic26.id("explosive_arrow_griefing"));

	private static final double HOMING_RANGE = 24.0;
	/** Only targets within about 50 degrees of the arrow's heading. */
	private static final double HOMING_CONE = Math.cos(Math.toRadians(50));
	/** How hard the arrow turns each tick (0..1). */
	private static final double HOMING_TURN = 0.2;
	/** Arrows stop homing after 3 seconds, so they don't circle forever. */
	private static final int HOMING_TICKS = 60;

	private static final float EXPLOSION_POWER = 2.5F;

	public static final float SNOWBALL_DAMAGE = 3.0F;
	private static final int SNOWBALL_SLOW_TICKS = 40;
	private static final int SNOWBALL_FREEZE_TICKS = 80;

	private ProjectilePowers() {
	}

	public static void init() {
		// Loading the class registers the gamerule.
	}

	/** The player who fired {@code projectile}, if they wear {@code charm}. */
	public static @Nullable Player shooterWearing(Projectile projectile, net.minecraft.world.item.Item charm) {
		return projectile.getOwner() instanceof Player player && Charm.isWearing(player, charm) ? player : null;
	}

	// ---- Homing

	public static void steer(AbstractArrow arrow, boolean inGround) {
		// No physics: a loyalty trident on its way home.
		if (!(arrow.level() instanceof ServerLevel level) || inGround || arrow.isNoPhysics() || arrow.tickCount > HOMING_TICKS) {
			return;
		}
		Player shooter = shooterWearing(arrow, ModItems.HOMING_CHARM);
		if (shooter == null) {
			return;
		}
		Vec3 velocity = arrow.getDeltaMovement();
		double speed = velocity.length();
		if (speed < 0.3) {
			return;
		}
		Vec3 heading = velocity.scale(1.0 / speed);
		LivingEntity best = null;
		double bestScore = HOMING_CONE;
		for (LivingEntity target : level.getEntitiesOfClass(LivingEntity.class, arrow.getBoundingBox().inflate(HOMING_RANGE),
				target -> isHomingTarget(target, shooter))) {
			Vec3 toTarget = target.getBoundingBox().getCenter().subtract(arrow.position());
			double distance = toTarget.length();
			if (distance < 0.01 || distance > HOMING_RANGE) {
				continue;
			}
			double alignment = heading.dot(toTarget.scale(1.0 / distance));
			// Prefer targets straight ahead, then nearer ones.
			double score = alignment - distance / (HOMING_RANGE * 10);
			if (alignment >= HOMING_CONE && score > bestScore && inSight(level, arrow, target)) {
				best = target;
				bestScore = score;
			}
		}
		if (best == null) {
			return;
		}
		Vec3 toTarget = best.getBoundingBox().getCenter().subtract(arrow.position()).normalize();
		Vec3 turned = heading.scale(1 - HOMING_TURN).add(toTarget.scale(HOMING_TURN)).normalize().scale(speed);
		arrow.setDeltaMovement(turned);
		arrow.syncVelocity = true;
	}

	private static boolean inSight(ServerLevel level, AbstractArrow arrow, LivingEntity target) {
		return level.clip(new ClipContext(arrow.position(), target.getBoundingBox().getCenter(), ClipContext.Block.COLLIDER,
				ClipContext.Fluid.NONE, arrow)).getType() == HitResult.Type.MISS;
	}

	private static boolean isHomingTarget(LivingEntity target, Player shooter) {
		if (target == shooter || !target.isAlive() || target.isSpectator() || target instanceof ArmorStand) {
			return false;
		}
		return target instanceof Player player ? !player.isCreative() : target instanceof Enemy;
	}

	// ---- Explosive arrows

	/** A charged arrow in flight blows up when it passes this close to an enemy, so a near miss still hurts. */
	public static final double PROXIMITY_FUSE = 2.5;

	/** Each tick: detonate a flying explosive arrow that has come close to a creature it would hurt. */
	public static void proximityFuse(AbstractArrow arrow, boolean inGround) {
		if (inGround || arrow.tickCount < 3 || !(arrow.level() instanceof ServerLevel level) || arrow instanceof ThrownTrident) {
			return;
		}
		Player shooter = shooterWearing(arrow, ModItems.EXPLOSIVE_ARROW_CHARM);
		if (shooter == null) {
			return;
		}
		for (LivingEntity near : level.getEntitiesOfClass(LivingEntity.class, arrow.getBoundingBox().inflate(PROXIMITY_FUSE),
				e -> isHomingTarget(e, shooter) && e.distanceToSqr(arrow) <= PROXIMITY_FUSE * PROXIMITY_FUSE)) {
			explodeIfCharged(arrow, arrow.position());
			return;
		}
	}

	public static void explodeIfCharged(AbstractArrow arrow, Vec3 at) {
		if (!(arrow.level() instanceof ServerLevel level) || arrow instanceof ThrownTrident) {
			return;
		}
		Player shooter = shooterWearing(arrow, ModItems.EXPLOSIVE_ARROW_CHARM);
		if (shooter == null) {
			return;
		}
		ItemStack weapon = arrow.getWeaponItem();
		boolean charged = arrow.isCritArrow() || (weapon != null && weapon.is(Items.CROSSBOW));
		if (!charged) {
			return;
		}
		ExplosionDamageCalculator spareShooter = new ExplosionDamageCalculator() {
			@Override
			public boolean shouldDamageEntity(Explosion explosion, Entity entity) {
				return entity != shooter && super.shouldDamageEntity(explosion, entity);
			}

			@Override
			public float getKnockbackMultiplier(Entity entity) {
				return entity == shooter ? 0.0F : super.getKnockbackMultiplier(entity);
			}
		};
		Level.ExplosionInteraction terrain = level.getGameRules().get(EXPLOSIVE_ARROW_GRIEFING)
				? Level.ExplosionInteraction.BLOCK
				: Level.ExplosionInteraction.NONE;
		arrow.discard();
		level.explode(arrow, null, spareShooter, at.x, at.y, at.z, EXPLOSION_POWER, false, terrain);
	}

	// ---- Snowstorm

	public static boolean isSnowstorm(Projectile snowball) {
		return shooterWearing(snowball, ModItems.SNOWSTORM_CHARM) != null;
	}

	public static void chill(Projectile snowball, Entity hit) {
		if (!(hit instanceof LivingEntity target) || !(snowball.level() instanceof ServerLevel level) || !isSnowstorm(snowball)) {
			return;
		}
		target.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, SNOWBALL_SLOW_TICKS, 1), snowball.getOwner());
		target.setTicksFrozen(Math.max(target.getTicksFrozen(), SNOWBALL_FREEZE_TICKS));
		level.sendParticles(ParticleTypes.SNOWFLAKE, target.getX(), target.getY() + target.getBbHeight() * 0.6, target.getZ(), 12, 0.3, 0.4, 0.3, 0.02);
	}
}
