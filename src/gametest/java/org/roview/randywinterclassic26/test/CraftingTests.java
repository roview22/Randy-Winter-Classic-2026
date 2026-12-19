package org.roview.randywinterclassic26.test;

import org.roview.randywinterclassic26.charm.CharmRarity;
import java.util.ArrayList;
import java.util.List;

import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.RecipeType;

import org.roview.randywinterclassic26.charm.Charm;
import org.roview.randywinterclassic26.charm.CharmMenu;
import org.roview.randywinterclassic26.item.ModItems;
import org.roview.randywinterclassic26.recipe.CharmRecipe;

/** Crafting charms from the Charms menu with the ingredients in the inventory. */
public class CraftingTests {
	private static boolean click(ServerPlayer player, Item charm) {
		return new CharmMenu(0, player.getInventory()).clickMenuButton(player, CharmMenu.toggleButton(ModItems.CHARMS.indexOf(charm)));
	}

	/** Basic Strength Charm: 4 blaze powder, 4 iron blocks, 1 iron sword. */
	private static void giveBasicSpeedIngredients(ServerPlayer player, int sets) {
		player.getInventory().add(new ItemStack(Items.BLAZE_POWDER, 4 * sets));
		player.getInventory().add(new ItemStack(Items.IRON_BLOCK, 4 * sets));
		for (int i = 0; i < sets; i++) {
			player.getInventory().add(new ItemStack(Items.IRON_SWORD));
		}
	}

	@GameTest
	public void clickingCraftsIntoTheCollection(GameTestHelper helper) {
		ServerPlayer player = TestSupport.survivalPlayer(helper);
		giveBasicSpeedIngredients(player, 2);
		helper.assertTrue(click(player, ModItems.BASIC_STRENGTH_CHARM), "click crafts");
		helper.assertTrue(Charm.owns(player, ModItems.BASIC_STRENGTH_CHARM), "charm in the collection");
		helper.assertFalse(Charm.isWearing(player, ModItems.BASIC_STRENGTH_CHARM), "crafting doesn't equip it");
		helper.assertValueEqual(player.getInventory().countItem(ModItems.BASIC_STRENGTH_CHARM), 0, "no charm item");
		helper.assertValueEqual(player.getInventory().countItem(Items.BLAZE_POWDER), 4, "4 blaze powder used");
		helper.assertValueEqual(player.getInventory().countItem(Items.IRON_BLOCK), 4, "4 iron blocks used");
		helper.assertValueEqual(player.getInventory().countItem(Items.IRON_SWORD), 1, "1 sword used");
		TestSupport.remove(player);
		helper.succeed();
	}

	@GameTest
	public void ingredientsCanBeAnywhereInTheInventory(GameTestHelper helper) {
		ServerPlayer player = TestSupport.survivalPlayer(helper);
		// Split across several stacks and slots, including the hotbar and the far end of the main inventory.
		var inventory = player.getInventory();
		inventory.setItem(0, new ItemStack(Items.BLAZE_POWDER, 1));
		inventory.setItem(35, new ItemStack(Items.BLAZE_POWDER, 3));
		inventory.setItem(10, new ItemStack(Items.IRON_BLOCK, 2));
		inventory.setItem(20, new ItemStack(Items.IRON_BLOCK, 2));
		inventory.setItem(8, new ItemStack(Items.IRON_SWORD));
		helper.assertTrue(click(player, ModItems.BASIC_STRENGTH_CHARM), "crafted from split stacks");
		for (int slot = 0; slot < 36; slot++) {
			helper.assertTrue(inventory.getItem(slot).isEmpty(), "everything used, slot " + slot);
		}
		TestSupport.remove(player);
		helper.succeed();
	}

	@GameTest
	public void missingIngredientsMeanNoCraft(GameTestHelper helper) {
		ServerPlayer player = TestSupport.survivalPlayer(helper);
		player.getInventory().add(new ItemStack(Items.BLAZE_POWDER, 4));
		player.getInventory().add(new ItemStack(Items.IRON_BLOCK, 3));
		player.getInventory().add(new ItemStack(Items.IRON_SWORD));
		helper.assertFalse(click(player, ModItems.BASIC_STRENGTH_CHARM), "one iron block short");
		helper.assertFalse(Charm.owns(player, ModItems.BASIC_STRENGTH_CHARM), "not crafted");
		helper.assertValueEqual(player.getInventory().countItem(Items.BLAZE_POWDER), 4, "nothing used");
		helper.assertValueEqual(player.getInventory().countItem(Items.IRON_BLOCK), 3, "nothing used");
		TestSupport.remove(player);
		helper.succeed();
	}

	@GameTest
	public void eachCharmCanOnlyBeCraftedOnce(GameTestHelper helper) {
		ServerPlayer player = TestSupport.survivalPlayer(helper);
		giveBasicSpeedIngredients(player, 2);
		click(player, ModItems.BASIC_STRENGTH_CHARM);
		// Owned now: the second click equips it instead of crafting again.
		player.setAttached(Charm.UNLOCKED_NOTCHES, Charm.NOTCHES);
		helper.assertTrue(click(player, ModItems.BASIC_STRENGTH_CHARM), "second click");
		helper.assertTrue(Charm.isWearing(player, ModItems.BASIC_STRENGTH_CHARM), "second click equipped it");
		helper.assertValueEqual(player.getInventory().countItem(Items.IRON_SWORD), 1, "nothing used by the second click");
		helper.assertValueEqual(Charm.collection(player).size(), 1, "collection size");
		TestSupport.remove(player);
		helper.succeed();
	}

