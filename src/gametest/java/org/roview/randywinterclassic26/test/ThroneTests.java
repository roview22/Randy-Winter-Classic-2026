package org.roview.randywinterclassic26.test;

import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;

import org.roview.randywinterclassic26.charm.Charm;
import org.roview.randywinterclassic26.charm.CharmMenu;
import org.roview.randywinterclassic26.charm.ShrimpFall;
import org.roview.randywinterclassic26.charm.ShrimpFragments;
import org.roview.randywinterclassic26.charm.ShrimpThrone;
import org.roview.randywinterclassic26.item.ModItems;

/**
 * The one Viltrumite. The rules are off for every other test (XaeroTestSetup); each of these runs alone, turns them on
 * and puts the server back afterwards.
 */
public class ThroneTests {
	private static void begin(GameTestHelper helper) {
		TestSupport.floor(helper);
		ShrimpThrone.setEnforced(true);
		ShrimpThrone.reset(helper.getLevel().getServer());
	}

	private static void end(GameTestHelper helper, ServerPlayer... players) {
		for (ServerPlayer player : players) {
			TestSupport.remove(player);
		}
		ShrimpThrone.reset(helper.getLevel().getServer());
		ShrimpThrone.setEnforced(false);
		helper.succeed();
	}

	private static ServerPlayer owner(GameTestHelper helper) {
		ServerPlayer player = TestSupport.survivalPlayer(helper);
		player.setAttached(Charm.UNLOCKED_NOTCHES, Charm.NOTCHES);
		ShrimpFragments.ALL.forEach(fragment -> ShrimpFragments.grant(player, fragment));
		Charm.learn(player, ModItems.SHRIMP_CHARM);
		return player;
	}

	private static int shrimpButton() {
		return CharmMenu.toggleButton(ModItems.CHARMS.indexOf(ModItems.SHRIMP_CHARM));
	}

	@GameTest(environment = "randywinterclassic26-test:alone_throne_only_one", maxTicks = 60)
	public void onlyOneViltrumiteAndItCannotBeTakenOff(GameTestHelper helper) {
		begin(helper);
		ServerPlayer first = owner(helper);
		ServerPlayer second = owner(helper);
		helper.runAfterDelay(3, () -> {
			helper.assertTrue(new CharmMenu(0, first.getInventory()).clickMenuButton(first, shrimpButton()), "first can't put it on");
			helper.assertValueEqual(Charm.checkEquip(second, ModItems.SHRIMP_CHARM), Charm.EquipResult.THRONE_TAKEN, "second");
			helper.assertFalse(new CharmMenu(0, second.getInventory()).clickMenuButton(second, shrimpButton()), "a second Viltrumite");
			helper.assertFalse(new CharmMenu(0, first.getInventory()).clickMenuButton(first, shrimpButton()), "took it off");
			helper.assertTrue(Charm.isWearing(first, ModItems.SHRIMP_CHARM), "still worn");
			// Pure charms still go on beside it.
			Charm.learn(first, ModItems.MAGNET_CHARM);
			Charm.purify(first, ModItems.MAGNET_CHARM);
			helper.assertTrue(Charm.equip(first, ModItems.MAGNET_CHARM) && Charm.toggle(first, ModItems.MAGNET_CHARM), "pure slot unusable");
			ServerPlayer again = TestSupport.rejoin(helper, first);
			helper.runAfterDelay(3, () -> {
				helper.assertTrue(Charm.isWearing(again, ModItems.SHRIMP_CHARM) && ShrimpThrone.bound(again), "lost on relog");
				// An admin taking the charms away frees it.
				Charm.forgetAll(again);
				helper.runAfterDelay(3, () -> {
					helper.assertTrue(Charm.equip(second, ModItems.SHRIMP_CHARM), "not freed by removing");
					end(helper, again, second);
				});
			});
		});
	}

