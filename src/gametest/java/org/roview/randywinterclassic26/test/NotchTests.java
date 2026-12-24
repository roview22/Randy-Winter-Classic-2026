package org.roview.randywinterclassic26.test;

import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.Vec3;

import org.roview.randywinterclassic26.charm.Charm;
import org.roview.randywinterclassic26.charm.CharmMenu;
import org.roview.randywinterclassic26.item.ModItems;

/** Notch budget, unlocking, the one-per-family rule and the Charms menu buttons. */
public class NotchTests {
	// Alone: the command names a player, and every fake player is called the same.
	@GameTest(environment = "randywinterclassic26-test:alone_notch_command", maxTicks = 20)
	public void unlockAllCommandNeedsPermission(GameTestHelper helper) {
		ServerPlayer player = TestSupport.survivalPlayer(helper);
		var server = helper.getLevel().getServer();
		server.getCommands().performPrefixedCommand(player.createCommandSourceStack(), "charms add all");
		helper.assertValueEqual(Charm.collection(player).size(), 0, "collection without permission (control)");
		server.getCommands().performPrefixedCommand(server.createCommandSourceStack(), "charms add all " + player.getScoreboardName());
		// Every fake player shares a name, so look at whoever the command reached.
		ServerPlayer reached = server.getPlayerList().getPlayerByName(player.getScoreboardName());
		helper.assertValueEqual(Charm.collection(reached).size(), ModItems.CHARMS.size(), "charms unlocked");
		helper.assertValueEqual(Charm.capacity(reached), Charm.NOTCHES, "notches unlocked");
		for (var charm : ModItems.PURE_FLOWERS.keySet()) {
			helper.assertTrue(Charm.isPure(reached, charm), "pure " + charm);
		}
		TestSupport.remove(player);
		helper.succeed();
	}

	@GameTest
	public void startsWithOneNotch(GameTestHelper helper) {
		ServerPlayer player = TestSupport.survivalPlayer(helper);
		Charm.learn(player, ModItems.GROWTH_CHARM);
		Charm.learn(player, ModItems.BASIC_STRENGTH_CHARM);
		helper.assertValueEqual(Charm.capacity(player), 1, "starting notches");
		helper.assertTrue(Charm.canEquip(player, ModItems.GROWTH_CHARM), "a Common (1 notch) charm fits");
		helper.assertValueEqual(Charm.checkEquip(player, ModItems.BASIC_STRENGTH_CHARM), Charm.EquipResult.NO_NOTCHES, "Uncommon (2 notches)");
		helper.assertValueEqual(Charm.checkEquip(player, Items.DIAMOND), Charm.EquipResult.NOT_OWNED, "non-charms");
		TestSupport.remove(player);
		helper.succeed();
	}

	@GameTest
	public void onlyOwnedCharmsCanBeEquipped(GameTestHelper helper) {
		ServerPlayer player = TestSupport.survivalPlayer(helper);
		helper.assertValueEqual(Charm.checkEquip(player, ModItems.GROWTH_CHARM), Charm.EquipResult.NOT_OWNED, "before crafting it");
		helper.assertFalse(Charm.equip(player, ModItems.GROWTH_CHARM), "equip refused");
		helper.assertTrue(Charm.learn(player, ModItems.GROWTH_CHARM), "learned");
		helper.assertFalse(Charm.learn(player, ModItems.GROWTH_CHARM), "can't learn a charm twice");
		helper.assertTrue(Charm.equip(player, ModItems.GROWTH_CHARM), "equipped once owned");
		helper.assertValueEqual(Charm.checkEquip(player, ModItems.GROWTH_CHARM), Charm.EquipResult.ALREADY_EQUIPPED, "equipping twice");
		TestSupport.remove(player);
		helper.succeed();
	}

	@GameTest
	public void unlockSpendsTheRightItem(GameTestHelper helper) {
		ServerPlayer player = TestSupport.survivalPlayer(helper);
		helper.assertFalse(Charm.tryUnlockNotch(player, Items.DIAMOND), "can't unlock without a diamond");
		player.getInventory().add(new ItemStack(Items.DIAMOND, 2));
		helper.assertFalse(Charm.tryUnlockNotch(player, Items.ECHO_SHARD), "an echo shard you don't have");
		helper.assertFalse(Charm.tryUnlockNotch(player, Items.DIRT), "dirt unlocks nothing");
		helper.assertTrue(Charm.tryUnlockNotch(player, Items.DIAMOND), "unlock with a diamond");
		helper.assertValueEqual(Charm.capacity(player), 2, "notches after one unlock");
		helper.assertValueEqual(player.getInventory().countItem(Items.DIAMOND), 1, "diamonds left");
		helper.assertFalse(Charm.tryUnlockNotch(player, Items.DIAMOND), "a diamond only works once");
		helper.assertValueEqual(player.getInventory().countItem(Items.DIAMOND), 1, "the second diamond is kept");
		TestSupport.remove(player);
		helper.succeed();
	}

