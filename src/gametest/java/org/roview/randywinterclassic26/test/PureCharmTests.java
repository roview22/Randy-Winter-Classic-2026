package org.roview.randywinterclassic26.test;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import org.roview.randywinterclassic26.charm.Charm;
import org.roview.randywinterclassic26.charm.CharmMenu;
import org.roview.randywinterclassic26.item.ModItems;
import org.roview.randywinterclassic26.recipe.CharmRecipe;

/** Pure charms: the same charm for 0 notches, worn in five extra slots, made with Dragon's Breath around a flower. */
public class PureCharmTests {
	private static void giveIngredients(ServerPlayer player, Item charm) {
		player.getInventory().add(new ItemStack(Items.DRAGON_BREATH, 8));
		player.getInventory().add(new ItemStack(ModItems.PURE_FLOWERS.get(charm)));
	}

	private static boolean purifyViaMenu(ServerPlayer player, Item charm) {
		return new CharmMenu(0, player.getInventory()).clickMenuButton(player, CharmMenu.purifyButton(ModItems.CHARMS.indexOf(charm)));
	}

	/** Own the charm, give its Pure ingredients and make it Pure through the menu. */
	private static void makePure(ServerPlayer player, Item charm) {
		Charm.learn(player, charm);
		giveIngredients(player, charm);
		if (!purifyViaMenu(player, charm)) {
			throw new IllegalStateException("couldn't purify " + charm);
		}
	}

	@GameTest
	public void exactlyTheTwentyOneQualifyingCharmsHaveADistinctFlowerRecipe(GameTestHelper helper) {
		List<Item> expected = List.of(ModItems.QUIVER_CHARM, ModItems.MAGNET_CHARM, ModItems.NIGHT_EYE_CHARM, ModItems.FEATHER_CHARM,
				ModItems.GILL_CHARM, ModItems.HEARTH_CHARM, ModItems.LANTERN_CHARM, ModItems.WISDOM_CHARM, ModItems.ANGLER_CHARM,
				ModItems.SPRINTER_CHARM, ModItems.ZOOM_CHARM, ModItems.REMEMBRANCE_CHARM, ModItems.HAT_CHARM, ModItems.BASIC_MAP_CHARM,
				ModItems.ENDER_CHEST_CHARM, ModItems.BASIC_SATCHEL_CHARM, ModItems.SHROUD_CHARM, ModItems.KEEPSAKE_CHARM,
				ModItems.SATIETY_CHARM, ModItems.SUPER_SATCHEL_CHARM, ModItems.SUPER_MAP_CHARM);
		helper.assertValueEqual(ModItems.PURE_FLOWERS.keySet(), Set.copyOf(expected), "qualifying charms");
		helper.assertValueEqual(new HashSet<>(ModItems.PURE_FLOWERS.values()).size(), 21, "every flower is different");
		var server = helper.getLevel().getServer();
		helper.assertValueEqual(CharmRecipe.allPure(server).size(), 21, "pure recipes");
		for (Item charm : expected) {
			CharmRecipe recipe = CharmRecipe.pureFor(server, charm).orElseThrow();
			List<Item> cells = recipe.shape().orElseThrow().ingredients().stream()
					.map(cell -> cell.orElseThrow().items().findFirst().orElseThrow().value()).toList();
			helper.assertValueEqual(cells.stream().filter(item -> item == Items.DRAGON_BREATH).count(), 8L, "dragon's breath around " + charm);
			helper.assertValueEqual(cells.get(4), ModItems.PURE_FLOWERS.get(charm), "the flower in the middle of " + charm);
			helper.assertTrue(recipe.requires().isEmpty(), "ownership is checked by canCraft, not a requirement");
		}
		helper.succeed();
	}