	@GameTest(environment = "randywinterclassic26-test:alone_throne_release", maxTicks = 60)
	public void releasingAnOfflineViltrumiteTakesItOffWhenTheyReturn(GameTestHelper helper) {
		begin(helper);
		ServerPlayer first = owner(helper);
		ServerPlayer second = owner(helper);
		helper.runAfterDelay(3, () -> {
			helper.assertTrue(Charm.equip(first, ModItems.SHRIMP_CHARM), "first");
			ServerPlayer again = TestSupport.rejoin(helper, first,
					() -> helper.assertTrue(ShrimpThrone.release(helper.getLevel().getServer()), "nobody to release"));
			helper.runAfterDelay(3, () -> {
				helper.assertFalse(Charm.isWearing(again, ModItems.SHRIMP_CHARM), "still wearing it");
				helper.assertTrue(Charm.owns(again, ModItems.SHRIMP_CHARM), "they keep the charm");
				helper.assertTrue(Charm.equip(second, ModItems.SHRIMP_CHARM), "not free");
				end(helper, again, second);
			});
		});
	}

	@GameTest(environment = "randywinterclassic26-test:alone_throne_boss_bar", maxTicks = 80)
	public void othersNearbyGetABossBar(GameTestHelper helper) {
		begin(helper);
		ServerPlayer king = owner(helper);
		ServerPlayer watcher = TestSupport.survivalPlayer(helper);
		Vec3 at = Vec3.ZERO;
		helper.assertValueEqual(ShrimpThrone.arrow(at, 0.0F, new Vec3(0, 0, 10)), "\u2191", "ahead");
		helper.assertValueEqual(ShrimpThrone.arrow(at, 0.0F, new Vec3(-10, 0, 0)), "\u2192", "to the right");
		helper.assertValueEqual(ShrimpThrone.arrow(at, 0.0F, new Vec3(0, 0, -10)), "\u2193", "behind");
		helper.assertValueEqual(ShrimpThrone.arrow(at, 90.0F, new Vec3(0, 0, 10)), "\u2190", "turned");
		helper.runAfterDelay(10, () -> {
			helper.assertFalse(ShrimpThrone.sees(watcher), "a bar with no Viltrumite (control)");
			Charm.equip(king, ModItems.SHRIMP_CHARM);
			helper.runAfterDelay(10, () -> {
				helper.assertTrue(ShrimpThrone.sees(watcher), "no bar nearby");
				helper.assertFalse(ShrimpThrone.sees(king), "the Viltrumite sees their own");
				watcher.snapTo(king.getX() + 1100.0, king.getY(), king.getZ(), 0.0F, 0.0F);
				helper.runAfterDelay(10, () -> {
					helper.assertFalse(ShrimpThrone.sees(watcher), "a bar past 1000 blocks");
					watcher.snapTo(king.getX() + 900.0, king.getY(), king.getZ(), 0.0F, 0.0F);
					helper.runAfterDelay(10, () -> {
						helper.assertTrue(ShrimpThrone.sees(watcher), "no bar at 900 blocks");
						end(helper, king, watcher);
					});
				});
			});
		});
	}