	@GameTest
	public void upgradesNeedTheLowerTierAndKeepIt(GameTestHelper helper) {
		ServerPlayer player = TestSupport.survivalPlayer(helper);
		// Strength Charm: 4 blaze rods and a diamond sword, plus Basic Strength in the collection.
		player.getInventory().add(new ItemStack(Items.DIAMOND_SWORD));
		player.getInventory().add(new ItemStack(Items.BLAZE_ROD, 4));
		helper.assertFalse(click(player, ModItems.STRENGTH_CHARM), "not without Basic Strength");
		helper.assertValueEqual(player.getInventory().countItem(Items.BLAZE_ROD), 4, "nothing used");
		Charm.learn(player, ModItems.BASIC_STRENGTH_CHARM);
		helper.assertTrue(click(player, ModItems.STRENGTH_CHARM), "crafted with Basic Strength owned");
		helper.assertTrue(Charm.owns(player, ModItems.STRENGTH_CHARM) && Charm.owns(player, ModItems.BASIC_STRENGTH_CHARM), "both owned");
		helper.assertValueEqual(player.getInventory().countItem(Items.BLAZE_ROD), 0, "blaze rods used");
		TestSupport.remove(player);
		helper.succeed();
	}

	@GameTest
	public void everyRecipeIsCraftableFromItsOwnIngredients(GameTestHelper helper) {
		// For each recipe, give one item per pattern cell (the first item each ingredient accepts) and craft it.
		for (CharmRecipe recipe : CharmRecipe.all(helper.getLevel().getServer())) {
			ServerPlayer player = TestSupport.survivalPlayer(helper);
			for (Item required : recipe.requires()) {
				Charm.learn(player, required);
			}
			recipe.pattern().ingredients().forEach(cell -> cell.ifPresent(ingredient ->
					player.getInventory().add(new ItemStack(ingredient.items().findFirst().orElseThrow()))));
			helper.assertTrue(recipe.craft(player), "crafted " + recipe.result());
			helper.assertTrue(player.getInventory().getNonEquipmentItems().stream().allMatch(ItemStack::isEmpty), "all used for " + recipe.result());
			TestSupport.remove(player);
		}
		helper.succeed();
	}

	@GameTest
	public void charmsCantBeMadeAtACraftingTable(GameTestHelper helper) {
		var level = helper.getLevel();
		List<ItemStack> grid = new ArrayList<>();
		Item s = Items.SUGAR;
		Item f = Items.FEATHER;
		for (Item item : new Item[] {s, f, s, f, Items.REDSTONE_BLOCK, f, s, f, s}) {
			grid.add(new ItemStack(item));
		}
		CraftingInput input = CraftingInput.of(3, 3, grid);
		helper.assertTrue(level.getServer().getRecipeManager().getRecipeFor(RecipeType.CRAFTING, input, level).isEmpty(),
				"a crafting table makes nothing from a charm pattern");
		helper.assertValueEqual(CharmRecipe.all(level.getServer()).size(), ModItems.CHARMS.size(), "every charm has a recipe");
		helper.succeed();
	}

	@GameTest
	public void shrimpCharmTakesFragmentsAndEveryLegendary(GameTestHelper helper) {
		ServerPlayer player = TestSupport.survivalPlayer(helper);
		player.getInventory().add(new ItemStack(ModItems.SHRIMP_FRAGMENT_HEAD));
		player.getInventory().add(new ItemStack(ModItems.SHRIMP_FRAGMENT_SHELL));
		player.getInventory().add(new ItemStack(ModItems.SHRIMP_FRAGMENT_LEGS));
		helper.assertFalse(click(player, ModItems.SHRIMP_CHARM), "three fragments aren't enough");
		player.getInventory().add(new ItemStack(ModItems.SHRIMP_FRAGMENT_TAIL));
		helper.assertFalse(click(player, ModItems.SHRIMP_CHARM), "fragments alone aren't enough");
		List<Item> legendaries = List.of(ModItems.PHOENIX_CHARM, ModItems.HEARTBEAM_CHARM, ModItems.RIVAL_CHARM, ModItems.ICARUS_CHARM);
		helper.assertValueEqual(ModItems.CHARMS.stream().filter(charm -> charm.rarity() == CharmRarity.LEGENDARY).count(),
				(long) legendaries.size(), "Legendary charms");
		for (Item missing : legendaries) {
			legendaries.forEach(charm -> Charm.learn(player, charm));
			Charm.forget(player, missing);
			helper.assertFalse(click(player, ModItems.SHRIMP_CHARM), "crafted without " + missing);
		}
		legendaries.forEach(charm -> Charm.learn(player, charm));
		helper.assertTrue(click(player, ModItems.SHRIMP_CHARM), "fragments and Legendaries craft it");
		helper.assertTrue(legendaries.stream().allMatch(charm -> Charm.owns(player, charm)), "the Legendaries are kept");
		helper.assertTrue(Charm.owns(player, ModItems.SHRIMP_CHARM), "Shrimp Charm in the collection");
		helper.assertTrue(player.getInventory().getNonEquipmentItems().stream().allMatch(ItemStack::isEmpty), "all four fragments used");
		TestSupport.remove(player);
		helper.succeed();
	}

	@GameTest
	public void usingACharmItemLearnsIt(GameTestHelper helper) {
		ServerPlayer player = TestSupport.survivalPlayer(helper);
		player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModItems.HOMING_CHARM));
		ModItems.HOMING_CHARM.use(helper.getLevel(), player, InteractionHand.MAIN_HAND);
		helper.assertTrue(Charm.owns(player, ModItems.HOMING_CHARM), "learned");
		helper.assertTrue(player.getMainHandItem().isEmpty(), "item used up");
		TestSupport.remove(player);
		helper.succeed();
	}
}