	@GameTest
	public void purifyingNeedsTheCharmAndTheItems(GameTestHelper helper) {
		ServerPlayer player = TestSupport.survivalPlayer(helper);
		giveIngredients(player, ModItems.GILL_CHARM);
		helper.assertFalse(purifyViaMenu(player, ModItems.GILL_CHARM), "not owned yet (control)");
		helper.assertValueEqual(player.getInventory().countItem(Items.DRAGON_BREATH), 8, "nothing taken");
		Charm.learn(player, ModItems.GILL_CHARM);
		player.getInventory().clearContent();
		helper.assertFalse(purifyViaMenu(player, ModItems.GILL_CHARM), "owned but no ingredients");
		player.getInventory().add(new ItemStack(Items.DRAGON_BREATH, 8));
		helper.assertFalse(purifyViaMenu(player, ModItems.GILL_CHARM), "missing the flower");
		player.getInventory().add(new ItemStack(Items.BLUE_ORCHID));
		helper.assertFalse(Charm.isPure(player, ModItems.GILL_CHARM), "not pure yet");
		helper.assertTrue(purifyViaMenu(player, ModItems.GILL_CHARM), "made pure");
		helper.assertTrue(Charm.isPure(player, ModItems.GILL_CHARM), "pure");
		helper.assertTrue(Charm.owns(player, ModItems.GILL_CHARM), "still owned");
		helper.assertValueEqual(Charm.collection(player).size(), 1, "no second charm in the collection");
		helper.assertValueEqual(player.getInventory().countItem(Items.DRAGON_BREATH), 0, "breath used");
		helper.assertValueEqual(player.getInventory().countItem(Items.BLUE_ORCHID), 0, "flower used");
		giveIngredients(player, ModItems.GILL_CHARM);
		helper.assertFalse(purifyViaMenu(player, ModItems.GILL_CHARM), "can only be made pure once");
		helper.assertValueEqual(player.getInventory().countItem(Items.DRAGON_BREATH), 8, "nothing taken the second time");
		TestSupport.remove(player);
		helper.succeed();
	}

	@GameTest
	public void charmsThatDontQualifyCannotBePure(GameTestHelper helper) {
		ServerPlayer player = TestSupport.survivalPlayer(helper);
		Charm.learn(player, ModItems.GROWTH_CHARM);
		Charm.learn(player, ModItems.BASIC_STRENGTH_CHARM);
		player.getInventory().add(new ItemStack(Items.DRAGON_BREATH, 64));
		player.getInventory().add(new ItemStack(Items.POPPY, 8));
		helper.assertFalse(purifyViaMenu(player, ModItems.GROWTH_CHARM), "Growth");
		helper.assertFalse(purifyViaMenu(player, ModItems.BASIC_STRENGTH_CHARM), "Basic Strength");
		helper.assertFalse(Charm.purify(player, ModItems.GROWTH_CHARM), "Charm.purify refuses it too");
		helper.assertFalse(new CharmMenu(0, player.getInventory()).clickMenuButton(player, CharmMenu.PURIFY_BUTTON + 5000), "a button out of range");
		helper.assertValueEqual(player.getInventory().countItem(Items.DRAGON_BREATH), 64, "nothing taken");
		TestSupport.remove(player);
		helper.succeed();
	}

	@GameTest
	public void aPureCharmCostsNoNotches(GameTestHelper helper) {
		ServerPlayer player = TestSupport.survivalPlayer(helper);
		Charm.learn(player, ModItems.GROWTH_CHARM);
		Charm.learn(player, ModItems.HAT_CHARM);
		helper.assertTrue(Charm.equip(player, ModItems.GROWTH_CHARM), "Growth takes the only notch");
		helper.assertValueEqual(Charm.checkEquip(player, ModItems.HAT_CHARM), Charm.EquipResult.NO_NOTCHES, "the ordinary Hat doesn't fit (control)");
		makePure(player, ModItems.HAT_CHARM);
		helper.assertValueEqual(Charm.cost(player, ModItems.HAT_CHARM), 0, "pure cost");
		helper.assertValueEqual(Charm.cost(ModItems.HAT_CHARM), 1, "the item itself is unchanged");
		helper.assertTrue(Charm.equip(player, ModItems.HAT_CHARM), "the pure Hat fits with no notch left");
		helper.assertValueEqual(Charm.usedNotches(player), 1, "only Growth uses a notch");
		helper.assertValueEqual(Charm.equippedPure(player), List.<Item>of(ModItems.HAT_CHARM), "worn in the pure row");
		helper.assertValueEqual(Charm.equippedNormal(player), List.<Item>of(ModItems.GROWTH_CHARM), "Growth in the ordinary row");
		TestSupport.remove(player);
		helper.succeed();
	}