	@GameTest(environment = "randywinterclassic26-test:alone_throne_death", maxTicks = 1800)
	public void fallingBreaksTheCharmAndMakesItPureForEveryoneElse(GameTestHelper helper) {
		begin(helper);
		var server = helper.getLevel().getServer();
		ServerPlayer king = owner(helper);
		ServerPlayer heir = owner(helper);
		king.getInventory().add(new ItemStack(Items.DIAMOND, 3));
		king.getInventory().setItem(net.minecraft.world.entity.player.Inventory.SLOT_OFFHAND, new ItemStack(Items.TOTEM_OF_UNDYING));
		helper.runAfterDelay(3, () -> {
			Charm.equip(king, ModItems.SHRIMP_CHARM);
			var pig = helper.spawnWithNoFreeWill(net.minecraft.world.entity.EntityTypes.PIG, new net.minecraft.core.BlockPos(4, 1, 4));
			// High in the air when the blow lands.
			Vec3 high = helper.absoluteVec(new Vec3(1.5, 6, 1.5));
			king.teleportTo(high.x, high.y, high.z);
			king.setHealth(1.0F);
			king.hurtServer(helper.getLevel(), helper.getLevel().damageSources().generic(), 1000.0F);
			helper.assertTrue(king.isAlive() && king.getHealth() > 1.0F, "the Viltrumite died");
			helper.assertValueEqual(king.getInventory().countItem(Items.DIAMOND), 3, "nothing dropped");
			helper.assertValueEqual(king.getOffhandItem().getItem(), Items.TOTEM_OF_UNDYING, "the totem was used");
			helper.assertTrue(king.hasEffect(net.minecraft.world.effect.MobEffects.SLOW_FALLING), "not drifting down");
			helper.assertTrue(ShrimpThrone.isPureEra(server), "not the Pure stage");
			helper.assertFalse(Charm.owns(king, ModItems.SHRIMP_CHARM), "kept the charm");
			helper.assertTrue(ShrimpFragments.of(king).isEmpty(), "kept fragments");
			helper.assertValueEqual(ShrimpFall.running(), 1, "the show");
			helper.assertTrue(ShrimpThrone.immune(king), "not immune");
			helper.runAfterDelay(ShrimpFall.LIFT_AT + 20, () -> {
				helper.assertTrue(pig.hasEffect(net.minecraft.world.effect.MobEffects.LEVITATION), "the pig doesn't float");
				helper.assertFalse(king.hasEffect(net.minecraft.world.effect.MobEffects.LEVITATION), "the fallen floats too");
				helper.assertFalse(pig.hurtServer(helper.getLevel(), helper.getLevel().damageSources().fall(), 3.0F), "a fall hurts the lifted");
				helper.assertFalse(king.hurtServer(helper.getLevel(), helper.getLevel().damageSources().generic(), 5.0F), "hurt while immune");
				helper.assertTrue(Charm.isPure(heir, ModItems.SHRIMP_CHARM), "the other's charm isn't Pure");
				helper.assertValueEqual(ShrimpFragments.of(heir).size(), 4, "the other keeps fragments");
				heir.setAttached(Charm.UNLOCKED_NOTCHES, 1);
				helper.assertTrue(Charm.equip(heir, ModItems.SHRIMP_CHARM), "Pure Shrimp needs no notches");
				helper.assertValueEqual(Charm.usedNotches(heir), 0, "notches used");
				helper.assertTrue(Charm.toggle(heir, ModItems.SHRIMP_CHARM) && Charm.toggle(heir, ModItems.SHRIMP_CHARM), "can't take it off and on");
				// The one who fell can earn it again, Pure, beside everyone else.
				ShrimpFragments.ALL.forEach(fragment -> ShrimpFragments.grant(king, fragment));
				Charm.learn(king, ModItems.SHRIMP_CHARM);
				helper.runAfterDelay(3, () -> {
					helper.assertValueEqual(heir.getMaxHealth(), 20.0F, "a Pure Viltrumite's health");
					helper.assertValueEqual(heir.getAttributeValue(net.minecraft.world.entity.ai.attributes.Attributes.ARMOR), 0.0, "armor");
					helper.assertTrue(heir.getAttributeValue(net.minecraft.world.entity.ai.attributes.Attributes.ATTACK_DAMAGE) > 30.0, "strength");
					helper.assertFalse(org.roview.randywinterclassic26.power.ViltrumiteFlight.isMighty(heir), "mighty");
					helper.assertFalse(org.roview.randywinterclassic26.power.ResistancePower.isFireproof(heir), "fireproof");
					helper.assertFalse(org.roview.randywinterclassic26.power.ViltrumitePower.armorOff(heir), "armor off");
				});
				helper.runAfterDelay(ShrimpFall.END + ShrimpThrone.IMMUNE_TICKS, () -> {
					helper.assertFalse(pig.hasEffect(net.minecraft.world.effect.MobEffects.LEVITATION), "the pig still floats");
					helper.assertValueEqual(ShrimpFall.running(), 0, "the show never ended");
					helper.assertTrue(king.hurtServer(helper.getLevel(), helper.getLevel().damageSources().generic(), 1.0F), "immune for ever");
					helper.assertTrue(Charm.equip(king, ModItems.SHRIMP_CHARM), "two Pure wearers");
					ShrimpThrone.reset(server);
					helper.runAfterDelay(3, () -> {
						helper.assertFalse(Charm.isPure(heir, ModItems.SHRIMP_CHARM), "still Pure after a reset");
						helper.assertFalse(Charm.isWearing(heir, ModItems.SHRIMP_CHARM), "still worn after a reset");
						helper.assertTrue(Charm.owns(heir, ModItems.SHRIMP_CHARM), "charm kept");
						end(helper, king, heir);
					});
				});
			});
		});
	}

