package org.roview.randywinterclassic26.test;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.Holder;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import org.roview.randywinterclassic26.charm.Charm;
import org.roview.randywinterclassic26.charm.CharmItem;
import org.roview.randywinterclassic26.charm.CharmMenu;
import org.roview.randywinterclassic26.item.ModItems;
import org.roview.randywinterclassic26.power.SatchelPower;
import org.roview.randywinterclassic26.recipe.CharmRecipe;

/** Every charm put through the same life, and random clicking to shake out duplication and crashes. */
public class SweepTests {
	/** Ticks each charm gets: worn, then relogged, then respawned, then taken off. */
	private static final int STEP = 8;

	private static void checkStats(GameTestHelper helper, ServerPlayer player, CharmItem charm, boolean worn, String when) {
		for (var entry : charm.wornModifiers().modifiers()) {
			AttributeInstance instance = player.getAttribute(entry.attribute());
			if (instance == null) {
				continue;
			}
			boolean has = instance.getModifiers().stream()
					.anyMatch(modifier -> modifier.id().equals(entry.modifier().id().withSuffix("_charm")));
			helper.assertTrue(has == worn, charm + " " + entry.modifier().id().getPath() + " " + when + ": applied=" + has);
		}
	}

	@GameTest(environment = "randywinterclassic26-test:alone_sweep_charms", maxTicks = 700, skyAccess = true)
	public void everyCharmSurvivesRelogRespawnAndRemoval(GameTestHelper helper) {
		TestSupport.floor(helper);
		ServerPlayer[] player = {TestSupport.player(helper, GameType.SURVIVAL, new Vec3(3.5, 1, 3.5))};
		List<String> failures = new ArrayList<>();
		float[] health = {0};
		int at = 1;
		for (CharmItem charm : ModItems.CHARMS) {
			helper.runAfterDelay(at, () -> TestSupport.equip(player[0], charm));
			helper.runAfterDelay(at + 2, () -> {
				helper.assertTrue(Charm.isWearing(player[0], charm), "not worn: " + charm);
				checkStats(helper, player[0], charm, true, "when put on");
				health[0] = player[0].getMaxHealth();
				player[0].setHealth(health[0]);
				player[0] = TestSupport.rejoin(helper, player[0]);
				helper.assertValueEqual(player[0].getHealth(), health[0], charm + " health straight after relog");
			});
			helper.runAfterDelay(at + 4, () -> {
				checkStats(helper, player[0], charm, true, "after relog");
				player[0].kill(helper.getLevel());
				player[0] = TestSupport.respawn(player[0], false, Entity.RemovalReason.KILLED);
				Vec3 back = helper.absoluteVec(new Vec3(3.5, 1, 3.5));
				player[0].teleportTo(back.x, back.y, back.z);
			});
			helper.runAfterDelay(at + 6, () -> {
				helper.assertTrue(Charm.isWearing(player[0], charm), "not worn after respawn: " + charm);
				checkStats(helper, player[0], charm, true, "after respawn");
				helper.assertValueEqual(player[0].getMaxHealth(), health[0], charm + " max health after respawn");
				TestSupport.unequipAll(player[0]);
			});
			helper.runAfterDelay(at + 7, () -> {
				checkStats(helper, player[0], charm, false, "after removal");
				helper.assertValueEqual(player[0].getMaxHealth(), 20.0F, charm + " max health after removal");
			});
			at += STEP;
		}
		helper.runAfterDelay(at, () -> {
			TestSupport.remove(player[0]);
			helper.succeed();
		});
	}

	@GameTest(environment = "randywinterclassic26-test:alone_sweep_fuzz", maxTicks = 40)
	public void everyRecipeCraftsOnceFromExactlyItsIngredients(GameTestHelper helper) {
		ServerPlayer player = TestSupport.survivalPlayer(helper);
		var server = helper.getLevel().getServer();
		helper.assertValueEqual(CharmRecipe.all(server).size(), ModItems.CHARMS.size(), "recipes");
		for (CharmRecipe recipe : CharmRecipe.all(server)) {
			player.getInventory().clearContent();
			recipe.shape().ifPresent(shape -> shape.ingredients().forEach(cell -> cell.ifPresent(ingredient ->
					player.getInventory().add(new ItemStack(ingredient.items().findFirst().orElseThrow())))));
			for (Item required : recipe.requires()) {
				Charm.learn(player, required);
				org.roview.randywinterclassic26.charm.ShrimpFragments.ALL.stream().filter(required::equals)
						.forEach(fragment -> org.roview.randywinterclassic26.charm.ShrimpFragments.grant(player, fragment));
			}
			if (recipe.everyOtherCharm()) {
				ModItems.CHARMS.stream().filter(charm -> charm != recipe.result()).forEach(charm -> Charm.learn(player, charm));
			}
			Charm.forget(player, recipe.result());
			helper.assertTrue(recipe.craft(player), "couldn't craft " + recipe.result());
			helper.assertTrue(player.getInventory().isEmpty(), "ingredients left over from " + recipe.result());
			helper.assertTrue(!recipe.craft(player), "crafted twice: " + recipe.result());
		}
		TestSupport.remove(player);
		helper.succeed();
	}

	private static final List<Item> FUZZ_ITEMS = List.of(Items.DIAMOND, Items.ENDER_PEARL, Items.SADDLE);

