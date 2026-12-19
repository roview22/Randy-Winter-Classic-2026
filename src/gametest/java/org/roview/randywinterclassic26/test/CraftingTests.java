package org.roview.randywinterclassic26.test;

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

	/** Basic Speed Charm: 4 sugar, 4 feathers, 1 redstone block. */
	private static void giveBasicSpeedIngredients(ServerPlayer player, int sets) {
		player.getInventory().add(new ItemStack(Items.SUGAR, 4 * sets));
		player.getInventory().add(new ItemStack(Items.FEATHER, 4 * sets));
		player.getInventory().add(new ItemStack(Items.REDSTONE_BLOCK, sets));
	}

	@GameTest
	public void clickingCraftsIntoTheCollection(GameTestHelper helper) {
		ServerPlayer player = TestSupport.survivalPlayer(helper);
		giveBasicSpeedIngredients(player, 2);
		helper.assertTrue(click(player, ModItems.BASIC_SPEED_CHARM), "click crafts");
		helper.assertTrue(Charm.owns(player, ModItems.BASIC_SPEED_CHARM), "charm in the collection");
		helper.assertFalse(Charm.isWearing(player, ModItems.BASIC_SPEED_CHARM), "crafting doesn't equip it");
		helper.assertValueEqual(player.getInventory().countItem(ModItems.BASIC_SPEED_CHARM), 0, "no charm item");
		helper.assertValueEqual(player.getInventory().countItem(Items.SUGAR), 4, "4 sugar used");
		helper.assertValueEqual(player.getInventory().countItem(Items.FEATHER), 4, "4 feathers used");
		helper.assertValueEqual(player.getInventory().countItem(Items.REDSTONE_BLOCK), 1, "1 redstone block used");
		TestSupport.remove(player);
		helper.succeed();
	}

	@GameTest
	public void ingredientsCanBeAnywhereInTheInventory(GameTestHelper helper) {
		ServerPlayer player = TestSupport.survivalPlayer(helper);
		// Split across several stacks and slots, including the hotbar and the far end of the main inventory.
		var inventory = player.getInventory();
		inventory.setItem(0, new ItemStack(Items.SUGAR, 1));
		inventory.setItem(35, new ItemStack(Items.SUGAR, 3));
		inventory.setItem(10, new ItemStack(Items.FEATHER, 2));
		inventory.setItem(20, new ItemStack(Items.FEATHER, 2));
		inventory.setItem(8, new ItemStack(Items.REDSTONE_BLOCK));
		helper.assertTrue(click(player, ModItems.BASIC_SPEED_CHARM), "crafted from split stacks");
		for (int slot = 0; slot < 36; slot++) {
			helper.assertTrue(inventory.getItem(slot).isEmpty(), "everything used, slot " + slot);
		}
		TestSupport.remove(player);
		helper.succeed();
	}

	@GameTest
	public void missingIngredientsMeanNoCraft(GameTestHelper helper) {
		ServerPlayer player = TestSupport.survivalPlayer(helper);
		player.getInventory().add(new ItemStack(Items.SUGAR, 4));
		player.getInventory().add(new ItemStack(Items.FEATHER, 3));
		player.getInventory().add(new ItemStack(Items.REDSTONE_BLOCK));
		helper.assertFalse(click(player, ModItems.BASIC_SPEED_CHARM), "one feather short");
		helper.assertFalse(Charm.owns(player, ModItems.BASIC_SPEED_CHARM), "not crafted");
		helper.assertValueEqual(player.getInventory().countItem(Items.SUGAR), 4, "nothing used");
		helper.assertValueEqual(player.getInventory().countItem(Items.FEATHER), 3, "nothing used");
		TestSupport.remove(player);
		helper.succeed();
	}

	@GameTest
	public void eachCharmCanOnlyBeCraftedOnce(GameTestHelper helper) {
		ServerPlayer player = TestSupport.survivalPlayer(helper);
		giveBasicSpeedIngredients(player, 2);
		click(player, ModItems.BASIC_SPEED_CHARM);
		// Owned now: the second click equips it instead of crafting again.
		player.setAttached(Charm.UNLOCKED_NOTCHES, Charm.NOTCHES);
		helper.assertTrue(click(player, ModItems.BASIC_SPEED_CHARM), "second click");
		helper.assertTrue(Charm.isWearing(player, ModItems.BASIC_SPEED_CHARM), "second click equipped it");
		helper.assertValueEqual(player.getInventory().countItem(Items.REDSTONE_BLOCK), 1, "nothing used by the second click");
		helper.assertValueEqual(Charm.collection(player).size(), 1, "collection size");
		TestSupport.remove(player);
		helper.succeed();
	}

	@GameTest
	public void upgradesNeedTheLowerTierAndKeepIt(GameTestHelper helper) {
		ServerPlayer player = TestSupport.survivalPlayer(helper);
		// Speed Charm: 4 lightning rods and 4 breeze rods, plus Basic Speed in the collection.
		player.getInventory().add(new ItemStack(Items.LIGHTNING_ROD.weathering().unaffected(), 4));
		player.getInventory().add(new ItemStack(Items.BREEZE_ROD, 4));
		helper.assertFalse(click(player, ModItems.SPEED_CHARM), "not without Basic Speed");
		helper.assertValueEqual(player.getInventory().countItem(Items.BREEZE_ROD), 4, "nothing used");
		Charm.learn(player, ModItems.BASIC_SPEED_CHARM);
		helper.assertTrue(click(player, ModItems.SPEED_CHARM), "crafted with Basic Speed owned");
		helper.assertTrue(Charm.owns(player, ModItems.SPEED_CHARM) && Charm.owns(player, ModItems.BASIC_SPEED_CHARM), "both owned");
		helper.assertValueEqual(player.getInventory().countItem(Items.BREEZE_ROD), 0, "breeze rods used");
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
	public void shrimpCharmTakesAllFourFragments(GameTestHelper helper) {
		ServerPlayer player = TestSupport.survivalPlayer(helper);
		player.getInventory().add(new ItemStack(ModItems.SHRIMP_FRAGMENT_HEAD));
		player.getInventory().add(new ItemStack(ModItems.SHRIMP_FRAGMENT_SHELL));
		player.getInventory().add(new ItemStack(ModItems.SHRIMP_FRAGMENT_LEGS));
		helper.assertFalse(click(player, ModItems.SHRIMP_CHARM), "three fragments aren't enough");
		player.getInventory().add(new ItemStack(ModItems.SHRIMP_FRAGMENT_TAIL));
		helper.assertTrue(click(player, ModItems.SHRIMP_CHARM), "all four craft it");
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