	@GameTest
	public void fivePureSlotsAndNineOrdinaryOnesAreSeparate(GameTestHelper helper) {
		ServerPlayer player = TestSupport.survivalPlayer(helper);
		player.setAttached(Charm.UNLOCKED_NOTCHES, Charm.NOTCHES);
		List<Item> pure = List.of(ModItems.MAGNET_CHARM, ModItems.NIGHT_EYE_CHARM, ModItems.FEATHER_CHARM, ModItems.GILL_CHARM, ModItems.HAT_CHARM);
		List<Item> ordinary = List.of(ModItems.GROWTH_CHARM, ModItems.TOOTHBRUSH_CHARM, ModItems.QUIVER_CHARM, ModItems.LANTERN_CHARM,
				ModItems.WISDOM_CHARM, ModItems.ANGLER_CHARM, ModItems.SPRINTER_CHARM, ModItems.ZOOM_CHARM, ModItems.REMEMBRANCE_CHARM);
		for (Item charm : pure) {
			makePure(player, charm);
			helper.assertTrue(Charm.equip(player, charm), "pure " + charm);
		}
		makePure(player, ModItems.ENDER_CHEST_CHARM);
		helper.assertValueEqual(Charm.checkEquip(player, ModItems.ENDER_CHEST_CHARM), Charm.EquipResult.FULL_PURE, "a sixth pure charm");
		helper.assertFalse(Charm.equip(player, ModItems.ENDER_CHEST_CHARM), "refused");
		for (Item charm : ordinary) {
			Charm.learn(player, charm);
			helper.assertTrue(Charm.equip(player, charm), "ordinary " + charm);
		}
		helper.assertValueEqual(Charm.equipped(player).size(), 14, "fourteen worn in all");
		helper.assertValueEqual(Charm.usedNotches(player), 9, "only the ordinary nine cost notches");
		Charm.learn(player, ModItems.HEARTH_CHARM);
		helper.assertValueEqual(Charm.checkEquip(player, ModItems.HEARTH_CHARM), Charm.EquipResult.FULL, "a tenth ordinary charm (control)");
		helper.assertTrue(Charm.unequip(player, ModItems.MAGNET_CHARM), "take a pure one off");
		helper.assertTrue(Charm.equip(player, ModItems.ENDER_CHEST_CHARM), "now the sixth fits");
		TestSupport.remove(player);
		helper.succeed();
	}

	@GameTest
	public void pureCharmsStillFollowTheFamilyRule(GameTestHelper helper) {
		ServerPlayer player = TestSupport.survivalPlayer(helper);
		player.setAttached(Charm.UNLOCKED_NOTCHES, Charm.NOTCHES);
		Charm.learn(player, ModItems.SATIETY_CHARM);
		makePure(player, ModItems.HEARTH_CHARM);
		helper.assertTrue(Charm.equip(player, ModItems.HEARTH_CHARM), "pure Hearth");
		helper.assertValueEqual(Charm.checkEquip(player, ModItems.SATIETY_CHARM), Charm.EquipResult.SAME_FAMILY, "Satiety is Hearth's family");
		makePure(player, ModItems.BASIC_SATCHEL_CHARM);
		makePure(player, ModItems.SUPER_SATCHEL_CHARM);
		helper.assertTrue(Charm.equip(player, ModItems.SUPER_SATCHEL_CHARM), "pure Super Satchel");
		helper.assertValueEqual(Charm.checkEquip(player, ModItems.BASIC_SATCHEL_CHARM), Charm.EquipResult.SAME_FAMILY, "one satchel at a time");
		TestSupport.remove(player);
		helper.succeed();
	}

	@GameTest
	public void purifyingAWornCharmKeepsItWornUnlessThePureSlotsAreFull(GameTestHelper helper) {
		ServerPlayer player = TestSupport.survivalPlayer(helper);
		TestSupport.equip(player, ModItems.GROWTH_CHARM, ModItems.QUIVER_CHARM);
		helper.assertValueEqual(Charm.usedNotches(player), 2, "two notches");
		giveIngredients(player, ModItems.QUIVER_CHARM);
		helper.assertTrue(purifyViaMenu(player, ModItems.QUIVER_CHARM), "purify a worn charm");
		helper.assertTrue(Charm.isWearing(player, ModItems.QUIVER_CHARM), "still worn");
		helper.assertValueEqual(Charm.usedNotches(player), 1, "its notch is free again");
		for (Item charm : List.of(ModItems.MAGNET_CHARM, ModItems.NIGHT_EYE_CHARM, ModItems.FEATHER_CHARM, ModItems.GILL_CHARM)) {
			makePure(player, charm);
			Charm.equip(player, charm);
		}
		helper.assertValueEqual(Charm.equippedPure(player).size(), 5, "pure slots full");
		TestSupport.equip(player, ModItems.WISDOM_CHARM);
		giveIngredients(player, ModItems.WISDOM_CHARM);
		helper.assertTrue(purifyViaMenu(player, ModItems.WISDOM_CHARM), "purify a worn charm with no pure slot free");
		helper.assertFalse(Charm.isWearing(player, ModItems.WISDOM_CHARM), "it comes off instead of overflowing");
		helper.assertTrue(Charm.owns(player, ModItems.WISDOM_CHARM), "and stays in the collection");
		helper.assertValueEqual(Charm.equippedPure(player).size(), 5, "still five");
		TestSupport.remove(player);
		helper.succeed();
	}