	@GameTest(environment = "randywinterclassic26-test:alone_throne_preview_as", maxTicks = 80)
	public void previewingAsTheViltrumiteDriftsDownInstead(GameTestHelper helper) {
		begin(helper);
		ServerPlayer king = owner(helper);
		helper.runAfterDelay(3, () -> {
			double ground = king.getY();
			ShrimpFall.preview(king, true);
			helper.assertTrue(king.getY() > ground + 2, "not raised: " + (king.getY() - ground));
			helper.runAfterDelay(ShrimpFall.LIFT_AT + 10, () -> {
				helper.assertFalse(king.hasEffect(net.minecraft.world.effect.MobEffects.LEVITATION), "floats like a bystander");
				helper.assertTrue(king.hasEffect(net.minecraft.world.effect.MobEffects.SLOW_FALLING), "not drifting");
				end(helper, king);
			});
		});
	}

	@GameTest(environment = "randywinterclassic26-test:alone_throne_recipe", maxTicks = 40)
	public void thePureShrimpNeedsOnlyTheFragments(GameTestHelper helper) {
		begin(helper);
		var server = helper.getLevel().getServer();
		var recipe = org.roview.randywinterclassic26.recipe.CharmRecipe.forCharm(server, ModItems.SHRIMP_CHARM).orElseThrow();
		ServerPlayer king = owner(helper);
		ServerPlayer other = TestSupport.survivalPlayer(helper);
		helper.runAfterDelay(3, () -> {
			ShrimpFragments.ALL.forEach(fragment -> ShrimpFragments.grant(other, fragment));
			helper.assertFalse(recipe.canCraft(other), "craftable without the other charms (control)");
			Charm.equip(king, ModItems.SHRIMP_CHARM);
			king.kill(helper.getLevel());
			helper.assertTrue(recipe.craft(other), "the Pure Shrimp wants more than fragments");
			end(helper, king, other);
		});
	}

	@GameTest(environment = "randywinterclassic26-test:alone_throne_preview", maxTicks = 900)
	public void thePreviewChangesNothing(GameTestHelper helper) {
		begin(helper);
		var server = helper.getLevel().getServer();
		ServerPlayer king = owner(helper);
		helper.runAfterDelay(3, () -> {
			Charm.equip(king, ModItems.SHRIMP_CHARM);
			ShrimpFall.preview(king, false);
			helper.runAfterDelay(ShrimpFall.LIFT_AT + 10, () -> helper.assertTrue(
					king.hasEffect(net.minecraft.world.effect.MobEffects.LEVITATION), "whoever previews doesn't float"));
			helper.runAfterDelay(ShrimpFall.END + 5, () -> {
				helper.assertValueEqual(ShrimpFall.running(), 0, "still running");
				helper.assertTrue(Charm.isWearing(king, ModItems.SHRIMP_CHARM) && ShrimpFragments.of(king).size() == 4, "lost something");
				helper.assertFalse(ShrimpThrone.isPureEra(server), "changed the stage");
				helper.assertFalse(ShrimpThrone.immune(king), "made immune");
				end(helper, king);
			});
		});
	}

	@GameTest(environment = "randywinterclassic26-test:alone_throne_command", maxTicks = 40)
	public void charmsCanBeAddedAndRemovedOneAtATime(GameTestHelper helper) {
		ServerPlayer player = TestSupport.survivalPlayer(helper);
		var server = helper.getLevel().getServer();
		var commands = server.getCommands();
		var console = server.createCommandSourceStack();
		// Every fake player shares a name, so look at whoever the command reaches, starting from nothing.
		String name = player.getScoreboardName();
		Charm.forgetAll(player);
		commands.performPrefixedCommand(player.createCommandSourceStack(), "charms add magnet");
		helper.assertValueEqual(Charm.collection(player).size(), 0, "without permission (control)");
		ServerPlayer reached = server.getPlayerList().getPlayerByName(name);
		Charm.forgetAll(reached);
		commands.performPrefixedCommand(console, "charms add magnet " + name);
		commands.performPrefixedCommand(console, "charms add one_shot " + name);
		helper.assertValueEqual(Charm.collection(reached), java.util.List.of(ModItems.MAGNET_CHARM, ModItems.HEARTBEAM_CHARM), "added");
		commands.performPrefixedCommand(console, "charms remove magnet " + name);
		helper.assertValueEqual(Charm.collection(reached), java.util.List.of(ModItems.HEARTBEAM_CHARM), "removed one");
		commands.performPrefixedCommand(console, "charms remove all " + name);
		helper.assertTrue(Charm.collection(reached).isEmpty(), "removed all");
		TestSupport.remove(player);
		helper.succeed();
	}
}
