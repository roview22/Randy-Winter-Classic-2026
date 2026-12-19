package org.roview.randywinterclassic26.test;

import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.monster.zombie.Husk;
import net.minecraft.world.entity.projectile.arrow.Arrow;
import net.minecraft.world.entity.projectile.throwableitemprojectile.Snowball;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

import org.roview.randywinterclassic26.item.ModItems;
import org.roview.randywinterclassic26.power.HeartbeamPower;

/** Snowstorm, Explosive Arrow, Homing and Heartbeam charms. Targets are AI-less husks (they don't burn in daylight). */
public class ProjectileTests {
	private static Husk target(GameTestHelper helper, double x, double z) {
		Husk husk = helper.spawn(EntityTypes.HUSK, new Vec3(x, 1, z));
		husk.setNoAi(true);
		return husk;
	}

	private static boolean hurt(Husk husk) {
		return husk.getHealth() < husk.getMaxHealth() || husk.isDeadOrDying();
	}

	private static Arrow arrow(GameTestHelper helper, ServerPlayer owner, Vec3 relative, Vec3 direction, ItemStack weapon) {
		Arrow arrow = new Arrow(helper.getLevel(), owner, new ItemStack(Items.ARROW), weapon);
		Vec3 pos = helper.absoluteVec(relative);
		arrow.setPos(pos.x, pos.y, pos.z);
		arrow.shoot(direction.x, direction.y, direction.z, 1.5F, 0.0F);
		helper.getLevel().addFreshEntity(arrow);
		return arrow;
	}

	@GameTest(maxTicks = 60)
	public void snowstormSnowballsHurtAndSlow(GameTestHelper helper) {
		TestSupport.floor(helper);
		ServerPlayer player = TestSupport.survivalPlayer(helper);
		TestSupport.equip(player, ModItems.SNOWSTORM_CHARM);
		Husk husk = target(helper, 4.5, 4.5);
		Snowball snowball = new Snowball(helper.getLevel(), player, new ItemStack(Items.SNOWBALL));
		Vec3 pos = helper.absoluteVec(new Vec3(4.5, 4.5, 4.5));
		snowball.setPos(pos.x, pos.y, pos.z);
		snowball.shoot(0, -1, 0, 1.0F, 0.0F);
		helper.getLevel().addFreshEntity(snowball);
		helper.succeedWhen(() -> {
			helper.assertTrue(hurt(husk), "snowball didn't hurt the husk");
			helper.assertTrue(husk.hasEffect(MobEffects.SLOWNESS), "husk not slowed");
			TestSupport.remove(player);
		});
	}

	@GameTest(maxTicks = 60)
	public void explosiveArrowsExplodeButSpareShooterAndBlocks(GameTestHelper helper) {
		TestSupport.floor(helper);
		ServerPlayer player = TestSupport.survivalPlayer(helper);
		TestSupport.equip(player, ModItems.EXPLOSIVE_ARROW_CHARM);
		Husk husk = target(helper, 5.5, 5.5);
		float shooterHealth = player.getHealth();
		// Crossbow shots always count as fully charged.
		arrow(helper, player, new Vec3(5.5, 4.5, 4.0), new Vec3(0, -1, 0), new ItemStack(Items.CROSSBOW));
		helper.succeedWhen(() -> {
			helper.assertTrue(hurt(husk), "explosion didn't hurt the husk");
			helper.assertValueEqual(player.getHealth(), shooterHealth, "shooter health");
			helper.assertBlockPresent(Blocks.STONE, new BlockPos(5, 0, 4));
			TestSupport.remove(player);
		});
	}