	@GameTest(maxTicks = 40)
	public void pureStateAndPureLoadoutSurviveRelogDeathAndRespawn(GameTestHelper helper) {
		ServerPlayer player = TestSupport.survivalPlayer(helper);
		player.setAttached(Charm.UNLOCKED_NOTCHES, Charm.NOTCHES);
		makePure(player, ModItems.LANTERN_CHARM);
		makePure(player, ModItems.ZOOM_CHARM);
		Charm.equip(player, ModItems.LANTERN_CHARM);
		Charm.equip(player, ModItems.ZOOM_CHARM);
		ServerPlayer again = TestSupport.rejoin(helper, player);
		helper.assertTrue(Charm.isPure(again, ModItems.LANTERN_CHARM) && Charm.isPure(again, ModItems.ZOOM_CHARM), "pure after a relog");
		helper.assertValueEqual(Charm.equippedPure(again).size(), 2, "still worn in the pure row after a relog");
		player.kill(helper.getLevel());
		ServerPlayer reborn = TestSupport.respawn(again, false, Entity.RemovalReason.KILLED);
		helper.runAfterDelay(25, () -> {
			helper.assertTrue(Charm.isPure(reborn, ModItems.LANTERN_CHARM), "pure after death");
			helper.assertValueEqual(Charm.equippedPure(reborn).size(), 2, "worn after death");
			helper.assertValueEqual(Charm.usedNotches(reborn), 0, "still free");
			TestSupport.remove(reborn);
			helper.succeed();
		});
	}

	@GameTest(maxTicks = 40)
	public void aPureCharmsPowerWorksAndLeavesWhenTakenOff(GameTestHelper helper) {
		ServerPlayer player = TestSupport.survivalPlayer(helper);
		ServerPlayer control = TestSupport.survivalPlayer(helper);
		helper.assertValueEqual(player.getAttributeValue(Attributes.OXYGEN_BONUS), control.getAttributeValue(Attributes.OXYGEN_BONUS), "same before");
		makePure(player, ModItems.GILL_CHARM);
		Charm.equip(player, ModItems.GILL_CHARM);
		helper.runAfterDelay(5, () -> {
			helper.assertTrue(player.getAttributeValue(Attributes.OXYGEN_BONUS) > control.getAttributeValue(Attributes.OXYGEN_BONUS),
					"the pure Gill gives its oxygen bonus");
			Charm.unequip(player, ModItems.GILL_CHARM);
			helper.runAfterDelay(25, () -> {
				helper.assertValueEqual(player.getAttributeValue(Attributes.OXYGEN_BONUS), control.getAttributeValue(Attributes.OXYGEN_BONUS), "gone when taken off");
				TestSupport.remove(player);
				TestSupport.remove(control);
				helper.succeed();
			});
		});
	}

	@GameTest(maxTicks = 40)
	public void tooManyPureCharmsWornAreTrimmed(GameTestHelper helper) {
		ServerPlayer player = TestSupport.survivalPlayer(helper);
		List<Item> six = List.of(ModItems.MAGNET_CHARM, ModItems.NIGHT_EYE_CHARM, ModItems.FEATHER_CHARM, ModItems.GILL_CHARM,
				ModItems.HAT_CHARM, ModItems.ENDER_CHEST_CHARM);
		for (Item charm : six) {
			makePure(player, charm);
		}
		// Written straight into the attachment, as an admin or a bug might.
		player.setAttached(Charm.EQUIPPED, new ArrayList<>(six));
		helper.runAfterDelay(5, () -> {
			helper.assertValueEqual(Charm.equippedPure(player).size(), 5, "trimmed to the five pure slots");
			TestSupport.remove(player);
			helper.succeed();
		});
	}

