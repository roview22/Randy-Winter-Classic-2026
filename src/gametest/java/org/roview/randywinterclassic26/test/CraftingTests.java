package org.roview.randywinterclassic26.test;

import org.roview.randywinterclassic26.charm.ShrimpFragments;
import java.util.ArrayList;
import java.util.List;

import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.RecipeType;

import org.roview.randywinterclassic26.charm.Charm;
import org.roview.randywinterclassic26.charm.CharmItem;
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
		// Super Strength Charm: 4 netherite ingots and an Ominous Trial Key, plus Basic Strength in the collection.
		player.getInventory().add(new ItemStack(Items.OMINOUS_TRIAL_KEY));
		player.getInventory().add(new ItemStack(Items.NETHERITE_INGOT, 4));
		helper.assertFalse(click(player, ModItems.SUPER_STRENGTH_CHARM), "not without Basic Strength");
		helper.assertValueEqual(player.getInventory().countItem(Items.NETHERITE_INGOT), 4, "nothing used");
		Charm.learn(player, ModItems.BASIC_STRENGTH_CHARM);
		helper.assertTrue(click(player, ModItems.SUPER_STRENGTH_CHARM), "crafted with Basic Strength owned");
		helper.assertTrue(Charm.owns(player, ModItems.SUPER_STRENGTH_CHARM) && Charm.owns(player, ModItems.BASIC_STRENGTH_CHARM), "both owned");
		helper.assertValueEqual(player.getInventory().countItem(Items.NETHERITE_INGOT), 0, "netherite ingots used");
		TestSupport.remove(player);
		helper.succeed();
	}

	@GameTest
	public void familiesAreJustBasicAndSuper(GameTestHelper helper) {
		int families = 0;
		for (CharmItem charm : ModItems.CHARMS) {
			String path = BuiltInRegistries.ITEM.getKey(charm).getPath();
			if (!path.startsWith("super_")) {
				continue;
			}
			families++;
			String family = Charm.family(charm);
			java.util.List<String> members = ModItems.CHARMS.stream().filter(other -> Charm.family(other).equals(family))
					.map(other -> BuiltInRegistries.ITEM.getKey(other).getPath()).toList();
			helper.assertValueEqual(members, java.util.List.of("basic_" + family, path), "the " + family + " family");
			Item basic = ModItems.CHARMS.stream().filter(other -> BuiltInRegistries.ITEM.getKey(other).getPath().equals("basic_" + family))
					.findFirst().orElseThrow();
			helper.assertValueEqual(CharmRecipe.forCharm(helper.getLevel().getServer(), charm).orElseThrow().requires(), java.util.List.of(basic),
					"what " + path + " requires");
		}
		helper.assertValueEqual(families, 7, "families with a Super tier");
		helper.succeed();
	}

	@GameTest
	public void everyRecipeIsCraftableFromItsOwnIngredients(GameTestHelper helper) {
		// For each recipe, give one item per pattern cell (the first item each ingredient accepts) and craft it.
		for (CharmRecipe recipe : CharmRecipe.all(helper.getLevel().getServer())) {
			ServerPlayer player = TestSupport.survivalPlayer(helper);
			for (Item required : recipe.requires()) {
				if (!Charm.learn(player, required)) {
					ShrimpFragments.grant(player, required);
				}
			}
			if (recipe.everyOtherCharm()) {
				ModItems.CHARMS.stream().filter(charm -> charm != recipe.result()).forEach(charm -> Charm.learn(player, charm));
			}
			recipe.shape().ifPresent(shape -> shape.ingredients().forEach(cell -> cell.ifPresent(ingredient ->
					player.getInventory().add(new ItemStack(ingredient.items().findFirst().orElseThrow())))));
			helper.assertTrue(recipe.craft(player), "crafted " + recipe.result());
			helper.assertTrue(player.getInventory().getNonEquipmentItems().stream().allMatch(ItemStack::isEmpty), "all used for " + recipe.result());
			TestSupport.remove(player);
		}
		helper.succeed();
	}

	@GameTest
	public void nicheIngredientsSendPlayersExploring(GameTestHelper helper) {
		// Recipes that were deliberately changed to need something from a particular place (2026-12-21).
		java.util.Map<Item, Item> wanted = java.util.Map.of(
				ModItems.BASIC_LUCK_CHARM, Items.EMERALD, ModItems.WISDOM_CHARM, Items.AMETHYST_SHARD, ModItems.IRONCLAD_CHARM, Items.BELL,
				ModItems.KEEPSAKE_CHARM, Items.ARMADILLO_SCUTE, ModItems.ICARUS_CHARM, Items.ELYTRA, ModItems.SATIETY_CHARM, Items.GLOW_BERRIES,
				ModItems.EXPLOSIVE_ARROW_CHARM, Items.WIND_CHARGE, ModItems.BASIC_SATCHEL_CHARM, Items.TURTLE_SCUTE, ModItems.ZOOM_CHARM, Items.SPYGLASS);
		wanted.forEach((charm, item) -> {
			var recipe = CharmRecipe.forCharm(helper.getLevel().getServer(), charm).orElseThrow();
			boolean has = recipe.shape().orElseThrow().ingredients().stream().flatMap(java.util.Optional::stream)
					.anyMatch(ingredient -> ingredient.items().anyMatch(holder -> holder.value() == item));
			helper.assertTrue(has, BuiltInRegistries.ITEM.getKey(charm).getPath() + " no longer needs " + BuiltInRegistries.ITEM.getKey(item).getPath());
		});
		java.util.Map<Item, Item> more = java.util.Map.of(
				ModItems.SUPER_LUCK_CHARM, Items.DEEPSLATE_EMERALD_ORE, ModItems.TIDE_CHARM, Items.SPONGE, ModItems.VEINMINER_CHARM, Items.ANCIENT_DEBRIS,
				ModItems.RIVAL_CHARM, Items.MUSIC_DISC_PIGSTEP, ModItems.ENDERMAN_CHARM, Items.DRAGON_HEAD, ModItems.SUPER_HEALTH_CHARM, Items.WITHER_SKELETON_SKULL,
				ModItems.SUPER_STRENGTH_CHARM, Items.OMINOUS_TRIAL_KEY, ModItems.PHOENIX_CHARM, Items.DRIED_GHAST, ModItems.HEARTBEAM_CHARM, Items.HEAVY_CORE);
		more.forEach((charm, item) -> {
			var recipe = CharmRecipe.forCharm(helper.getLevel().getServer(), charm).orElseThrow();
			boolean has = recipe.shape().orElseThrow().ingredients().stream().flatMap(java.util.Optional::stream)
					.anyMatch(ingredient -> ingredient.items().anyMatch(holder -> holder.value() == item));
			helper.assertTrue(has, BuiltInRegistries.ITEM.getKey(charm).getPath() + " no longer needs " + BuiltInRegistries.ITEM.getKey(item).getPath());
		});
		// Super Strength gave up the Heavy Core (One Shot takes it now); Phoenix needs two totems, not four.
		helper.assertTrue(CharmRecipe.forCharm(helper.getLevel().getServer(), ModItems.SUPER_STRENGTH_CHARM).orElseThrow().shape().orElseThrow().ingredients().stream()
				.flatMap(java.util.Optional::stream).noneMatch(ingredient -> ingredient.items().anyMatch(holder -> holder.value() == Items.HEAVY_CORE)), "Super Strength still needs a Heavy Core");
		long totems = CharmRecipe.forCharm(helper.getLevel().getServer(), ModItems.PHOENIX_CHARM).orElseThrow().shape().orElseThrow().ingredients().stream()
				.flatMap(java.util.Optional::stream).filter(ingredient -> ingredient.items().anyMatch(holder -> holder.value() == Items.TOTEM_OF_UNDYING)).count();
		helper.assertValueEqual(totems, 2L, "totems in Phoenix");
		// Lucky now takes two rabbit feet, not four; Wisdom no longer needs bottles o' enchanting.
		long feet = CharmRecipe.forCharm(helper.getLevel().getServer(), ModItems.BASIC_LUCK_CHARM).orElseThrow().shape().orElseThrow().ingredients().stream()
				.flatMap(java.util.Optional::stream).filter(ingredient -> ingredient.items().anyMatch(holder -> holder.value() == Items.RABBIT_FOOT)).count();
		helper.assertValueEqual(feet, 2L, "rabbit feet in Lucky");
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
	public void shrimpCharmTakesFragmentsAndEveryOtherCharm(GameTestHelper helper) {
		ServerPlayer player = TestSupport.survivalPlayer(helper);
		var recipe = CharmRecipe.forCharm(helper.getLevel().getServer(), ModItems.SHRIMP_CHARM).orElseThrow();
		helper.assertTrue(recipe.everyOtherCharm(), "the recipe doesn't ask for every other charm");
		helper.assertTrue(recipe.requires().stream().noneMatch(item -> item instanceof org.roview.randywinterclassic26.charm.CharmItem), "the recipe lists charms by name");
		ShrimpFragments.ALL.forEach(fragment -> ShrimpFragments.grant(player, fragment));
		helper.assertFalse(click(player, ModItems.SHRIMP_CHARM), "crafted owning no charms");
		// Every charm but one, however low its rarity: not enough.
		for (Item missing : List.of(ModItems.GROWTH_CHARM, ModItems.PHOENIX_CHARM, ModItems.BASIC_MINING_CHARM)) {
			ModItems.CHARMS.stream().filter(charm -> charm != ModItems.SHRIMP_CHARM).forEach(charm -> Charm.learn(player, charm));
			Charm.forget(player, missing);
			helper.assertFalse(click(player, ModItems.SHRIMP_CHARM), "crafted without " + missing);
		}
		// All of them, but a fragment short: not enough either.
		ModItems.CHARMS.stream().filter(charm -> charm != ModItems.SHRIMP_CHARM).forEach(charm -> Charm.learn(player, charm));
		ServerPlayer other = TestSupport.survivalPlayer(helper);
		ModItems.CHARMS.stream().filter(charm -> charm != ModItems.SHRIMP_CHARM).forEach(charm -> Charm.learn(other, charm));
		ShrimpFragments.ALL.subList(0, 3).forEach(fragment -> ShrimpFragments.grant(other, fragment));
		helper.assertFalse(click(other, ModItems.SHRIMP_CHARM), "three fragments aren't enough");
		helper.assertTrue(click(player, ModItems.SHRIMP_CHARM), "fragments and every other charm craft it");
		helper.assertTrue(Charm.owns(player, ModItems.PHOENIX_CHARM) && Charm.owns(player, ModItems.GROWTH_CHARM), "the charms are kept");
		helper.assertTrue(Charm.owns(player, ModItems.SHRIMP_CHARM), "Shrimp in the collection");
		helper.assertValueEqual(ShrimpFragments.of(player).size(), 4, "fragments are kept");
		TestSupport.remove(player);
		TestSupport.remove(other);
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

	/** Every charm and fragment has a readable 16x16 icon: a corrupt texture shows as the purple-and-black missing texture. */
	@GameTest(maxTicks = 10)
	public void everyItemHasAValidIcon(GameTestHelper helper) throws java.io.IOException {
		java.util.List<net.minecraft.world.item.Item> items = new java.util.ArrayList<>(ModItems.CHARMS);
		items.addAll(org.roview.randywinterclassic26.charm.ShrimpFragments.ALL);
		for (net.minecraft.world.item.Item item : items) {
			String id = net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(item).getPath();
			try (java.io.InputStream in = org.roview.randywinterclassic26.RandyWinterClassic26.class
					.getResourceAsStream("/assets/randywinterclassic26/textures/item/" + id + ".png")) {
				helper.assertTrue(in != null, id + " has no icon");
				java.awt.image.BufferedImage image = javax.imageio.ImageIO.read(in);
				helper.assertTrue(image != null && image.getWidth() == 16 && image.getHeight() == 16, id + " icon isn't a readable 16x16 PNG");
			}
		}
		helper.succeed();
	}
}
