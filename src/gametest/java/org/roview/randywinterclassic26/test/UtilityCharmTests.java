package org.roview.randywinterclassic26.test;

import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.level.storage.TagValueOutput;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import org.roview.randywinterclassic26.item.ModItems;
import org.roview.randywinterclassic26.power.EnderChestPower;
import org.roview.randywinterclassic26.power.SatchelPower;

/** The Satiety, Tide, Infinity, Veinminer, Ender Chest and Satchel charms. */
public class UtilityCharmTests {
	private static ServerPlayer player(GameTestHelper helper) {
		TestSupport.floor(helper);
		return TestSupport.player(helper, GameType.SURVIVAL, new Vec3(3.5, 1, 3.5));
	}

	private static void done(GameTestHelper helper, ServerPlayer player) {
		TestSupport.remove(player);
		helper.succeed();
	}

	private static int dropped(GameTestHelper helper, Vec3 at, net.minecraft.world.item.Item item) {
		return helper.getLevel().getEntitiesOfClass(ItemEntity.class, AABB.ofSize(at, 16, 16, 16), e -> e.getItem().is(item))
				.stream().mapToInt(e -> e.getItem().getCount()).sum();
	}

	@GameTest(maxTicks = 40)
	public void satietyKeepsTheBarFull(GameTestHelper helper) {
		ServerPlayer player = player(helper);
		player.getFoodData().setFoodLevel(5);
		helper.runAfterDelay(3, () -> {
			helper.assertValueEqual(player.getFoodData().getFoodLevel(), 5, "food without the charm (control)");
			TestSupport.equip(player, ModItems.SATIETY_CHARM);
			helper.runAfterDelay(3, () -> {
				helper.assertValueEqual(player.getFoodData().getFoodLevel(), 20, "food");
				done(helper, player);
			});
		});
	}

	@GameTest(maxTicks = 80)
	public void tideOnlyWorksInWater(GameTestHelper helper) {
		ServerPlayer player = player(helper);
		// Fake players only notice water when ticked.
		helper.onEachTick(() -> {
			if (!player.isRemoved()) {
				player.doTick();
			}
		});
		TestSupport.equip(player, ModItems.TIDE_CHARM);
		helper.runAfterDelay(15, () -> {
			helper.assertFalse(player.hasEffect(MobEffects.STRENGTH), "strength on dry land");
			for (int y = 1; y <= 2; y++) {
				helper.setBlock(3, y, 3, Blocks.WATER);
			}
			player.setAirSupply(5);
			helper.runAfterDelay(25, () -> {
				helper.assertTrue(player.hasEffect(MobEffects.STRENGTH) && player.hasEffect(MobEffects.RESISTANCE), "no effects in water");
				// Our test ticks the player after the charm refills, so one tick of air may be gone.
				helper.assertTrue(player.getAirSupply() >= player.getMaxAirSupply() - 1, "air " + player.getAirSupply());
				done(helper, player);
			});
		});
	}

	@GameTest(maxTicks = 60)
	public void infinityGivesBackYourOwnExperience(GameTestHelper helper) {
		ServerPlayer player = player(helper);
		player.giveExperienceLevels(7);
		TestSupport.equip(player, ModItems.INFINITY_CHARM);
		helper.runAfterDelay(3, () -> {
			helper.assertTrue(player.experienceLevel > 9000, "level " + player.experienceLevel);
			player.giveExperienceLevels(-30);
			player.giveExperiencePoints(5);
			helper.runAfterDelay(3, () -> {
				helper.assertTrue(player.experienceLevel > 9000, "not refilled after spending");
				TestSupport.unequipAll(player);
				helper.runAfterDelay(3, () -> {
					helper.assertValueEqual(player.experienceLevel, 7, "own level back");
					helper.assertTrue(player.experienceProgress > 0, "points gained while worn were lost");
					done(helper, player);
				});
			});
		});
	}

	@GameTest(environment = "randywinterclassic26-test:alone_infinity_dies", maxTicks = 60)
	public void infinityDropsOnlyYourOwnExperience(GameTestHelper helper) {
		ServerPlayer player = player(helper);
		player.giveExperienceLevels(3);
		TestSupport.equip(player, ModItems.INFINITY_CHARM);
		helper.runAfterDelay(5, () -> {
			Vec3 spot = player.position();
			player.kill(helper.getLevel());
			helper.runAfterDelay(2, () -> {
				int orbs = helper.getLevel().getEntitiesOfClass(ExperienceOrb.class, AABB.ofSize(spot, 16, 16, 16))
						.stream().mapToInt(ExperienceOrb::getValue).sum();
				helper.assertTrue(orbs > 0 && orbs <= 21, "dropped " + orbs + " experience for 3 levels");
				done(helper, player);
			});
		});
	}

