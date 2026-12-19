package org.roview.randywinterclassic26.test;

import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.material.Fluids;

import org.roview.randywinterclassic26.item.ModItems;
import org.roview.randywinterclassic26.power.ViltrumiteFlight;

/** Speed totems, fireproofing and Viltrumite flight permission. */
public class MovementTests {
	@GameTest(maxTicks = 40)
	public void superSpeedStats(GameTestHelper helper) {
		ServerPlayer player = TestSupport.survivalPlayer(helper);
		double base = player.getAttributeBaseValue(Attributes.MOVEMENT_SPEED);
		TestSupport.equip(player, ModItems.SUPER_SPEED_TOTEM);
		helper.runAfterDelay(2, () -> {
			helper.assertTrue(Math.abs(player.getAttributeValue(Attributes.MOVEMENT_SPEED) - base * 2.2) < 1.0E-6,
					"movement speed with +120%: " + player.getAttributeValue(Attributes.MOVEMENT_SPEED));
			TestSupport.remove(player);
			helper.succeed();
		});
	}

	@GameTest
	public void sprintingOnWaterAndLava(GameTestHelper helper) {
		ServerPlayer player = TestSupport.survivalPlayer(helper);
		var water = Fluids.WATER.getSource();
		var lava = Fluids.LAVA.getSource();
		TestSupport.equip(player, ModItems.SPEED_TOTEM);
		player.setSprinting(false);
		helper.assertFalse(player.canStandOnFluid(water), "walking (not sprinting) sinks");
		player.setSprinting(true);
		helper.assertTrue(player.canStandOnFluid(water), "Speed Totem sprints on water");
		helper.assertFalse(player.canStandOnFluid(lava), "Speed Totem can't run on lava");
		TestSupport.unequipAll(player);
		TestSupport.equip(player, ModItems.SUPER_SPEED_TOTEM);
		helper.assertTrue(player.canStandOnFluid(lava), "Super Speed Totem sprints on lava");
		TestSupport.unequipAll(player);
		TestSupport.equip(player, ModItems.BASIC_SPEED_TOTEM);
		helper.assertFalse(player.canStandOnFluid(water), "Basic Speed Totem can't run on water");
		TestSupport.remove(player);
		helper.succeed();
	}

	@GameTest
	public void superResistanceIsFireproof(GameTestHelper helper) {
		ServerPlayer player = TestSupport.survivalPlayer(helper);
		helper.assertFalse(player.fireImmune(), "not fireproof by default");
		TestSupport.equip(player, ModItems.RESISTANCE_TOTEM);
		helper.assertFalse(player.fireImmune(), "Resistance (Rare) isn't fireproof");
		TestSupport.unequipAll(player);
		TestSupport.equip(player, ModItems.SUPER_RESISTANCE_TOTEM);
		helper.assertTrue(player.fireImmune(), "Super Resistance is fireproof");
		TestSupport.remove(player);
		helper.succeed();
	}

	@GameTest(maxTicks = 40)
	public void shrimpGrantsAndRevokesFlight(GameTestHelper helper) {
		ServerPlayer player = TestSupport.survivalPlayer(helper);
		TestSupport.equip(player, ModItems.SHRIMP_TOTEM);
		helper.runAfterDelay(2, () -> {
			helper.assertTrue(player.getAbilities().mayfly, "Viltrumite may fly");
			helper.assertTrue(ViltrumiteFlight.isViltrumite(player), "is a Viltrumite");
			TestSupport.unequipAll(player);
			helper.runAfterDelay(2, () -> {
				helper.assertFalse(player.getAbilities().mayfly, "flight revoked after unequipping");
				TestSupport.remove(player);
				helper.succeed();
			});
		});
	}
}