	private static int count(GameTestHelper helper, ServerPlayer player, Item item) {
		var menu = player.inventoryMenu;
		int count = 0;
		for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
			ItemStack stack = player.getInventory().getItem(i);
			count += stack.is(item) ? stack.getCount() : 0;
		}
		for (ItemStack stack : SatchelPower.contents(player)) {
			count += stack.is(item) ? stack.getCount() : 0;
		}
		for (int i = 1; i <= 4; i++) {
			ItemStack stack = menu.getSlot(i).getItem();
			count += stack.is(item) ? stack.getCount() : 0;
		}
		count += menu.getCarried().is(item) ? menu.getCarried().getCount() : 0;
		for (ItemEntity entity : helper.getLevel().getEntitiesOfClass(ItemEntity.class, AABB.ofSize(player.position(), 40, 40, 40))) {
			count += entity.getItem().is(item) ? entity.getItem().getCount() : 0;
		}
		return count;
	}

	@GameTest(environment = "randywinterclassic26-test:alone_sweep_fuzz", maxTicks = 100)
	public void randomClickingNeverDuplicatesOrLosesItems(GameTestHelper helper) {
		TestSupport.floor(helper);
		ServerPlayer player = TestSupport.player(helper, GameType.SURVIVAL, new Vec3(3.5, 1, 3.5));
		TestSupport.equip(player, ModItems.SUPER_SATCHEL_CHARM);
		Random random = new Random(20261219L);
		for (int i = 0; i < 40; i++) {
			Item item = FUZZ_ITEMS.get(random.nextInt(FUZZ_ITEMS.size()));
			player.getInventory().add(new ItemStack(item, 1 + random.nextInt(new ItemStack(item).getMaxStackSize())));
		}
		int[] start = FUZZ_ITEMS.stream().mapToInt(item -> count(helper, player, item)).toArray();
		var menu = player.inventoryMenu;
		ContainerInput[] inputs = ContainerInput.values();
		for (int click = 0; click < 6000; click++) {
			ContainerInput input = inputs[random.nextInt(inputs.length)];
			if (input == ContainerInput.CLONE) {
				continue;
			}
			int slot = random.nextInt(menu.slots.size());
			int button = input == ContainerInput.SWAP ? (random.nextInt(10) == 9 ? 40 : random.nextInt(9)) : random.nextInt(2);
			if (input == ContainerInput.QUICK_CRAFT) {
				// A whole drag: start, a few slots, end.
				int kind = random.nextInt(2);
				menu.clicked(-999, kind * 4, input, player);
				for (int i = 0; i < 4; i++) {
					menu.clicked(random.nextInt(menu.slots.size()), kind * 4 + 1, input, player);
				}
				menu.clicked(-999, kind * 4 + 2, input, player);
			} else {
				menu.clicked(slot, button, input, player);
			}
			// Now and then swap satchels or take it off, which spills what no longer fits.
			if (click % 500 == 499) {
				TestSupport.unequipAll(player);
				Item next = List.of(ModItems.BASIC_SATCHEL_CHARM, ModItems.SUPER_SATCHEL_CHARM)
						.get(random.nextInt(2));
				TestSupport.equip(player, next);
			}
			for (int i = 0; i < start.length; i++) {
				int now = count(helper, player, FUZZ_ITEMS.get(i));
				if (now != start[i]) {
					helper.assertValueEqual(now, start[i], "count of " + FUZZ_ITEMS.get(i) + " after click " + click + " " + input + " slot " + slot);
				}
			}
		}
		TestSupport.remove(player);
		helper.succeed();
	}

	@GameTest(environment = "randywinterclassic26-test:alone_sweep_fuzz", maxTicks = 200)
	public void randomCharmMenuClicksKeepTheLoadoutValid(GameTestHelper helper) {
		ServerPlayer player = TestSupport.survivalPlayer(helper);
		CharmMenu menu = new CharmMenu(7, player.getInventory());
		Random random = new Random(7L);
		ModItems.CHARMS.forEach(charm -> {
			if (random.nextBoolean()) {
				Charm.learn(player, charm);
			}
		});
		player.getInventory().add(new ItemStack(Items.DIAMOND, 64));
		for (int click = 0; click < 3000; click++) {
			int button = random.nextInt(50) == 0 ? random.nextInt(400) - 100
					: random.nextInt(20) == 0 ? CharmMenu.UNLOCK_BUTTON : CharmMenu.toggleButton(random.nextInt(ModItems.CHARMS.size()));
			menu.clickMenuButton(player, button);
			if (click == 1500) {
				player.setAttached(Charm.UNLOCKED_NOTCHES, Charm.NOTCHES);
			}
			var worn = Charm.equipped(player);
			helper.assertTrue(Charm.usedNotches(player) <= Charm.capacity(player), "over the notch budget");
			helper.assertValueEqual((int) worn.stream().map(Charm::family).distinct().count(), worn.size(), "families");
			helper.assertTrue(worn.stream().allMatch(charm -> Charm.owns(player, charm)), "wearing something unowned");
		}
		helper.assertValueEqual(player.getInventory().countItem(Items.DIAMOND), 63, "one diamond for the second notch");
		TestSupport.remove(player);
		helper.succeed();
	}
}