	@GameTest(maxTicks = 40)
	public void veinminerTakesTheVeinWhenSneaking(GameTestHelper helper) {
		ServerPlayer player = player(helper);
		player.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, new ItemStack(Items.DIAMOND_PICKAXE));
		for (int y = 1; y <= 4; y++) {
			helper.setBlock(5, y, 3, Blocks.IRON_ORE);
			helper.setBlock(1, y, 3, Blocks.STONE);
		}
		TestSupport.equip(player, ModItems.VEINMINER_CHARM);
		BlockPos ore = helper.absolutePos(new BlockPos(5, 1, 3));
		player.gameMode.destroyBlock(ore);
		helper.assertBlockPresent(Blocks.IRON_ORE, new BlockPos(5, 2, 3));
		helper.setBlock(5, 1, 3, Blocks.IRON_ORE);
		player.setShiftKeyDown(true);
		player.gameMode.destroyBlock(helper.absolutePos(new BlockPos(1, 1, 3)));
		helper.assertBlockPresent(Blocks.STONE, new BlockPos(1, 2, 3));
		player.gameMode.destroyBlock(ore);
		for (int y = 1; y <= 4; y++) {
			helper.assertBlockPresent(Blocks.AIR, new BlockPos(5, y, 3));
		}
		done(helper, player);
	}

	@GameTest(maxTicks = 40)
	public void enderChestNeedsTheCharm(GameTestHelper helper) {
		ServerPlayer player = player(helper);
		helper.assertFalse(EnderChestPower.open(player), "opened without the charm (control)");
		TestSupport.equip(player, ModItems.ENDER_CHEST_CHARM);
		helper.assertTrue(EnderChestPower.open(player) && player.containerMenu instanceof ChestMenu, "didn't open");
		done(helper, player);
	}

	@GameTest(maxTicks = 40)
	public void satchelTakesOverflowAndShiftClicks(GameTestHelper helper) {
		ServerPlayer player = player(helper);
		for (int i = 0; i < 36; i++) {
			player.getInventory().setItem(i, new ItemStack(Items.STONE, 64));
		}
		ItemEntity item = helper.spawnItem(Items.DIRT, new Vec3(3.5, 1, 3.5));
		item.setNoPickUpDelay();
		item.playerTouch(player);
		helper.assertTrue(item.isAlive(), "picked up with a full inventory (control)");
		TestSupport.equip(player, ModItems.BASIC_SATCHEL_CHARM);
		item.playerTouch(player);
		helper.assertTrue(SatchelPower.contents(player).getFirst().is(Items.DIRT), "overflow didn't go into the satchel");
		player.inventoryMenu.quickMoveStack(player, 9);
		helper.assertTrue(SatchelPower.contents(player).get(1).is(Items.STONE) && player.getInventory().getItem(9).isEmpty(), "shift-click");
		done(helper, player);
	}

	@GameTest(environment = "randywinterclassic26-test:alone_satchel_drops", maxTicks = 80)
	public void satchelSpillsWhenTakenOffOrOnDeath(GameTestHelper helper) {
		ServerPlayer player = player(helper);
		TestSupport.equip(player, ModItems.BASIC_SATCHEL_CHARM);
		SatchelPower.contents(player).set(0, new ItemStack(Items.DIAMOND, 3));
		helper.runAfterDelay(3, () -> {
			Vec3 spot = player.position();
			TestSupport.unequipAll(player);
			helper.runAfterDelay(2, () -> {
				helper.assertValueEqual(dropped(helper, spot, Items.DIAMOND), 3, "dropped on taking it off");
				helper.assertTrue(SatchelPower.contents(player).getFirst().isEmpty(), "still in the satchel");
				TestSupport.equip(player, ModItems.BASIC_SATCHEL_CHARM);
				SatchelPower.contents(player).set(0, new ItemStack(Items.EMERALD, 2));
				player.kill(helper.getLevel());
				helper.runAfterDelay(2, () -> {
					helper.assertValueEqual(dropped(helper, spot, Items.EMERALD), 2, "dropped on death");
					done(helper, player);
				});
			});
		});
	}

	@GameTest(maxTicks = 40)
	public void keepsakeKeepsTheSatchel(GameTestHelper helper) {
		ServerPlayer player = player(helper);
		TestSupport.equip(player, ModItems.BASIC_SATCHEL_CHARM, ModItems.KEEPSAKE_CHARM);
		SatchelPower.contents(player).set(0, new ItemStack(Items.GOLD_INGOT, 4));
		player.kill(helper.getLevel());
		ServerPlayer again = helper.getLevel().getServer().getPlayerList().respawn(player, false, Entity.RemovalReason.KILLED);
		helper.runAfterDelay(3, () -> {
			helper.assertValueEqual(SatchelPower.contents(again).getFirst().getCount(), 4, "kept");
			done(helper, again);
		});
	}

	@GameTest(maxTicks = 60)
	public void satchelAndExperienceSurviveASave(GameTestHelper helper) {
		ServerPlayer player = player(helper);
		player.giveExperienceLevels(4);
		TestSupport.equip(player, ModItems.BASIC_SATCHEL_CHARM, ModItems.INFINITY_CHARM);
		// An enchanted item: its data needs the server's registries to be read back.
		ItemStack sword = new ItemStack(Items.DIAMOND_SWORD);
		sword.enchant(helper.getLevel().registryAccess().lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(Enchantments.SHARPNESS), 3);
		SatchelPower.contents(player).set(5, sword.copy());
		helper.runAfterDelay(3, () -> {
			TagValueOutput output = TagValueOutput.createWithContext(ProblemReporter.DISCARDING, helper.getLevel().registryAccess());
			player.saveWithoutId(output);
			ServerPlayer loaded = TestSupport.player(helper, GameType.SURVIVAL, new Vec3(5.5, 1, 5.5));
			loaded.load(TagValueInput.create(ProblemReporter.DISCARDING, helper.getLevel().registryAccess(), output.buildResult()));
			helper.assertTrue(ItemStack.matches(SatchelPower.contents(loaded).get(5), sword), "satchel item not saved");
			TestSupport.unequipAll(loaded);
			helper.runAfterDelay(3, () -> {
				helper.assertValueEqual(loaded.experienceLevel, 4, "set-aside level");
				TestSupport.remove(player);
				done(helper, loaded);
			});
		});
	}
}
