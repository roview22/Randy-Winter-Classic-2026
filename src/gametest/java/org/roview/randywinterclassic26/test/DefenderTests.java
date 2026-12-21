package org.roview.randywinterclassic26.test;

import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.animal.wolf.Wolf;
import net.minecraft.world.phys.AABB;

import org.roview.randywinterclassic26.item.ModItems;
import org.roview.randywinterclassic26.power.Cooldowns;
import org.roview.randywinterclassic26.power.DefenderPower;

/** The Ironclad and Wolfpack Charms. */
public class DefenderTests {
	private static void hit(GameTestHelper helper, ServerPlayer player, float amount) {
		player.setInvulnerableTime(0);
		player.hurtServer(helper.getLevel(), player.damageSources().generic(), amount);
	}

	@GameTest(maxTicks = 80)
	public void ironcladSendsAGolemOncePerCooldown(GameTestHelper helper) {
		TestSupport.floor(helper);
		ServerPlayer player = TestSupport.survivalPlayer(helper);
		helper.runAfterDelay(3, () -> {
			DefenderPower.hurt(player, 2.0F, null);
			helper.assertTrue(DefenderPower.golem(player) == null, "a golem without the charm (control)");
			TestSupport.equip(player, ModItems.IRONCLAD_CHARM);
			hit(helper, player, 2.0F);
			var golem = DefenderPower.golem(player);
			helper.assertTrue(golem != null && golem.isAlive(), "no golem when hurt");
			helper.assertTrue(((net.minecraft.world.entity.animal.golem.IronGolem) golem).isPlayerCreated(), "a hostile golem");
			helper.assertTrue(Cooldowns.remainingTicks(player, Cooldowns.IRONCLAD) > DefenderPower.IRONCLAD_COOLDOWN_TICKS - 5, "no cooldown");
			DefenderPower.hurt(player, 2.0F, null);
			helper.assertTrue(DefenderPower.golem(player) == golem, "a second golem during the cooldown");
			// A dead golem leaves nothing behind.
			golem.kill(helper.getLevel());
			helper.runAfterDelay(3, () -> {
				helper.assertTrue(golem.isRemoved(), "the golem stayed");
				helper.assertTrue(helper.getLevel().getEntitiesOfClass(ItemEntity.class, new AABB(helper.absolutePos(new net.minecraft.core.BlockPos(0, 0, 0))).inflate(10)).isEmpty(), "the golem dropped something");
				// Off with the charm: nothing left; a new golem needs the cooldown to pass.
				player.removeAttached(Cooldowns.IRONCLAD);
				DefenderPower.hurt(player, 2.0F, null);
				var again = DefenderPower.golem(player);
				helper.assertTrue(again != null, "no golem after the cooldown");
				TestSupport.unequipAll(player);
				helper.runAfterDelay(3, () -> {
					helper.assertTrue(again.isRemoved(), "the golem stayed with no charm");
					TestSupport.remove(player);
					helper.succeed();
				});
			});
		});
	}

	@GameTest(maxTicks = 120)
	public void wolfpackSendsAWolfPerHeartUpToThirty(GameTestHelper helper) {
		TestSupport.floor(helper);
		ServerPlayer player = TestSupport.survivalPlayer(helper);
		helper.runAfterDelay(3, () -> {
			DefenderPower.hurt(player, 6.0F, null);
			helper.assertValueEqual(DefenderPower.wolves(player), 0, "wolves without the charm (control)");
			TestSupport.equip(player, ModItems.WOLFPACK_CHARM);
			player.setHealth(player.getMaxHealth());
			hit(helper, player, 6.0F);
			helper.assertValueEqual(DefenderPower.wolves(player), 3, "three hearts, three wolves");
			var wolves = helper.getLevel().getEntitiesOfClass(Wolf.class, player.getBoundingBox().inflate(10));
			helper.assertValueEqual(wolves.size(), 3, "wolves in the world");
			helper.assertTrue(wolves.stream().allMatch(w -> w.isTame() && player.getUUID().equals(w.getOwnerReference() == null ? null : w.getOwnerReference().getUUID())), "not tame to the player");
			// A huge blow, then another: never above 30.
			player.setHealth(player.getMaxHealth());
			DefenderPower.hurt(player, 100.0F, null);
			helper.assertValueEqual(DefenderPower.wolves(player), 30, "wolf cap");
			DefenderPower.hurt(player, 20.0F, null);
			helper.assertValueEqual(DefenderPower.wolves(player), 30, "wolf cap after another hit");
			helper.assertValueEqual(DefenderPower.WOLF_LIFETIME_TICKS, 600, "wolf lifetime in ticks (30 seconds)");
			// A mixed pack: 30 wolves are not all one breed.
			var pack = helper.getLevel().getEntitiesOfClass(Wolf.class, player.getBoundingBox().inflate(20));
			long breeds = pack.stream().map(w -> w.get(net.minecraft.core.component.DataComponents.WOLF_VARIANT)).distinct().count();
			helper.assertTrue(breeds >= 3, "only " + breeds + " breeds among " + pack.size() + " wolves");
			// Time's up.
			DefenderPower.expireWolves(player);
			helper.runAfterDelay(3, () -> {
				helper.assertValueEqual(DefenderPower.wolves(player), 0, "wolves after their time ran out");
				helper.assertTrue(helper.getLevel().getEntitiesOfClass(Wolf.class, player.getBoundingBox().inflate(20)).isEmpty(), "wolves left in the world");
				TestSupport.remove(player);
				helper.succeed();
			});
		});
	}

	@GameTest(maxTicks = 80)
	public void wolvesGoWhenTheirOwnerDies(GameTestHelper helper) {
		TestSupport.floor(helper);
		ServerPlayer player = TestSupport.survivalPlayer(helper);
		helper.runAfterDelay(3, () -> {
			TestSupport.equip(player, ModItems.WOLFPACK_CHARM);
			hit(helper, player, 4.0F);
			helper.assertValueEqual(DefenderPower.wolves(player), 2, "wolves");
			player.kill(helper.getLevel());
			helper.runAfterDelay(3, () -> {
				helper.assertValueEqual(DefenderPower.wolves(player), 0, "wolves after their owner died");
				helper.assertTrue(helper.getLevel().getEntitiesOfClass(Wolf.class, new AABB(helper.absolutePos(new net.minecraft.core.BlockPos(0, 0, 0))).inflate(10)).isEmpty(), "wolves left in the world");
				TestSupport.remove(player);
				helper.succeed();
			});
		});
	}
}