	@GameTest
	public void forgettingAPureCharmClearsItsPureState(GameTestHelper helper) {
		ServerPlayer player = TestSupport.survivalPlayer(helper);
		makePure(player, ModItems.MAGNET_CHARM);
		Charm.equip(player, ModItems.MAGNET_CHARM);
		helper.assertTrue(Charm.forget(player, ModItems.MAGNET_CHARM), "forgotten");
		helper.assertFalse(Charm.isPure(player, ModItems.MAGNET_CHARM), "no longer pure");
		helper.assertFalse(Charm.isWearing(player, ModItems.MAGNET_CHARM), "no longer worn");
		Charm.learn(player, ModItems.MAGNET_CHARM);
		helper.assertTrue(Charm.canPurify(player, ModItems.MAGNET_CHARM), "a fresh copy can be made pure again");
		TestSupport.remove(player);
		helper.succeed();
	}

	@GameTest
	public void pureAndOrdinaryEquipThroughTheMenuToggle(GameTestHelper helper) {
		ServerPlayer player = TestSupport.survivalPlayer(helper);
		makePure(player, ModItems.WISDOM_CHARM);
		CharmMenu menu = new CharmMenu(0, player.getInventory());
		int toggle = CharmMenu.toggleButton(ModItems.CHARMS.indexOf(ModItems.WISDOM_CHARM));
		helper.assertTrue(menu.clickMenuButton(player, toggle), "click equips the pure charm with no notch bought");
		helper.assertTrue(Charm.isWearing(player, ModItems.WISDOM_CHARM), "worn");
		helper.assertTrue(menu.clickMenuButton(player, toggle), "click takes it off");
		helper.assertFalse(Charm.isWearing(player, ModItems.WISDOM_CHARM), "off");
		TestSupport.remove(player);
		helper.succeed();
	}

	@GameTest
	public void pureCharmsAreNeverShownOnTheChest(GameTestHelper helper) {
		ServerPlayer player = TestSupport.survivalPlayer(helper);
		player.setAttached(Charm.UNLOCKED_NOTCHES, Charm.NOTCHES);
		makePure(player, ModItems.KEEPSAKE_CHARM);
		Charm.equip(player, ModItems.KEEPSAKE_CHARM);
		helper.assertTrue(Charm.displayed(player).isEmpty(), "only a pure charm is worn: nothing on the chest");
		TestSupport.equip(player, ModItems.GROWTH_CHARM);
		helper.assertTrue(Charm.displayed(player).is(ModItems.GROWTH_CHARM), "an ordinary Common shows, though the pure Rare is rarer");
		Charm.unequip(player, ModItems.KEEPSAKE_CHARM);
		helper.assertTrue(Charm.displayed(player).is(ModItems.GROWTH_CHARM), "unchanged when the pure one comes off");
		TestSupport.remove(player);
		helper.succeed();
	}

	private static boolean done(ServerPlayer player, net.minecraft.resources.Identifier id) {
		var advancement = player.level().getServer().getAdvancements().get(id);
		if (advancement == null) {
			throw new AssertionError("no advancement " + id);
		}
		return player.getAdvancements().getOrStartProgress(advancement).isDone();
	}

	@GameTest(maxTicks = 40)
	public void pureAdvancementsAreAwardedAnyThenAll(GameTestHelper helper) {
		ServerPlayer player = TestSupport.survivalPlayer(helper);
		helper.assertFalse(done(player, org.roview.randywinterclassic26.charm.CharmAdvancements.PURE_ANY), "any, before anything (control)");
		Charm.learn(player, ModItems.MAGNET_CHARM);
		helper.assertFalse(done(player, org.roview.randywinterclassic26.charm.CharmAdvancements.PURE_ANY), "owning the charm is not enough");
		helper.assertTrue(Charm.purify(player, ModItems.MAGNET_CHARM), "purified");
		helper.assertTrue(done(player, org.roview.randywinterclassic26.charm.CharmAdvancements.PURE_ANY), "any pure charm");
		helper.assertFalse(done(player, org.roview.randywinterclassic26.charm.CharmAdvancements.PURE_ALL), "all, with one");
		List<Item> all = new ArrayList<>(ModItems.PURE_FLOWERS.keySet());
		all.remove(ModItems.HAT_CHARM);
		for (Item charm : all) {
			Charm.learn(player, charm);
			Charm.purify(player, charm);
		}
		helper.assertFalse(done(player, org.roview.randywinterclassic26.charm.CharmAdvancements.PURE_ALL), "all, with one missing");
		Charm.learn(player, ModItems.HAT_CHARM);
		Charm.purify(player, ModItems.HAT_CHARM);
		helper.assertTrue(done(player, org.roview.randywinterclassic26.charm.CharmAdvancements.PURE_ALL), "every pure charm");
		TestSupport.remove(player);
		helper.succeed();
	}

