package org.roview.randywinterclassic26.test;

import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;

import org.roview.randywinterclassic26.charm.Charm;
import org.roview.randywinterclassic26.item.ModItems;

/** Stats, damage reduction, Phoenix rebirth, regeneration and death drops. */
public class CombatTests {
	@GameTest(maxTicks = 40)
	public void statsApplyAndComeOff(GameTestHelper helper) {
		ServerPlayer player = TestSupport.survivalPlayer(helper);
		double base = player.getAttributeValue(Attributes.ATTACK_DAMAGE);
		TestSupport.equip(player, ModItems.SUPER_STRENGTH_CHARM);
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
		TestSupport.equip(player, ModItems.SUPER_RESISTANCE_CHARM);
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
		TestSupport.equip(player, ModItems.SUPER_RESISTANCE_CHARM);
		helper.runAfterDelay(2, () -> {
			player.hurtServer(helper.getLevel(), player.damageSources().genericKill(), Float.MAX_VALUE);
			helper.assertTrue(player.isDeadOrDying(), "/kill still kills");
			TestSupport.remove(player);
			helper.succeed();
		});
	}

	@GameTest(environment = "randywinterclassic26-test:alone_phoenix_saves_once_then_recharges", maxTicks = 60)
	public void phoenixSavesOnceThenRecharges(GameTestHelper helper) {
		ServerPlayer player = TestSupport.survivalPlayer(helper);
		TestSupport.equip(player, ModItems.PHOENIX_CHARM);
		helper.runAfterDelay(2, () -> {
			player.hurtServer(helper.getLevel(), player.damageSources().generic(), 1000.0F);
			helper.assertTrue(player.isAlive() && player.getHealth() > 0, "Phoenix Charm saved the player");
			helper.assertTrue(Charm.isWearing(player, ModItems.PHOENIX_CHARM), "the Phoenix Charm isn't used up");
			// Past vanilla's half-second damage cooldown, still far inside the 10 minute recharge.
			helper.runAfterDelay(25, () -> {
				player.hurtServer(helper.getLevel(), player.damageSources().generic(), 1000.0F);
				helper.assertTrue(player.isDeadOrDying(), "second fatal hit while recharging kills");
				TestSupport.remove(player);
				helper.succeed();
			});
		});
	}

	@GameTest(environment = "randywinterclassic26-test:isolated", maxTicks = 40)
	public void phoenixDoesNotBlockKill(GameTestHelper helper) {
		ServerPlayer player = TestSupport.survivalPlayer(helper);
		TestSupport.equip(player, ModItems.PHOENIX_CHARM);
		helper.runAfterDelay(2, () -> {
			player.hurtServer(helper.getLevel(), player.damageSources().genericKill(), Float.MAX_VALUE);
			helper.assertTrue(player.isDeadOrDying(), "/kill bypasses the Phoenix Charm");
			TestSupport.remove(player);
			helper.succeed();
		});
	}

	@GameTest(maxTicks = 100)
	public void superHealthRegenerates(GameTestHelper helper) {
		ServerPlayer player = TestSupport.survivalPlayer(helper);
		TestSupport.equip(player, ModItems.SUPER_HEALTH_CHARM);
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
	public void charmsAreKeptOnDeath(GameTestHelper helper) {
		ServerPlayer player = TestSupport.survivalPlayer(helper);
		TestSupport.equip(player, ModItems.STRENGTH_CHARM, ModItems.MAGNET_CHARM);
		Charm.learn(player, ModItems.GILL_CHARM);
		player.hurtServer(helper.getLevel(), player.damageSources().genericKill(), Float.MAX_VALUE);
		helper.runAfterDelay(2, () -> {
			helper.assertTrue(helper.getEntities(net.minecraft.world.entity.EntityTypes.ITEM).isEmpty(), "charms never drop as items");
			// Respawning makes a new player entity: everything must carry over.
			ServerPlayer respawned = helper.getLevel().getServer().getPlayerList().respawn(player, false, net.minecraft.world.entity.Entity.RemovalReason.KILLED);
			helper.assertTrue(Charm.isWearing(respawned, ModItems.STRENGTH_CHARM) && Charm.isWearing(respawned, ModItems.MAGNET_CHARM),
					"equipped charms survive respawning");
			helper.assertTrue(Charm.owns(respawned, ModItems.GILL_CHARM), "the collection survives respawning");
			helper.assertValueEqual(Charm.capacity(respawned), Charm.NOTCHES, "unlocked notches survive respawning");
			TestSupport.remove(respawned);
			helper.succeed();
		});
	}

	@GameTest(environment = "randywinterclassic26-test:alone_phoenix_rises_at_full_strength_and_burns", maxTicks = 40)
	public void phoenixRisesAtFullStrengthAndBurns(GameTestHelper helper) {
		TestSupport.floor(helper);
		ServerPlayer player = TestSupport.survivalPlayer(helper);
		TestSupport.equip(player, ModItems.PHOENIX_CHARM);
		var husk = helper.spawn(net.minecraft.world.entity.EntityTypes.HUSK, new net.minecraft.world.phys.Vec3(5.5, 1, 1.5));
		husk.setNoAi(true);
		husk.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.ARMOR).setBaseValue(0.0);
		helper.runAfterDelay(2, () -> {
			helper.assertValueEqual(husk.getHealth(), husk.getMaxHealth(), "husk health before the rebirth (control)");
			player.hurtServer(helper.getLevel(), player.damageSources().generic(), 1000.0F);
			helper.assertValueEqual(player.getHealth(), player.getMaxHealth(), "health after rebirth");
			helper.assertTrue(player.hasEffect(net.minecraft.world.effect.MobEffects.STRENGTH)
					&& player.hasEffect(net.minecraft.world.effect.MobEffects.SPEED), "Strength and Speed after rebirth");
			helper.assertValueEqual(husk.getMaxHealth() - husk.getHealth(), 12.0F, "burst damage");
			helper.assertValueEqual(org.roview.randywinterclassic26.power.PhoenixPower.remainingTicks(player), 20 * 60 * 5, "recharge");
			TestSupport.remove(player);
			helper.succeed();
		});
	}
}
