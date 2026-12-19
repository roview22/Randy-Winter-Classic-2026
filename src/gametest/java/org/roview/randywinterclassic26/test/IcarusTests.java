package org.roview.randywinterclassic26.test;

import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.dimension.DimensionDefaults;

import org.roview.randywinterclassic26.item.ModItems;
import org.roview.randywinterclassic26.power.DoubleJumpPower;
import org.roview.randywinterclassic26.power.IcarusPower;

/** Icarus' Charm. Fake players don't move themselves, so tests set flying and onGround directly. */
public class IcarusTests {
	private static void takeOff(ServerPlayer player) {
		player.setOnGround(false);
		player.getAbilities().flying = true;
	}

	private static void done(GameTestHelper helper, ServerPlayer player) {
		TestSupport.remove(player);
		helper.succeed();
	}

	@GameTest(maxTicks = 40)
	public void flightOnlyWhileWorn(GameTestHelper helper) {
		ServerPlayer player = TestSupport.survivalPlayer(helper);
		helper.runAfterDelay(3, () -> {
			helper.assertFalse(player.getAbilities().mayfly, "flight without the charm (control)");
			TestSupport.equip(player, ModItems.ICARUS_CHARM);
			helper.runAfterDelay(3, () -> {
				helper.assertTrue(player.getAbilities().mayfly, "no flight with the charm");
				takeOff(player);
				TestSupport.unequipAll(player);
				helper.runAfterDelay(3, () -> {
					helper.assertFalse(player.getAbilities().mayfly || player.getAbilities().flying, "still flying after taking it off");
					done(helper, player);
				});
			});
		});
	}

	@GameTest(maxTicks = 260)
	public void flightHasNoTimeLimit(GameTestHelper helper) {
		ServerPlayer player = TestSupport.survivalPlayer(helper);
		TestSupport.equip(player, ModItems.ICARUS_CHARM);
		helper.runAfterDelay(3, () -> {
			takeOff(player);
			helper.runAfterDelay(200, () -> {
				helper.assertTrue(player.getAbilities().flying && player.getAbilities().mayfly, "flight ran out");
				helper.assertValueEqual(IcarusPower.state(player), IcarusPower.WHOLE, "state");
				done(helper, player);
			});
		});
	}

	@GameTest(maxTicks = 60)
	public void wingsFailJustAboveTheClouds(GameTestHelper helper) {
		ServerPlayer player = TestSupport.survivalPlayer(helper);
		TestSupport.equip(player, ModItems.ICARUS_CHARM);
		helper.assertTrue(IcarusPower.CEILING > DimensionDefaults.OVERWORLD_CLOUD_HEIGHT + 4, "ceiling isn't above the clouds");
		helper.runAfterDelay(3, () -> {
			takeOff(player);
			player.setPos(player.getX(), IcarusPower.CEILING - 1, player.getZ());
			helper.runAfterDelay(3, () -> {
				helper.assertTrue(player.getAbilities().flying, "failed below the ceiling (control)");
				player.setPos(player.getX(), IcarusPower.CEILING + 1, player.getZ());
				helper.runAfterDelay(3, () -> {
					helper.assertFalse(player.getAbilities().flying || player.getAbilities().mayfly, "flying above the ceiling");
					helper.assertValueEqual(IcarusPower.state(player), IcarusPower.FALLING, "state");
					done(helper, player);
				});
			});
		});
	}

	@GameTest(maxTicks = 40)
	public void fallsHurtUnlessFlying(GameTestHelper helper) {
		ServerPlayer player = TestSupport.survivalPlayer(helper);
		TestSupport.equip(player, ModItems.ICARUS_CHARM);
		helper.runAfterDelay(3, () -> {
			takeOff(player);
			player.causeFallDamage(10.0, 1.0F, player.damageSources().fall());
			helper.assertValueEqual(player.getHealth(), player.getMaxHealth(), "health after touching down in flight");
			player.getAbilities().flying = false;
			player.causeFallDamage(10.0, 1.0F, player.damageSources().fall());
			helper.assertTrue(player.getHealth() < player.getMaxHealth(), "a fall with folded wings didn't hurt");
			done(helper, player);
		});
	}

	@GameTest(maxTicks = 80)
	public void brokenWingsMendOnlyOnTheGround(GameTestHelper helper) {
		ServerPlayer player = TestSupport.survivalPlayer(helper);
		TestSupport.equip(player, ModItems.ICARUS_CHARM);
		player.setOnGround(false);
		player.setAttached(IcarusPower.STATE, IcarusPower.FALLING);
		helper.runAfterDelay(8, () -> {
			helper.assertValueEqual(IcarusPower.state(player), IcarusPower.FALLING, "state in mid-air");
			helper.assertFalse(player.getAbilities().mayfly, "flight with broken wings");
			player.setOnGround(true);
			helper.runAfterDelay(4, () -> {
				helper.assertValueEqual(IcarusPower.state(player), IcarusPower.MENDING, "state after landing");
				int left = IcarusPower.mendTicks(player);
				helper.assertTrue(left < IcarusPower.MEND_TICKS && left > IcarusPower.MEND_TICKS - 10, "mending time: " + left);
				player.setOnGround(false);
				player.setAttached(IcarusPower.MEND, 10);
				helper.runAfterDelay(16, () -> {
					helper.assertValueEqual(IcarusPower.mendTicks(player), 10, "mending in mid-air");
					player.setOnGround(true);
					helper.runAfterDelay(6, () -> {
						helper.assertFalse(player.getAbilities().mayfly, "flight before fully mended");
						helper.runAfterDelay(10, () -> {
							helper.assertValueEqual(IcarusPower.state(player), IcarusPower.WHOLE, "state once mended");
							helper.assertTrue(player.getAbilities().mayfly, "no flight once mended");
							done(helper, player);
						});
					});
				});
			});
		});
	}

	@GameTest(maxTicks = 40)
	public void noDoubleJumpOutOfACrash(GameTestHelper helper) {
		ServerPlayer player = TestSupport.survivalPlayer(helper);
		TestSupport.equip(player, ModItems.ICARUS_CHARM, ModItems.WINGS_CHARM);
		player.setOnGround(false);
		player.fallDistance = 20.0;
		DoubleJumpPower.onDoubleJump(player);
		helper.assertValueEqual(player.fallDistance, 0.0, "fall distance after a double jump (control)");
		player.setAttached(IcarusPower.STATE, IcarusPower.FALLING);
		player.fallDistance = 20.0;
		helper.assertFalse(DoubleJumpPower.canDoubleJump(player), "can double jump out of a crash");
		DoubleJumpPower.onDoubleJump(player);
		helper.assertValueEqual(player.fallDistance, 20.0, "fall distance in a crash");
		done(helper, player);
	}

	@GameTest(maxTicks = 40)
	public void dyingDoesNotMendTheWings(GameTestHelper helper) {
		ServerPlayer player = TestSupport.survivalPlayer(helper);
		TestSupport.equip(player, ModItems.ICARUS_CHARM);
		player.setOnGround(false);
		player.setAttached(IcarusPower.STATE, IcarusPower.MENDING);
		player.setAttached(IcarusPower.MEND, 400);
		player.kill(helper.getLevel());
		ServerPlayer again = helper.getLevel().getServer().getPlayerList().respawn(player, false, Entity.RemovalReason.KILLED);
		helper.assertValueEqual(IcarusPower.state(again), IcarusPower.MENDING, "state after respawn");
		helper.assertValueEqual(IcarusPower.mendTicks(again), 400, "mending time after respawn");
		done(helper, again);
	}
}
