package org.roview.randywinterclassic26.test;

import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;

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

	@GameTest(maxTicks = 60)
	public void wingsFailWhenTimeRunsOut(GameTestHelper helper) {
		ServerPlayer player = TestSupport.survivalPlayer(helper);
		TestSupport.equip(player, ModItems.ICARUS_CHARM);
		player.setAttached(IcarusPower.USED, IcarusPower.FLIGHT_TICKS - 10);
		helper.runAfterDelay(3, () -> {
			takeOff(player);
			helper.runAfterDelay(4, () -> {
				helper.assertTrue(player.getAbilities().flying, "failed before the time was up");
				helper.assertTrue(IcarusPower.used(player) > IcarusPower.FLIGHT_TICKS - 10, "flying didn't use up time");
				helper.runAfterDelay(12, () -> {
					helper.assertFalse(player.getAbilities().flying || player.getAbilities().mayfly, "still flying past two minutes");
					helper.assertValueEqual(IcarusPower.state(player), IcarusPower.FALLING, "state");
					done(helper, player);
				});
			});
		});
	}

	@GameTest(maxTicks = 60)
	public void wingsFailAboveTheBuildLimit(GameTestHelper helper) {
		ServerPlayer player = TestSupport.survivalPlayer(helper);
		TestSupport.equip(player, ModItems.ICARUS_CHARM);
		int ceiling = helper.getLevel().getMaxY() + 1;
		helper.runAfterDelay(3, () -> {
			takeOff(player);
			player.setPos(player.getX(), ceiling - 2, player.getZ());
			helper.runAfterDelay(3, () -> {
				helper.assertTrue(player.getAbilities().flying, "failed below the build limit (control)");
				player.setPos(player.getX(), ceiling + 2, player.getZ());
				helper.runAfterDelay(3, () -> {
					helper.assertFalse(player.getAbilities().flying || player.getAbilities().mayfly, "flying above the build limit");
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

	@GameTest(maxTicks = 60)
	public void brokenWingsMendOnlyOnTheGround(GameTestHelper helper) {
		ServerPlayer player = TestSupport.survivalPlayer(helper);
		TestSupport.equip(player, ModItems.ICARUS_CHARM);
		player.setOnGround(false);
		player.setAttached(IcarusPower.USED, 6);
		player.setAttached(IcarusPower.STATE, IcarusPower.FALLING);
		helper.runAfterDelay(8, () -> {
			helper.assertValueEqual(IcarusPower.used(player), 6, "refill in mid-air");
			helper.assertFalse(player.getAbilities().mayfly, "flight with broken wings");
			player.setOnGround(true);
			helper.runAfterDelay(4, () -> {
				helper.assertValueEqual(IcarusPower.state(player), IcarusPower.MENDING, "state after landing");
				helper.assertFalse(player.getAbilities().mayfly, "flight before fully mended");
				helper.runAfterDelay(16, () -> {
					helper.assertValueEqual(IcarusPower.used(player), 0, "used after mending");
					helper.assertTrue(player.getAbilities().mayfly, "no flight once mended");
					done(helper, player);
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
	public void dyingDoesNotRefillTheWings(GameTestHelper helper) {
		ServerPlayer player = TestSupport.survivalPlayer(helper);
		TestSupport.equip(player, ModItems.ICARUS_CHARM);
		player.setOnGround(false);
		player.setAttached(IcarusPower.USED, 1000);
		player.kill(helper.getLevel());
		ServerPlayer again = helper.getLevel().getServer().getPlayerList().respawn(player, false, Entity.RemovalReason.KILLED);
		helper.assertValueEqual(IcarusPower.used(again), 1000, "flight used after respawn");
		done(helper, again);
	}
}
