package org.roview.randywinterclassic26.test;

import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.RespawnAnchorBlock;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.GameType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.core.Direction;
import net.minecraft.core.BlockPos;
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

	/** Beds and respawn anchors explode with no attacker: whoever set one off gets the credit. */
	private static void blowUp(Object block, String method, GameTestHelper helper, ServerPlayer player, BlockPos at) {
		BlockState state = helper.getLevel().getBlockState(at);
		BlockHitResult hit = new BlockHitResult(Vec3.atCenterOf(at), Direction.UP, at, false);
		try {
			Class<?>[] types = method.equals("destroyOnUse")
					? new Class<?>[] {BlockState.class, Level.class, BlockPos.class, Player.class}
					: new Class<?>[] {BlockState.class, Level.class, BlockPos.class, Player.class, BlockHitResult.class};
			Object[] args = types.length == 4 ? new Object[] {state, helper.getLevel(), at, player}
					: new Object[] {state, helper.getLevel(), at, player, hit};
			var use = block.getClass().getDeclaredMethod(method, types);
			use.setAccessible(true);
			use.invoke(block, args);
		} catch (ReflectiveOperationException e) {
			throw new AssertionError(e);
		}
	}

	private static void explosionCredit(GameTestHelper helper, boolean bed) {
		TestSupport.floor(helper);
		ServerPlayer player = TestSupport.player(helper, GameType.SURVIVAL, new Vec3(1.5, 1, 1.5));
		ServerPlayer bystander = TestSupport.player(helper, GameType.SURVIVAL, new Vec3(1.5, 1, 6.5));
		Mob warden = helper.spawnWithNoFreeWill(EntityTypes.WARDEN, new Vec3(4.5, 1, 4.5));
		BlockPos relative = new BlockPos(3, 1, 4);
		helper.setBlock(relative, bed ? Blocks.BED.red().defaultBlockState()
				: Blocks.RESPAWN_ANCHOR.defaultBlockState().setValue(RespawnAnchorBlock.CHARGE, 1));
		float before = warden.getHealth();
		BlockPos at = helper.absolutePos(relative);
		blowUp(helper.getLevel().getBlockState(at).getBlock(), bed ? "destroyOnUse" : "useWithoutItem", helper, player, at);
		helper.assertTrue(warden.getHealth() < before, "the explosion didn't hurt the warden");
		warden.kill(helper.getLevel());
		helper.runAfterDelay(30, () -> {
			helper.assertTrue(ShrimpFragments.has(player, ModItems.SHRIMP_FRAGMENT_LEGS), "no credit for the explosion");
			helper.assertTrue(!ShrimpFragments.has(bystander, ModItems.SHRIMP_FRAGMENT_LEGS), "a bystander got one");
			TestSupport.remove(player);
			TestSupport.remove(bystander);
			helper.succeed();
		});
	}

	@GameTest(environment = "randywinterclassic26-test:alone_boss_bed_damage_counts", maxTicks = 100)
	public void bedDamageCounts(GameTestHelper helper) {
		explosionCredit(helper, true);
	}

	@GameTest(environment = "randywinterclassic26-test:alone_boss_anchor_damage_counts", maxTicks = 100)
	public void respawnAnchorDamageCounts(GameTestHelper helper) {
		explosionCredit(helper, false);
	}
}