	@GameTest(maxTicks = 60)
	public void weakBowShotsDontExplode(GameTestHelper helper) {
		TestSupport.floor(helper);
		ServerPlayer player = TestSupport.survivalPlayer(helper);
		TestSupport.equip(player, ModItems.EXPLOSIVE_ARROW_CHARM);
		Husk husk = target(helper, 5.5, 6.5);
		// Not a crit and not from a crossbow: lands quietly 2 blocks from the husk.
		Arrow shot = arrow(helper, player, new Vec3(5.5, 4.5, 4.5), new Vec3(0, -1, 0), new ItemStack(Items.BOW));
		helper.runAfterDelay(30, () -> {
			helper.assertFalse(hurt(husk), "a weak shot exploded");
			helper.assertFalse(shot.isRemoved(), "the arrow should still be stuck in the ground");
			TestSupport.remove(player);
			helper.succeed();
		});
	}

	// Homing tests run alone (own environment, so their own batch): a homing arrow would happily
	// lock on to another test's fake player. Shooters are creative so they aren't targets either.
	private static final String ISOLATED = "randywinterclassic26-test:isolated";
	private static final String LONG_RANGE = "randywinterclassic26-test:long_range";

	/** Shoots along +Z from the near end; the husk stands 3 blocks to the side, 14.5 blocks out. */
	private static Husk longShot(GameTestHelper helper, boolean homing) {
		ServerPlayer player = TestSupport.player(helper, GameType.CREATIVE, new Vec3(1.5, 1, 1.5));
		if (homing) {
			TestSupport.equip(player, ModItems.HOMING_CHARM);
		}
		Husk husk = target(helper, 4.5, 16.0);
		arrow(helper, player, new Vec3(1.5, 2.0, 1.5), new Vec3(0, 0.1, 1), new ItemStack(Items.BOW));
		return husk;
	}

	@GameTest(environment = ISOLATED, structure = LONG_RANGE, maxTicks = 80)
	public void homingArrowsCurveIntoTargets(GameTestHelper helper) {
		Husk husk = longShot(helper, true);
		helper.succeedWhen(() -> helper.assertTrue(hurt(husk), "homing arrow missed"));
	}

	@GameTest(environment = ISOLATED, structure = LONG_RANGE, maxTicks = 80)
	public void plainArrowsMissTheSameShot(GameTestHelper helper) {
		Husk husk = longShot(helper, false);
		helper.runAfterDelay(40, () -> {
			helper.assertFalse(hurt(husk), "the control shot hit; the homing test proves nothing");
			helper.succeed();
		});
	}

	@GameTest(environment = "randywinterclassic26-test:alone_heartbeam_hits_and_has_cooldown", maxTicks = 80)
	public void heartbeamHitsAndHasCooldown(GameTestHelper helper) {
		TestSupport.floor(helper);
		// Facing +X (yaw -90).
		ServerPlayer player = TestSupport.player(helper, GameType.SURVIVAL, new Vec3(1.5, 1, 3.5));
		TestSupport.face(player, -90.0F);
		TestSupport.equip(player, ModItems.HEARTBEAM_CHARM);
		Husk husk = target(helper, 6.0, 3.5);
		helper.assertTrue(HeartbeamPower.fire(player), "beam didn't start");
		helper.assertFalse(HeartbeamPower.fire(player), "beam fired again during its cooldown");
		helper.succeedWhen(() -> {
			helper.assertTrue(hurt(husk), "beam didn't hurt the husk");
			TestSupport.remove(player);
		});
	}

