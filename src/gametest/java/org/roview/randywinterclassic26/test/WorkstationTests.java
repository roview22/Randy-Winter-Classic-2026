package org.roview.randywinterclassic26.test;

import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.RecipeType;

import org.roview.randywinterclassic26.block.ModBlocks;
import org.roview.randywinterclassic26.charm.Charm;
import org.roview.randywinterclassic26.charm.CharmWorkstationMenu;
import org.roview.randywinterclassic26.item.ModItems;
import org.roview.randywinterclassic26.recipe.CharmRecipe;

/** Crafting charms at the Charm Workstation, and the workstation's own recipe. */
public class WorkstationTests {
	private static final BlockPos STATION = new BlockPos(3, 1, 3);

	private static CharmWorkstationMenu open(GameTestHelper helper, ServerPlayer player) {
		TestSupport.floor(helper);
		helper.setBlock(STATION, ModBlocks.CHARM_WORKSTATION);
		return new CharmWorkstationMenu(0, player.getInventory(), ContainerLevelAccess.create(helper.getLevel(), helper.absolutePos(STATION)));
	}

	/** Fill the grid (slots 1-9) row by row; null = empty. */
	private static void fill(CharmWorkstationMenu menu, Item... grid) {
		for (int i = 0; i < 9; i++) {
			menu.getSlot(1 + i).set(grid[i] == null ? ItemStack.EMPTY : new ItemStack(grid[i], 2));
		}
	}

	private static void clickResult(CharmWorkstationMenu menu, ServerPlayer player) {
		menu.clicked(CharmWorkstationMenu.RESULT_SLOT, 0, ContainerInput.PICKUP, player);
	}

	private static final Item S = Items.SUGAR;
	private static final Item F = Items.FEATHER;
	private static final Item R = Items.REDSTONE_BLOCK;
	/** Basic Speed Charm: sugar corners, feathers, redstone block centre. */
	private static final Item[] BASIC_SPEED = {S, F, S, F, R, F, S, F, S};

	@GameTest
	public void craftingAddsTheCharmToTheCollection(GameTestHelper helper) {
		ServerPlayer player = TestSupport.survivalPlayer(helper);
		CharmWorkstationMenu menu = open(helper, player);
		fill(menu, BASIC_SPEED);
		helper.assertValueEqual(menu.status(), CharmWorkstationMenu.STATUS_READY, "status");
		helper.assertTrue(menu.getSlot(CharmWorkstationMenu.RESULT_SLOT).getItem().is(ModItems.BASIC_SPEED_CHARM), "result shows the charm");
		clickResult(menu, player);
		helper.assertTrue(Charm.owns(player, ModItems.BASIC_SPEED_CHARM), "charm in the collection");
		helper.assertValueEqual(player.getInventory().countItem(ModItems.BASIC_SPEED_CHARM), 0, "no charm item in the inventory");
		helper.assertTrue(menu.getCarried().isEmpty(), "nothing on the cursor");
		helper.assertValueEqual(menu.getSlot(5).getItem().getCount(), 1, "one redstone block used (2 -> 1)");
		helper.assertValueEqual(menu.getSlot(1).getItem().getCount(), 1, "one sugar used per slot (2 -> 1)");
		TestSupport.remove(player);
		helper.succeed();
	}

	@GameTest
	public void eachCharmCanOnlyBeCraftedOnce(GameTestHelper helper) {
		ServerPlayer player = TestSupport.survivalPlayer(helper);
		CharmWorkstationMenu menu = open(helper, player);
		fill(menu, BASIC_SPEED);
		clickResult(menu, player);
		// One of each ingredient is left: a second craft would match, but the charm is already owned.
		helper.assertValueEqual(menu.status(), CharmWorkstationMenu.STATUS_OWNED, "status after crafting");
		clickResult(menu, player);
		helper.assertValueEqual(menu.getSlot(5).getItem().getCount(), 1, "nothing used by the refused craft");
		helper.assertValueEqual(Charm.collection(player).size(), 1, "collection size");
		TestSupport.remove(player);
		helper.succeed();
	}

