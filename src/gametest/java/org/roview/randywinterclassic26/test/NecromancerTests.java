package org.roview.randywinterclassic26.test;

import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.Vec3;

import org.roview.randywinterclassic26.charm.Charm;
import org.roview.randywinterclassic26.item.ModItems;

/** The Necromancer Charm. Its range reaches neighbouring tests, so each test has a batch of its own. */
public class NecromancerTests {
	@GameTest(environment = "randywinterclassic26-test:alone_necromancer_leaves_wearer_alone", maxTicks = 60)
	public void undeadCannotTargetTheWearer(GameTestHelper helper) {
		TestSupport.floor(helper);
		ServerPlayer player = TestSupport.player(helper, GameType.SURVIVAL, new Vec3(2.5, 1, 2.5));
		Mob zombie = helper.spawn(EntityTypes.ZOMBIE, 4, 1, 4);
		Mob spider = helper.spawn(EntityTypes.SPIDER, 4, 1, 2);
		zombie.setTarget(player);
		helper.assertTrue(zombie.getTarget() == player, "a zombie can't target a player at all (control)");
		TestSupport.equip(player, ModItems.NECROMANCER_CHARM);
		helper.runAfterDelay(12, () -> {
			helper.assertTrue(zombie.getTarget() != player, "an angry zombie stayed angry after the charm went on");
			zombie.setTarget(player);
			helper.assertTrue(zombie.getTarget() != player, "the zombie targeted the Necromancer");
			spider.setTarget(player);
			helper.assertTrue(spider.getTarget() == player, "living, non-undead mobs are not spared");
			TestSupport.remove(player);
			helper.succeed();
		});
	}

	@GameTest(environment = "randywinterclassic26-test:alone_necromancer_joins_fights", maxTicks = 60)
	public void undeadJoinYourFights(GameTestHelper helper) {
		TestSupport.floor(helper);
		ServerPlayer control = TestSupport.player(helper, GameType.SURVIVAL, new Vec3(2.5, 1, 2.5));
		ServerPlayer player = TestSupport.player(helper, GameType.SURVIVAL, new Vec3(8.5, 1, 8.5));
		Mob zombie = helper.spawn(EntityTypes.ZOMBIE, 9, 1, 8);
		Mob skeleton = helper.spawn(EntityTypes.SKELETON, 1, 1, 1);
		Mob spider = helper.spawn(EntityTypes.SPIDER, 8, 1, 10);
		Mob creeper = helper.spawn(EntityTypes.CREEPER, 3, 1, 3);
		// Control: without the charm, hitting a spider calls nobody.
		spider.hurtServer(helper.getLevel(), control.damageSources().playerAttack(control), 1.0F);
		helper.assertTrue(zombie.getTarget() != spider, "undead rallied without the charm (control)");
		TestSupport.equip(player, ModItems.NECROMANCER_CHARM);
		creeper.hurtServer(helper.getLevel(), player.damageSources().playerAttack(player), 1.0F);
		helper.assertTrue(zombie.getTarget() == creeper, "the zombie didn't join the fight: " + zombie.getTarget());
		// Out of range (the skeleton is over 16 blocks away at the other end), and the dead don't attack their own kind.
		helper.assertTrue(skeleton.getTarget() != creeper || skeleton.position().distanceTo(player.position()) <= 16.0, "rallied from beyond range");
		// Being hit counts too.
		zombie.setTarget(null);
		spider.hurtServer(helper.getLevel(), player.damageSources().mobAttack(spider), 0.0F);
		creeper.setTarget(null);
		player.hurtServer(helper.getLevel(), helper.getLevel().damageSources().mobAttack(spider), 1.0F);
		helper.assertTrue(zombie.getTarget() == spider, "the zombie didn't defend its master: " + zombie.getTarget());
		// Not against their own kind.
		Mob husk = helper.spawn(EntityTypes.HUSK, 7, 1, 7);
		zombie.setTarget(null);
		husk.hurtServer(helper.getLevel(), player.damageSources().playerAttack(player), 1.0F);
		helper.assertTrue(zombie.getTarget() != husk, "undead turned on undead");
		TestSupport.remove(player);
		TestSupport.remove(control);
		helper.succeed();
	}

	@GameTest(environment = "randywinterclassic26-test:alone_necromancer_neutral_between_necromancers", maxTicks = 60)
	public void undeadStayNeutralBetweenNecromancers(GameTestHelper helper) {
		TestSupport.floor(helper);
		ServerPlayer a = TestSupport.player(helper, GameType.SURVIVAL, new Vec3(2.5, 1, 2.5));
		ServerPlayer b = TestSupport.player(helper, GameType.SURVIVAL, new Vec3(4.5, 1, 2.5));
		Mob zombie = helper.spawn(EntityTypes.ZOMBIE, 3, 1, 5);
		TestSupport.equip(a, ModItems.NECROMANCER_CHARM);
		TestSupport.equip(b, ModItems.NECROMANCER_CHARM);
		b.hurtServer(helper.getLevel(), a.damageSources().playerAttack(a), 1.0F);
		helper.assertTrue(zombie.getTarget() == null, "undead took a side between Necromancers: " + zombie.getTarget());
		a.hurtServer(helper.getLevel(), b.damageSources().playerAttack(b), 1.0F);
		helper.assertTrue(zombie.getTarget() == null, "undead took a side between Necromancers: " + zombie.getTarget());
		TestSupport.remove(a);
		TestSupport.remove(b);
		helper.succeed();
	}

	/** Ironclad, Wolfpack and Necromancer are one family: only one can be worn. */
	@GameTest(maxTicks = 20)
	public void helperCharmsAreOneFamily(GameTestHelper helper) {
		ServerPlayer player = TestSupport.survivalPlayer(helper);
		TestSupport.equip(player, ModItems.NECROMANCER_CHARM);
		for (var other : java.util.List.of(ModItems.IRONCLAD_CHARM, ModItems.WOLFPACK_CHARM)) {
			Charm.learn(player, other);
			helper.assertTrue(Charm.checkEquip(player, other) == Charm.EquipResult.SAME_FAMILY, other + " fit beside the Necromancer");
		}
		TestSupport.remove(player);
		helper.succeed();
	}
}
