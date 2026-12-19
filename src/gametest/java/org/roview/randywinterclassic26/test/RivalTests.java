package org.roview.randywinterclassic26.test;

import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.zombie.Husk;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.Vec3;

import org.roview.randywinterclassic26.item.ModItems;
import org.roview.randywinterclassic26.power.RivalPower;

/** The Rival. Flashtime reaches far, so these run one at a time. */
public class RivalTests {
	@GameTest(environment = "randywinterclassic26-test:alone_rival_rival_is_fast_but_mortal", maxTicks = 80)
	public void rivalIsFastButMortal(GameTestHelper helper) {
		ServerPlayer player = TestSupport.survivalPlayer(helper);
		TestSupport.equip(player, ModItems.RIVAL_CHARM);
		helper.runAfterDelay(3, () -> {
			helper.assertValueEqual(player.getMaxHealth(), 20.0F, "normal health");
			player.setHealth(10.0F);
			player.getFoodData().setFoodLevel(3);
			helper.runAfterDelay(30, () -> {
				helper.assertTrue(player.getHealth() > 10.0F, "healed");
				helper.assertValueEqual(player.getFoodData().getFoodLevel(), 20, "food");
				player.hurtServer(helper.getLevel(), player.damageSources().generic(), 1000.0F);
				helper.assertTrue(player.isDeadOrDying(), "a speedster can be killed");
				TestSupport.remove(player);
				helper.succeed();
			});
		});
	}

	@GameTest(environment = "randywinterclassic26-test:alone_rival_runs_on_water_and_lava_only_sprinting", maxTicks = 60)
	public void runsOnWaterAndLavaOnlySprinting(GameTestHelper helper) {
		ServerPlayer player = TestSupport.survivalPlayer(helper);
		var water = Fluids.WATER.getSource();
		var lava = Fluids.LAVA.getSource();
		player.setSprinting(true);
		helper.assertFalse(player.canStandOnFluid(water), "water without the charm (control)");
		TestSupport.equip(player, ModItems.RIVAL_CHARM);
		helper.assertTrue(player.canStandOnFluid(water) && player.canStandOnFluid(lava), "sprinting on water and lava");
		helper.assertTrue(player.fireImmune(), "lava running doesn't burn");
		player.setSprinting(false);
		helper.assertFalse(player.canStandOnFluid(water), "walking sinks");
		helper.assertFalse(player.fireImmune(), "standing in fire still burns");
		TestSupport.remove(player);
		helper.succeed();
	}

	@GameTest(environment = "randywinterclassic26-test:alone_rival_flashtime_slows_everything_nearby", maxTicks = 220)
	public void flashtimeSlowsEverythingNearby(GameTestHelper helper) {
		TestSupport.floor(helper);
		ServerPlayer player = TestSupport.player(helper, GameType.SURVIVAL, new Vec3(1.5, 1, 3.5));
		ServerPlayer other = TestSupport.player(helper, GameType.SURVIVAL, new Vec3(2.5, 1, 5.5));
		Husk husk = helper.spawn(EntityTypes.HUSK, new Vec3(5.5, 1, 3.5));
		husk.setNoAi(true);
		double speed = other.getAttributeValue(Attributes.MOVEMENT_SPEED);
		helper.assertFalse(RivalPower.flashtime(player), "Flashtime without the charm (control)");
		TestSupport.equip(player, ModItems.RIVAL_CHARM);
		helper.runAfterDelay(3, () -> {
			int before = husk.tickCount;
			helper.runAfterDelay(20, () -> {
				helper.assertTrue(husk.tickCount - before >= 19, "husk ticks normally (control)");
				helper.assertTrue(RivalPower.flashtime(player), "Flashtime");
				helper.assertFalse(RivalPower.flashtime(player), "no cooldown");
				int start = husk.tickCount;
				helper.runAfterDelay(40, () -> {
					helper.assertTrue(husk.tickCount - start <= 6, "husk ticked " + (husk.tickCount - start) + " times in 40");
					helper.assertTrue(other.getAttributeValue(Attributes.MOVEMENT_SPEED) < speed * 0.2, "other player slowed");
					helper.assertFalse(RivalPower.isSlowed(player), "the speedster isn't");
					helper.runAfterDelay(RivalPower.FLASHTIME_TICKS, () -> {
						helper.assertFalse(RivalPower.isSlowed(husk), "Flashtime ends");
						helper.assertTrue(Math.abs(other.getAttributeValue(Attributes.MOVEMENT_SPEED) - speed) < 1.0E-6, "speed restored");
						TestSupport.remove(other);
						TestSupport.remove(player);
						helper.succeed();
					});
				});
			});
		});
	}

	@GameTest(environment = "randywinterclassic26-test:alone_rival_phasing_passes_projectiles_and_runs_out", maxTicks = 100)
	public void phasingPassesProjectilesAndRunsOut(GameTestHelper helper) {
		ServerPlayer player = TestSupport.survivalPlayer(helper);
		helper.assertFalse(RivalPower.startPhasing(player), "phasing without the charm (control)");
		TestSupport.equip(player, ModItems.RIVAL_CHARM);
		helper.assertTrue(player.canBeHitByProjectile(), "arrows hit normally");
		helper.assertTrue(RivalPower.startPhasing(player), "phase");
		player.doTick();
		helper.assertTrue(player.noPhysics, "no collision while phasing");
		helper.assertFalse(player.canBeHitByProjectile(), "arrows pass through");
		helper.runAfterDelay(RivalPower.PHASE_TICKS + 3, () -> {
			helper.assertFalse(RivalPower.isPhasing(player), "didn't run out");
			TestSupport.remove(player);
			helper.succeed();
		});
	}

	@GameTest(environment = "randywinterclassic26-test:alone_rival_phasing_never_leaves_you_in_a_wall", maxTicks = 60)
	public void phasingNeverLeavesYouInAWall(GameTestHelper helper) {
		TestSupport.floor(helper);
		ServerPlayer player = TestSupport.player(helper, GameType.SURVIVAL, new Vec3(1.5, 1, 3.5));
		TestSupport.equip(player, ModItems.RIVAL_CHARM);
		helper.setBlock(4, 1, 3, Blocks.STONE);
		helper.setBlock(4, 2, 3, Blocks.STONE);
		Vec3 start = player.position();
		RivalPower.startPhasing(player);
		helper.runAfterDelay(3, () -> {
			Vec3 inside = helper.absoluteVec(new Vec3(4.5, 1, 3.5));
			player.setPos(inside.x, inside.y, inside.z);
			RivalPower.stopPhasing(player);
			helper.assertTrue(player.position().distanceTo(start) < 0.1, "left inside the wall at " + player.position());
			TestSupport.remove(player);
			helper.succeed();
		});
	}
}
