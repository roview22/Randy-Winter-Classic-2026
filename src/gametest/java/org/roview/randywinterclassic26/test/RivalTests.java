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

/** The Rival. */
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