	@GameTest
	public void notchesUnlockInAnyOrder(GameTestHelper helper) {
		ServerPlayer player = TestSupport.survivalPlayer(helper);
		java.util.List<net.minecraft.world.item.Item> backwards = new java.util.ArrayList<>(Charm.UNLOCK_COSTS).reversed();
		int notches = 1;
		for (var item : backwards) {
			player.getInventory().add(new ItemStack(item));
			helper.assertTrue(Charm.tryUnlockNotch(player, item), "unlocking with " + item);
			helper.assertValueEqual(Charm.capacity(player), ++notches, "notches");
			helper.assertValueEqual(player.getInventory().countItem(item), 0, "it was spent");
		}
		helper.assertTrue(Charm.remainingNotchItems(player).isEmpty(), "nothing left to unlock");
		TestSupport.remove(player);
		helper.succeed();
	}

	@GameTest
	public void spentNotchItemsSurviveARelog(GameTestHelper helper) {
		ServerPlayer player = TestSupport.survivalPlayer(helper);
		player.getInventory().add(new ItemStack(Items.ECHO_SHARD));
		helper.assertTrue(Charm.tryUnlockNotch(player, Items.ECHO_SHARD), "unlock out of order");
		ServerPlayer again = TestSupport.rejoin(helper, player);
		helper.assertValueEqual(Charm.spentNotchItems(again), java.util.List.of(Items.ECHO_SHARD), "spent items after a relog");
		TestSupport.remove(again);
		helper.succeed();
	}

	@GameTest
	public void oldSavesCountAsTheOldOrder(GameTestHelper helper) {
		ServerPlayer player = TestSupport.survivalPlayer(helper);
		// Three notches from before the items were recorded: the diamond and nautilus shell were used.
		player.setAttached(Charm.UNLOCKED_NOTCHES, 3);
		helper.assertValueEqual(Charm.spentNotchItems(player), java.util.List.of(Items.DIAMOND, Items.NAUTILUS_SHELL), "inferred");
		player.getInventory().add(new ItemStack(Items.ECHO_SHARD));
		helper.assertTrue(Charm.tryUnlockNotch(player, Items.ECHO_SHARD), "a fourth, out of order");
		helper.assertValueEqual(Charm.spentNotchItems(player), java.util.List.of(Items.DIAMOND, Items.NAUTILUS_SHELL, Items.ECHO_SHARD), "recorded");
		TestSupport.remove(player);
		helper.succeed();
	}

	@GameTest
	public void unlocksStopAtNine(GameTestHelper helper) {
		ServerPlayer player = TestSupport.player(helper, GameType.CREATIVE, new Vec3(1.5, 1, 1.5));
		for (int round = 0; round < 2; round++) {
			Charm.UNLOCK_COSTS.forEach(item -> Charm.tryUnlockNotch(player, item));
		}
		helper.assertValueEqual(Charm.capacity(player), Charm.NOTCHES, "notches after unlocking everything (free in creative)");
		helper.assertTrue(Charm.remainingNotchItems(player).isEmpty(), "nothing left to unlock");
		TestSupport.remove(player);
		helper.succeed();
	}

	@GameTest
	public void oneCharmPerFamily(GameTestHelper helper) {
		ServerPlayer player = TestSupport.survivalPlayer(helper);
		TestSupport.equip(player, ModItems.BASIC_STRENGTH_CHARM);
		Charm.learn(player, ModItems.SUPER_STRENGTH_CHARM);
		Charm.learn(player, ModItems.BASIC_HEALTH_CHARM);
		helper.assertValueEqual(Charm.checkEquip(player, ModItems.SUPER_STRENGTH_CHARM), Charm.EquipResult.SAME_FAMILY, "Super Strength next to Basic Strength");
		helper.assertTrue(Charm.canEquip(player, ModItems.BASIC_HEALTH_CHARM), "a different family");
		Charm.unequip(player, ModItems.BASIC_STRENGTH_CHARM);
		helper.assertTrue(Charm.canEquip(player, ModItems.SUPER_STRENGTH_CHARM), "swap once Basic Strength is off");
		TestSupport.remove(player);
		helper.succeed();
	}