	@GameTest
	public void upgradesNeedTheLowerTierAndKeepIt(GameTestHelper helper) {
		ServerPlayer player = TestSupport.survivalPlayer(helper);
		CharmWorkstationMenu menu = open(helper, player);
		Item l = Items.LIGHTNING_ROD.weathering().unaffected();
		Item b = Items.BREEZE_ROD;
		// Speed Charm: lightning rods in the corners, breeze rods on the sides, empty centre.
		fill(menu, l, b, l, b, null, b, l, b, l);
		helper.assertValueEqual(menu.status(), CharmWorkstationMenu.STATUS_MISSING, "status without Basic Speed");
		helper.assertValueEqual(menu.missingCharm(), ModItems.BASIC_SPEED_CHARM, "missing charm");
		clickResult(menu, player);
		helper.assertFalse(Charm.owns(player, ModItems.SPEED_CHARM), "not crafted without Basic Speed");
		helper.assertValueEqual(menu.getSlot(1).getItem().getCount(), 2, "nothing used");

		Charm.learn(player, ModItems.BASIC_SPEED_CHARM);
		menu.slotsChanged(null);
		helper.assertValueEqual(menu.status(), CharmWorkstationMenu.STATUS_READY, "status with Basic Speed");
		clickResult(menu, player);
		helper.assertTrue(Charm.owns(player, ModItems.SPEED_CHARM), "Speed crafted");
		helper.assertTrue(Charm.owns(player, ModItems.BASIC_SPEED_CHARM), "Basic Speed kept");
		TestSupport.remove(player);
		helper.succeed();
	}

	@GameTest
	public void gridIsReturnedWhenClosed(GameTestHelper helper) {
		ServerPlayer player = TestSupport.survivalPlayer(helper);
		CharmWorkstationMenu menu = open(helper, player);
		fill(menu, BASIC_SPEED);
		menu.removed(player);
		helper.assertValueEqual(player.getInventory().countItem(Items.SUGAR), 8, "sugar back in the inventory");
		helper.assertValueEqual(player.getInventory().countItem(Items.REDSTONE_BLOCK), 2, "redstone back in the inventory");
		TestSupport.remove(player);
		helper.succeed();
	}

	@GameTest
	public void charmsCantBeMadeAtACraftingTable(GameTestHelper helper) {
		var level = helper.getLevel();
		var recipes = level.getServer().getRecipeManager();
		java.util.List<ItemStack> grid = new java.util.ArrayList<>();
		for (Item item : BASIC_SPEED) {
			grid.add(new ItemStack(item));
		}
		CraftingInput input = CraftingInput.of(3, 3, grid);
		helper.assertTrue(recipes.getRecipeFor(RecipeType.CRAFTING, input, level).isEmpty(), "a crafting table makes nothing from a charm pattern");
		helper.assertTrue(recipes.getRecipeFor(CharmRecipe.TYPE, input, level).isPresent(), "the workstation does");
		helper.assertValueEqual(CharmRecipe.all(level.getServer()).size(), ModItems.CHARMS.size() - 1, "every charm but the Shrimp Charm has a recipe");
		helper.succeed();
	}

	@GameTest
	public void workstationRecipe(GameTestHelper helper) {
		var level = helper.getLevel();
		ItemStack c = new ItemStack(Items.COBBLESTONE);
		CraftingInput input = CraftingInput.of(2, 2, java.util.List.of(c, c, c, new ItemStack(Items.IRON_INGOT)));
		var result = level.getServer().getRecipeManager().getRecipeFor(RecipeType.CRAFTING, input, level)
				.map(holder -> holder.value().assemble(input));
		helper.assertTrue(result.isPresent() && result.get().is(ModBlocks.CHARM_WORKSTATION.asItem()), "3 cobblestone + iron ingot makes a Charm Workstation");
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