	@GameTest(environment = "randywinterclassic26-test:alone_heartbeam_stops_at_walls", maxTicks = 80)
	public void heartbeamStopsAtWalls(GameTestHelper helper) {
		TestSupport.floor(helper);
		ServerPlayer player = TestSupport.player(helper, GameType.SURVIVAL, new Vec3(1.5, 1, 3.5));
		TestSupport.face(player, -90.0F);
		TestSupport.equip(player, ModItems.HEARTBEAM_CHARM);
		wall(helper, 3, 3); // three blocks thick: one more than the beam gets through
		Husk husk = target(helper, 7.0, 3.5);
		helper.assertTrue(HeartbeamPower.fire(player), "beam didn't start");
		helper.runAfterDelay(HeartbeamPower.CHARGE_TICKS + HeartbeamPower.FIRE_TICKS + 2, () -> {
			helper.assertFalse(hurt(husk), "beam went through a wall");
			helper.assertTrue(player.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.MOVEMENT_SPEED)
					.getModifier(net.minecraft.resources.Identifier.fromNamespaceAndPath("randywinterclassic26", "heartbeam_slow")) == null,
					"slowdown not removed after the beam");
			TestSupport.remove(player);
			helper.succeed();
		});
	}

	/** A stone wall across the lane, {@code thickness} blocks deep from x = {@code from}. */
	private static void wall(GameTestHelper helper, int from, int thickness) {
		for (int x = from; x < from + thickness; x++) {
			for (int y = 1; y < 4; y++) {
				for (int z = 2; z < 6; z++) {
					helper.setBlock(x, y, z, Blocks.STONE);
				}
			}
		}
	}

	/** Fire at a tough, motionless husk behind {@code wallThickness} of stone; {@code check} gets the health it lost. */
	private static void beamAtHusk(GameTestHelper helper, int wallThickness, double armor, java.util.function.Consumer<Float> check) {
		TestSupport.floor(helper);
		ServerPlayer player = TestSupport.player(helper, GameType.SURVIVAL, new Vec3(1.5, 1, 3.5));
		TestSupport.face(player, -90.0F);
		TestSupport.equip(player, ModItems.HEARTBEAM_CHARM);
		wall(helper, 3, wallThickness);
		Husk husk = target(helper, 6.5, 3.5);
		husk.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.MAX_HEALTH).setBaseValue(200.0);
		husk.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.ARMOR).setBaseValue(armor);
		husk.setHealth(200.0F);
		helper.assertTrue(HeartbeamPower.fire(player), "beam didn't start");
		helper.runAfterDelay(HeartbeamPower.CHARGE_TICKS + HeartbeamPower.FIRE_TICKS + 2, () -> {
			check.accept(200.0F - husk.getHealth());
			TestSupport.remove(player);
			helper.succeed();
		});
	}

	@GameTest(environment = "randywinterclassic26-test:alone_heartbeam_lands_every_pulse", maxTicks = 80)
	public void heartbeamLandsEveryPulse(GameTestHelper helper) {
		beamAtHusk(helper, 0, 0.0, lost -> helper.assertValueEqual(lost, 56.0F, "damage to an unarmored target (8 pulses of 7)"));
	}

	@GameTest(environment = "randywinterclassic26-test:alone_heartbeam_partly_ignores_armor", maxTicks = 80)
	public void heartbeamPartlyIgnoresArmor(GameTestHelper helper) {
		beamAtHusk(helper, 0, 30.0, lost -> helper.assertTrue(lost > 16.0F && lost < 56.0F, "damage through heavy armor: " + lost));
	}

	@GameTest(environment = "randywinterclassic26-test:alone_heartbeam_pierces_thin_walls", maxTicks = 80)
	public void heartbeamPiercesThinWalls(GameTestHelper helper) {
		beamAtHusk(helper, 1, 0.0, lost -> helper.assertValueEqual(lost, 56.0F, "damage through a one block wall"));
	}

	@GameTest(environment = "randywinterclassic26-test:alone_heartbeam_cooldown_survives_death", maxTicks = 40)
	public void heartbeamCooldownSurvivesDeath(GameTestHelper helper) {
		ServerPlayer player = TestSupport.survivalPlayer(helper);
		TestSupport.equip(player, ModItems.HEARTBEAM_CHARM);
		helper.assertTrue(HeartbeamPower.fire(player), "beam didn't start");
		player.kill(helper.getLevel());
		ServerPlayer again = helper.getLevel().getServer().getPlayerList().respawn(player, false, net.minecraft.world.entity.Entity.RemovalReason.KILLED);
		helper.assertFalse(HeartbeamPower.fire(again), "dying reset the cooldown");
		TestSupport.remove(again);
		helper.succeed();
	}
}