	@GameTest
	public void hearthAndSatietyAreOneFamily(GameTestHelper helper) {
		ServerPlayer player = TestSupport.survivalPlayer(helper);
		TestSupport.equip(player, ModItems.HEARTH_CHARM);
		Charm.learn(player, ModItems.SATIETY_CHARM);
		helper.assertValueEqual(Charm.cost(ModItems.SATIETY_CHARM), 3, "Satiety's notches");
		helper.assertValueEqual(Charm.checkEquip(player, ModItems.SATIETY_CHARM), Charm.EquipResult.SAME_FAMILY, "Satiety next to Hearth");
		helper.assertValueEqual(org.roview.randywinterclassic26.recipe.CharmRecipe.forCharm(helper.getLevel().getServer(), ModItems.SATIETY_CHARM)
				.orElseThrow().requires(), java.util.List.of(ModItems.HEARTH_CHARM), "what Satiety requires");
		TestSupport.remove(player);
		helper.succeed();
	}

	@GameTest
	public void budgetIsEnforcedWhenEquipping(GameTestHelper helper) {
		ServerPlayer player = TestSupport.survivalPlayer(helper);
		TestSupport.equip(player, ModItems.SUPER_MINING_CHARM, ModItems.SUPER_LUCK_CHARM);
		for (var charm : new net.minecraft.world.item.Item[] {ModItems.SHROUD_CHARM, ModItems.MAGNET_CHARM, ModItems.SHRIMP_CHARM}) {
			Charm.learn(player, charm);
		}
		helper.assertValueEqual(Charm.usedNotches(player), 8, "two Epics use 8 notches");
		helper.assertValueEqual(Charm.checkEquip(player, ModItems.SHROUD_CHARM), Charm.EquipResult.NO_NOTCHES, "a Rare in the last notch");
		helper.assertTrue(Charm.canEquip(player, ModItems.MAGNET_CHARM), "a Common fits in the last notch");
		helper.assertValueEqual(Charm.checkEquip(player, ModItems.SHRIMP_CHARM), Charm.EquipResult.NO_NOTCHES, "the Shrimp Charm needs all nine");
		TestSupport.unequipAll(player);
		helper.assertTrue(Charm.canEquip(player, ModItems.SHRIMP_CHARM), "the Shrimp Charm alone fits");
		TestSupport.remove(player);
		helper.succeed();
	}

	@GameTest
	public void superMapAndEndermanFitTogether(GameTestHelper helper) {
		ServerPlayer player = TestSupport.survivalPlayer(helper);
		TestSupport.equip(player, ModItems.ENDERMAN_CHARM, ModItems.SUPER_MAP_CHARM);
		helper.assertValueEqual(Charm.usedNotches(player), 9, "notches for Enderman and Super Map");
		helper.assertValueEqual(Charm.cost(ModItems.SUPER_LUCK_CHARM), 4, "another Epic is unchanged");
		TestSupport.remove(player);
		helper.succeed();
	}

	@GameTest
	public void nineCommonsFillEverySlot(GameTestHelper helper) {
		ServerPlayer player = TestSupport.survivalPlayer(helper);
		TestSupport.equip(player, ModItems.CHARMS.subList(0, 9).toArray(net.minecraft.world.item.Item[]::new));
		Charm.learn(player, ModItems.CHARMS.get(9));
		helper.assertValueEqual(Charm.equipped(player).size(), 9, "charms equipped");
		helper.assertFalse(Charm.canEquip(player, ModItems.CHARMS.get(9)), "a tenth charm");
		TestSupport.remove(player);
		helper.succeed();
	}

	@GameTest(maxTicks = 40)
	public void overBudgetCharmsComeOffButStayInTheCollection(GameTestHelper helper) {
		ServerPlayer player = TestSupport.survivalPlayer(helper);
		// Equipped behind the menu's back: a Rare with only one notch.
		Charm.learn(player, ModItems.SHROUD_CHARM);
		player.setAttached(Charm.EQUIPPED, java.util.List.of(ModItems.SHROUD_CHARM));
		// And a charm the player doesn't own.
		helper.runAfterDelay(3, () -> {
			helper.assertFalse(Charm.isWearing(player, ModItems.SHROUD_CHARM), "over-budget charm unequipped");
			helper.assertTrue(Charm.owns(player, ModItems.SHROUD_CHARM), "still in the collection");
			player.setAttached(Charm.EQUIPPED, java.util.List.of(ModItems.GROWTH_CHARM));
			// Polled, not timed: the framework can run a nested delayed step before the server tick that enforces the loadout.
			helper.succeedWhen(() -> {
				helper.assertFalse(Charm.isWearing(player, ModItems.GROWTH_CHARM), "a charm you don't own comes off");
				TestSupport.remove(player);
			});
		});
	}