	@GameTest(maxTicks = 40)
	public void pureAdvancementsAreAwardedOnJoinForExistingPureCharms(GameTestHelper helper) {
		ServerPlayer player = TestSupport.survivalPlayer(helper);
		// Pure state set without the award, as for a collection from before the advancements existed.
		player.setAttached(Charm.COLLECTION, List.<Item>of(ModItems.FEATHER_CHARM));
		player.setAttached(Charm.PURE, List.<Item>of(ModItems.FEATHER_CHARM));
		helper.assertFalse(done(player, org.roview.randywinterclassic26.charm.CharmAdvancements.PURE_ANY), "not yet");
		ServerPlayer again = TestSupport.rejoin(helper, player);
		helper.runAfterDelay(5, () -> {
			helper.assertTrue(done(again, org.roview.randywinterclassic26.charm.CharmAdvancements.PURE_ANY), "awarded on join");
			TestSupport.remove(again);
			helper.succeed();
		});
	}

	@GameTest
	public void pureKeepsakeStillKeepsTheInventoryOnDeath(GameTestHelper helper) {
		TestSupport.floor(helper);
		ServerPlayer player = TestSupport.player(helper, net.minecraft.world.level.GameType.SURVIVAL, new net.minecraft.world.phys.Vec3(3.5, 1, 3.5));
		makePure(player, ModItems.KEEPSAKE_CHARM);
		Charm.equip(player, ModItems.KEEPSAKE_CHARM);
		player.getInventory().add(new ItemStack(Items.DIAMOND, 5));
		player.kill(helper.getLevel());
		ServerPlayer again = TestSupport.respawn(player, false, Entity.RemovalReason.KILLED);
		helper.runAfterDelay(3, () -> {
			helper.assertValueEqual(again.getInventory().countItem(Items.DIAMOND), 5, "diamonds kept by a pure Keepsake");
			helper.assertTrue(Charm.isWearing(again, ModItems.KEEPSAKE_CHARM) && Charm.isPure(again, ModItems.KEEPSAKE_CHARM), "still worn and pure");
			TestSupport.remove(again);
			helper.succeed();
		});
	}

	@GameTest
	public void pureSatchelHoldsItemsAndEverySlotStillWorks(GameTestHelper helper) {
		ServerPlayer player = TestSupport.survivalPlayer(helper);
		player.setAttached(Charm.UNLOCKED_NOTCHES, Charm.NOTCHES);
		makePure(player, ModItems.SUPER_SATCHEL_CHARM);
		helper.assertTrue(Charm.equip(player, ModItems.SUPER_SATCHEL_CHARM), "worn");
		helper.assertValueEqual(org.roview.randywinterclassic26.power.SatchelPower.size(player), 54, "a pure Super Satchel has 54 slots");
		Charm.unequip(player, ModItems.SUPER_SATCHEL_CHARM);
		helper.assertValueEqual(org.roview.randywinterclassic26.power.SatchelPower.size(player), 0, "none when taken off");
		TestSupport.remove(player);
		helper.succeed();
	}

	@GameTest
	public void noKeySharingCharmCanBePureSoNoKeyConflictsAppear(GameTestHelper helper) {
		// The charms that share a default key (V, C) must never fit together: pure charms cost nothing, so none of them may be pure-able.
		for (Item charm : List.of(ModItems.HEARTBEAM_CHARM, ModItems.ENDERMAN_CHARM, ModItems.RIVAL_CHARM, ModItems.SHRIMP_CHARM, ModItems.PORTAL_CHARM,
				ModItems.MIMIC_CHARM, ModItems.PROP_CHARM, ModItems.TOOTHBRUSH_CHARM)) {
			helper.assertFalse(Charm.isPurifiable(charm), charm + " has a key of its own or a shared one and must not be pure-able");
		}
		// Zoom (X) is the only pure-able charm with a key, and nothing else uses X.
		helper.assertTrue(Charm.isPurifiable(ModItems.ZOOM_CHARM), "zoom");
		helper.succeed();
	}
}
