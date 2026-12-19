package org.roview.randywinterclassic26.test;

import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;

import org.roview.randywinterclassic26.emblem.Emblem;
import org.roview.randywinterclassic26.item.ModItems;

/** Stats, damage reduction, Phoenix rebirth, regeneration and death drops. */
public class CombatTests {
	@GameTest(maxTicks = 40)
	public void statsApplyAndComeOff(GameTestHelper helper) {
		ServerPlayer player = TestSupport.survivalPlayer(helper);
		double base = player.getAttributeValue(Attributes.ATTACK_DAMAGE);
		TestSupport.equip(player, ModItems.SUPER_STRENGTH_TOTEM);
		helper.runAfterDelay(2, () -> {
			helper.assertValueEqual(player.getAttributeValue(Attributes.ATTACK_DAMAGE), base + 7.0, "attack damage with Super Strength");
			TestSupport.unequipAll(player);
			helper.runAfterDelay(2, () -> {
				helper.assertValueEqual(player.getAttributeValue(Attributes.ATTACK_DAMAGE), base, "attack damage after unequipping");
				TestSupport.remove(player);
				helper.succeed();
			});
		});
	}

	@GameTest(maxTicks = 40)
	public void resistanceCutsDamage(GameTestHelper helper) {
		ServerPlayer player = TestSupport.survivalPlayer(helper);
		TestSupport.equip(player, ModItems.SUPER_RESISTANCE_TOTEM);
		helper.runAfterDelay(2, () -> {
			player.setHealth(player.getMaxHealth());
			float before = player.getHealth();
			player.hurtServer(helper.getLevel(), player.damageSources().generic(), 10.0F);
			helper.assertValueEqual(before - player.getHealth(), 6.0F, "damage taken from a 10 damage hit (40% less)");
			TestSupport.remove(player);
			helper.succeed();
		});
	}

	@GameTest(maxTicks = 40)
	public void resistanceDoesNotBlockKill(GameTestHelper helper) {
		ServerPlayer player = TestSupport.survivalPlayer(helper);
		TestSupport.equip(player, ModItems.SUPER_RESISTANCE_TOTEM);
		helper.runAfterDelay(2, () -> {
			player.hurtServer(helper.getLevel(), player.damageSources().genericKill(), Float.MAX_VALUE);
			helper.assertTrue(player.isDeadOrDying(), "/kill still kills");
			TestSupport.remove(player);
			helper.succeed();
		});
	}

	@GameTest(maxTicks = 60)
	public void phoenixSavesOnceThenRecharges(GameTestHelper helper) {
		ServerPlayer player = TestSupport.survivalPlayer(helper);
		TestSupport.equip(player, ModItems.PHOENIX_TOTEM);
		helper.runAfterDelay(2, () -> {
			player.hurtServer(helper.getLevel(), player.damageSources().generic(), 1000.0F);
			helper.assertTrue(player.isAlive() && player.getHealth() > 0, "Phoenix Totem saved the player");
			helper.assertTrue(Emblem.isWearing(player, ModItems.PHOENIX_TOTEM), "the Phoenix Totem isn't used up");
			// Past vanilla's half-second damage cooldown, still far inside the 10 minute recharge.
			helper.runAfterDelay(25, () -> {
				player.hurtServer(helper.getLevel(), player.damageSources().generic(), 1000.0F);
				helper.assertTrue(player.isDeadOrDying(), "second fatal hit while recharging kills");
				TestSupport.remove(player);
				helper.succeed();
			});
		});
	}

	@GameTest(maxTicks = 40)
	public void phoenixDoesNotBlockKill(GameTestHelper helper) {
		ServerPlayer player = TestSupport.survivalPlayer(helper);
		TestSupport.equip(player, ModItems.PHOENIX_TOTEM);
		helper.runAfterDelay(2, () -> {
			player.hurtServer(helper.getLevel(), player.damageSources().genericKill(), Float.MAX_VALUE);
			helper.assertTrue(player.isDeadOrDying(), "/kill bypasses the Phoenix Totem");
			TestSupport.remove(player);
			helper.succeed();
		});
	}

	@GameTest(maxTicks = 100)
	public void superHealthRegenerates(GameTestHelper helper) {
		ServerPlayer player = TestSupport.survivalPlayer(helper);
		TestSupport.equip(player, ModItems.SUPER_HEALTH_TOTEM);
		player.getFoodData().setFoodLevel(0);
		helper.runAfterDelay(2, () -> {
			helper.assertValueEqual(player.getMaxHealth(), 20.0F + 24.0F, "max health with Super Health");
			player.setHealth(10.0F);
			helper.runAfterDelay(65, () -> {
				helper.assertTrue(player.getHealth() > 10.0F, "regenerated even while starving (health " + player.getHealth() + ")");
				TestSupport.remove(player);
				helper.succeed();
			});
		});
	}

	@GameTest(maxTicks = 40)
	public void totemsDropOnDeath(GameTestHelper helper) {
		ServerPlayer player = TestSupport.survivalPlayer(helper);
		TestSupport.equip(player, ModItems.STRENGTH_TOTEM, ModItems.MAGNET_TOTEM);
		player.hurtServer(helper.getLevel(), player.damageSources().genericKill(), Float.MAX_VALUE);
		helper.runAfterDelay(2, () -> {
			helper.assertTrue(Emblem.worn(player).isEmpty(), "slots emptied on death");
			helper.assertItemEntityPresent(ModItems.STRENGTH_TOTEM);
			helper.assertItemEntityPresent(ModItems.MAGNET_TOTEM);
			helper.assertValueEqual(Emblem.capacity(player), Emblem.NOTCHES, "unlocked notches survive death");
			TestSupport.remove(player);
			helper.succeed();
		});
	}
}