	@GameTest
	public void menuButtonsToggleAndUnlock(GameTestHelper helper) {
		ServerPlayer player = TestSupport.survivalPlayer(helper);
		CharmMenu menu = new CharmMenu(0, player.getInventory());
		int growth = CharmMenu.toggleButton(ModItems.CHARMS.indexOf(ModItems.GROWTH_CHARM));
		helper.assertFalse(menu.clickMenuButton(player, growth), "can't equip an uncrafted charm from the menu");
		Charm.learn(player, ModItems.GROWTH_CHARM);
		helper.assertTrue(menu.clickMenuButton(player, growth), "click equips");
		helper.assertTrue(Charm.isWearing(player, ModItems.GROWTH_CHARM), "equipped");
		helper.assertTrue(menu.clickMenuButton(player, growth), "click again takes it off");
		helper.assertFalse(Charm.isWearing(player, ModItems.GROWTH_CHARM), "taken off");
		helper.assertFalse(menu.clickMenuButton(player, CharmMenu.toggleButton(9999)), "out-of-range button ignored");
		player.getInventory().add(new ItemStack(Items.DIAMOND));
		helper.assertTrue(menu.clickMenuButton(player, CharmMenu.UNLOCK_BUTTON), "unlock button");
		helper.assertValueEqual(Charm.capacity(player), 2, "notches");
		TestSupport.remove(player);
		helper.succeed();
	}

	/** What the player list is told: the charm total and the charm on the chest. */
	@GameTest
	public void playerListShowsTheTotalAndTheChestCharm(GameTestHelper helper) {
		ServerPlayer player = TestSupport.survivalPlayer(helper);
		var empty = org.roview.randywinterclassic26.charm.TabCharms.entry(player);
		helper.assertTrue(empty.charms() == 0 && empty.emblem().isEmpty(), "nothing yet (control): " + empty);
		TestSupport.equip(player, ModItems.GROWTH_CHARM, ModItems.SHROUD_CHARM);
		Charm.learn(player, ModItems.MAGNET_CHARM);
		var entry = org.roview.randywinterclassic26.charm.TabCharms.entry(player);
		helper.assertValueEqual(entry.charms(), 3, "total, worn or not");
		helper.assertValueEqual(entry.emblem(), java.util.Optional.of(ModItems.SHROUD_CHARM), "the rarest worn one");
		TestSupport.remove(player);
		helper.succeed();
	}

	@GameTest(maxTicks = 40)
	public void theShroudIsNotWornWithALegendaryOrMythicCharm(GameTestHelper helper) {
		ServerPlayer player = TestSupport.survivalPlayer(helper);
		player.setAttached(Charm.UNLOCKED_NOTCHES, Charm.NOTCHES);
		for (var charm : new net.minecraft.world.item.Item[] {ModItems.SHROUD_CHARM, ModItems.PHOENIX_CHARM, ModItems.REACH_CHARM, ModItems.SHRIMP_CHARM}) {
			Charm.learn(player, charm);
		}
		// An Epic is fine (control).
		helper.assertTrue(Charm.equip(player, ModItems.SHROUD_CHARM) && Charm.equip(player, ModItems.REACH_CHARM), "Shroud with an Epic");
		Charm.unequip(player, ModItems.REACH_CHARM);
		helper.assertValueEqual(Charm.checkEquip(player, ModItems.PHOENIX_CHARM), Charm.EquipResult.TOO_FAMOUS, "Legendary over Shroud");
		Charm.unequip(player, ModItems.SHROUD_CHARM);
		helper.assertTrue(Charm.equip(player, ModItems.PHOENIX_CHARM), "Phoenix");
		helper.assertValueEqual(Charm.checkEquip(player, ModItems.SHROUD_CHARM), Charm.EquipResult.TOO_FAMOUS, "Shroud over Legendary");
		// Pure makes no difference, on either side.
		Charm.purify(player, ModItems.SHROUD_CHARM);
		helper.assertValueEqual(Charm.checkEquip(player, ModItems.SHROUD_CHARM), Charm.EquipResult.TOO_FAMOUS, "Pure Shroud");
		Charm.unequip(player, ModItems.PHOENIX_CHARM);
		Charm.purify(player, ModItems.SHRIMP_CHARM);
		helper.assertTrue(Charm.equip(player, ModItems.SHRIMP_CHARM), "Pure Shrimp");
		helper.assertValueEqual(Charm.checkEquip(player, ModItems.SHROUD_CHARM), Charm.EquipResult.TOO_FAMOUS, "Shroud over Pure Shrimp");
		// A loadout saved before the rule loses the Shroud.
		player.setAttached(Charm.EQUIPPED, java.util.List.of(ModItems.SHROUD_CHARM, ModItems.PHOENIX_CHARM));
		helper.runAfterDelay(3, () -> {
			helper.assertFalse(Charm.isWearing(player, ModItems.SHROUD_CHARM), "Shroud kept");
			helper.assertTrue(Charm.isWearing(player, ModItems.PHOENIX_CHARM), "Phoenix kept");
			TestSupport.remove(player);
			helper.succeed();
		});
	}

}
