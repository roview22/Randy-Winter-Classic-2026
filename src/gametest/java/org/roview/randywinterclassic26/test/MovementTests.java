package org.roview.randywinterclassic26.test;

import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;

import org.roview.randywinterclassic26.item.ModItems;
import org.roview.randywinterclassic26.power.ViltrumiteFlight;

/** Fireproofing and Viltrumite flight permission. */
public class MovementTests {
	@GameTest
	public void superResistanceIsFireproof(GameTestHelper helper) {
		ServerPlayer player = TestSupport.survivalPlayer(helper);
		helper.assertFalse(player.fireImmune(), "not fireproof by default");
		TestSupport.equip(player, ModItems.BASIC_RESISTANCE_CHARM);
		helper.assertFalse(player.fireImmune(), "Basic Resistance isn't fireproof");
		TestSupport.unequipAll(player);
		TestSupport.equip(player, ModItems.SUPER_RESISTANCE_CHARM);
		helper.assertTrue(player.fireImmune(), "Super Resistance is fireproof");
		TestSupport.remove(player);
		helper.succeed();
	}

	@GameTest(maxTicks = 40)
	public void shrimpGrantsAndRevokesFlight(GameTestHelper helper) {
		ServerPlayer player = TestSupport.survivalPlayer(helper);
		TestSupport.equip(player, ModItems.SHRIMP_CHARM);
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
