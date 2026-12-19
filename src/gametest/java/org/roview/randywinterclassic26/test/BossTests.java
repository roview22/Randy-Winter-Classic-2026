package org.roview.randywinterclassic26.test;

import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.Item;
import net.minecraft.world.phys.Vec3;

import org.roview.randywinterclassic26.charm.Charm;
import org.roview.randywinterclassic26.charm.CharmAdvancements;
import org.roview.randywinterclassic26.charm.ShrimpFragments;
import org.roview.randywinterclassic26.item.ModItems;

/** Shrimp Fragments from bosses, and the charm advancements. */
public class BossTests {
	private static <T extends Mob> T boss(GameTestHelper helper, EntityType<T> type) {
		TestSupport.floor(helper);
		return helper.spawnWithNoFreeWill(type, new Vec3(4.5, 1, 4.5));
	}

	private static void hit(GameTestHelper helper, Mob boss, ServerPlayer player, float damage) {
		boss.damageCooldownTime = 0;
		boss.hurtServer(helper.getLevel(), player.damageSources().playerAttack(player), damage);
	}

	private static boolean done(ServerPlayer player, Identifier id) {
		var advancement = player.level().getServer().getAdvancements().get(id);
		if (advancement == null) {
			throw new AssertionError("no advancement " + id);
		}
		return player.getAdvancements().getOrStartProgress(advancement).isDone();
	}

	@GameTest(environment = "randywinterclassic26-test:alone_boss_each_boss_gives_its_fragment", maxTicks = 100)
	public void eachBossGivesItsFragment(GameTestHelper helper) {
		ServerPlayer player = TestSupport.survivalPlayer(helper);
		TestSupport.floor(helper);
		Mob wither = boss(helper, EntityTypes.WITHER);
		Mob warden = boss(helper, EntityTypes.WARDEN);
		Mob elder = boss(helper, EntityTypes.ELDER_GUARDIAN);
		Mob dragon = boss(helper, EntityTypes.ENDER_DRAGON);
		Mob husk = boss(helper, EntityTypes.HUSK);
		hit(helper, husk, player, 1000);
		// One blow each for three; the dragon doesn't die the usual way, so wound it and then kill it.
		wither.setHealth(1);
		hit(helper, wither, player, 1000);
		hit(helper, warden, player, 1000);
		hit(helper, elder, player, 1000);
		hit(helper, dragon, player, 20);
		dragon.kill(helper.getLevel());
		helper.runAfterDelay(30, () -> {
			for (Item fragment : ShrimpFragments.ALL) {
				helper.assertTrue(ShrimpFragments.has(player, fragment), "missing " + fragment);
			}
			helper.assertValueEqual(ShrimpFragments.of(player).size(), 4, "fragments");
			TestSupport.remove(player);
			helper.succeed();
		});
	}

	@GameTest(environment = "randywinterclassic26-test:alone_boss_everyone_who_damaged_it_gets_one", maxTicks = 100)
	public void everyoneWhoDamagedItGetsOne(GameTestHelper helper) {
		ServerPlayer first = TestSupport.survivalPlayer(helper);
		ServerPlayer second = TestSupport.survivalPlayer(helper);
		ServerPlayer bystander = TestSupport.survivalPlayer(helper);
		Mob warden = boss(helper, EntityTypes.WARDEN);
		hit(helper, warden, first, 5);
		hit(helper, warden, second, 1000);
		helper.runAfterDelay(30, () -> {
			helper.assertTrue(ShrimpFragments.has(first, ModItems.SHRIMP_FRAGMENT_LEGS), "the first hitter got nothing");
			helper.assertTrue(ShrimpFragments.has(second, ModItems.SHRIMP_FRAGMENT_LEGS), "the final blow got nothing");
			helper.assertValueEqual(ShrimpFragments.of(bystander).size(), 0, "a bystander's fragments");
			Mob again = boss(helper, EntityTypes.WARDEN);
			hit(helper, again, first, 1000);
			helper.runAfterDelay(30, () -> {
				helper.assertValueEqual(ShrimpFragments.of(first).size(), 1, "fragments after a second Warden");
				TestSupport.remove(first);
				TestSupport.remove(second);
				TestSupport.remove(bystander);
				helper.succeed();
			});
		});
	}

	@GameTest(environment = "randywinterclassic26-test:alone_boss_offline_damagers_are_owed", maxTicks = 100)
	public void offlineDamagersAreOwed(GameTestHelper helper) {
		ServerPlayer player = TestSupport.survivalPlayer(helper);
		Mob warden = boss(helper, EntityTypes.WARDEN);
		hit(helper, warden, player, 5);
		var id = player.getUUID();
		TestSupport.remove(player);
		warden.kill(helper.getLevel());
		helper.runAfterDelay(30, () -> {
			var owed = helper.getLevel().getServer().overworld().getAttachedOrElse(ShrimpFragments.OWED, java.util.Map.of());
			helper.assertTrue(owed.getOrDefault(id, java.util.List.of()).contains(ModItems.SHRIMP_FRAGMENT_LEGS), "nothing owed: " + owed);
			helper.succeed();
		});
	}

	@GameTest(environment = "randywinterclassic26-test:alone_boss_advancements_follow_the_collection", maxTicks = 100)
	public void advancementsFollowTheCollection(GameTestHelper helper) {
		ServerPlayer player = TestSupport.survivalPlayer(helper);
		Identifier magnet = CharmAdvancements.id(ModItems.MAGNET_CHARM);
		helper.assertFalse(done(player, magnet) || done(player, CharmAdvancements.FRAGMENT), "advancements before anything (control)");
		Charm.learn(player, ModItems.MAGNET_CHARM);
		helper.assertTrue(done(player, magnet), "no Magnet advancement");
		ShrimpFragments.grant(player, ModItems.SHRIMP_FRAGMENT_HEAD);
		helper.assertTrue(done(player, CharmAdvancements.FRAGMENT), "no fragment advancement");
		for (var charm : ModItems.CHARMS) {
			if (charm != ModItems.SHRIMP_CHARM) {
				Charm.learn(player, charm);
			}
		}
		helper.assertFalse(done(player, CharmAdvancements.ALL), "all charms, with one missing");
		Charm.learn(player, ModItems.SHRIMP_CHARM);
		helper.assertTrue(done(player, CharmAdvancements.ALL), "no advancement for every charm");
		TestSupport.remove(player);
		helper.succeed();
	}
}
