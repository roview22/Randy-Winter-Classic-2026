package org.roview.randywinterclassic26.test;

import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;

import org.roview.randywinterclassic26.charm.Charm;
import org.roview.randywinterclassic26.item.ModItems;
import org.roview.randywinterclassic26.power.BrushPower;
import org.roview.randywinterclassic26.power.Cooldowns;

/** The Toothbrush and Hat Charms. */
public class BrushTests {
	private static void effects(ServerPlayer player) {
		player.addEffect(new MobEffectInstance(MobEffects.SPEED, 6000));
		player.addEffect(new MobEffectInstance(MobEffects.POISON, 6000));
	}

	@GameTest(maxTicks = 220)
	public void brushingFor3SecondsClearsEveryEffectThenRecharges(GameTestHelper helper) {
		TestSupport.floor(helper);
		ServerPlayer player = TestSupport.survivalPlayer(helper);
		// Control: no charm, holding does nothing.
		effects(player);
		BrushPower.hold(player, true);
		helper.runAfterDelay(BrushPower.BRUSH_TICKS + 5, () -> {
			helper.assertTrue(player.hasEffect(MobEffects.SPEED), "brushed without the charm (control)");
			TestSupport.equip(player, ModItems.TOOTHBRUSH_CHARM);
			BrushPower.hold(player, true);
			helper.runAfterDelay(BrushPower.BRUSH_TICKS / 2, () -> {
				helper.assertTrue(player.hasEffect(MobEffects.SPEED), "effects gone halfway");
				BrushPower.hold(player, false);
				helper.runAfterDelay(BrushPower.BRUSH_TICKS, () -> {
					helper.assertTrue(player.hasEffect(MobEffects.SPEED) && player.hasEffect(MobEffects.POISON), "letting go still cleaned");
					helper.assertValueEqual(Cooldowns.remainingTicks(player, Cooldowns.TOOTHBRUSH), 0, "cooldown after a stopped brush");
					BrushPower.hold(player, true);
					helper.runAfterDelay(BrushPower.BRUSH_TICKS + 3, () -> {
						helper.assertTrue(!player.hasEffect(MobEffects.SPEED) && !player.hasEffect(MobEffects.POISON), "effects left after brushing: " + player.getActiveEffects());
						helper.assertTrue(Cooldowns.remainingTicks(player, Cooldowns.TOOTHBRUSH) > BrushPower.COOLDOWN_TICKS - 10, "no cooldown");
						// During the cooldown it won't start.
						effects(player);
						BrushPower.hold(player, false);
						BrushPower.hold(player, true);
						helper.assertValueEqual(BrushPower.progress(player), 0, "brushing during the cooldown");
						TestSupport.remove(player);
						helper.succeed();
					});
				});
			});
		});
	}

	@GameTest(maxTicks = 120)
	public void takingTheToothbrushOffStopsBrushing(GameTestHelper helper) {
		TestSupport.floor(helper);
		ServerPlayer player = TestSupport.survivalPlayer(helper);
		TestSupport.equip(player, ModItems.TOOTHBRUSH_CHARM);
		effects(player);
		helper.runAfterDelay(3, () -> {
			BrushPower.hold(player, true);
			helper.runAfterDelay(20, () -> {
				TestSupport.unequipAll(player);
				helper.runAfterDelay(BrushPower.BRUSH_TICKS, () -> {
					helper.assertTrue(player.hasEffect(MobEffects.SPEED), "brushed after the charm came off");
					TestSupport.remove(player);
					helper.succeed();
				});
			});
		});
	}

	@GameTest
	public void hatAndToothbrushCostOneNotchEach(GameTestHelper helper) {
		ServerPlayer player = TestSupport.survivalPlayer(helper);
		helper.assertValueEqual(Charm.cost(ModItems.HAT_CHARM), 1, "hat notches");
		helper.assertValueEqual(Charm.cost(ModItems.TOOTHBRUSH_CHARM), 1, "toothbrush notches");
		TestSupport.equip(player, ModItems.HAT_CHARM);
		helper.assertTrue(Charm.isWearing(player, ModItems.HAT_CHARM), "hat not worn");
		TestSupport.remove(player);
		helper.succeed();
	}
}
