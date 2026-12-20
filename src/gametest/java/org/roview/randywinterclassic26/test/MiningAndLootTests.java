package org.roview.randywinterclassic26.test;

import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.block.Blocks;

import org.roview.randywinterclassic26.item.ModItems;
import org.roview.randywinterclassic26.power.LuckPower;
import org.roview.randywinterclassic26.power.MiningPower;

/** Mining and Luck charms. */
public class MiningAndLootTests {
	private static int dropped(GameTestHelper helper, Item item) {
		int count = 0;
		for (ItemEntity entity : helper.getEntities(EntityTypes.ITEM)) {
			if (entity.getItem().is(item)) {
				count += entity.getItem().getCount();
			}
		}
		return count;
	}

	/** Break five diamond ores with an iron pickaxe while wearing {@code charm}; return diamonds dropped. */
	private static void breakOres(GameTestHelper helper, ServerPlayer player) {
		player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.IRON_PICKAXE));
		for (int x = 2; x < 7; x++) {
			BlockPos pos = new BlockPos(x, 1, 5);
			helper.setBlock(pos, Blocks.DIAMOND_ORE);
			player.gameMode.destroyBlock(helper.absolutePos(pos));
		}
	}

	@GameTest(maxTicks = 40)
	public void luckCharmMultipliesOreDrops(GameTestHelper helper) {
		TestSupport.floor(helper);
		ServerPlayer player = TestSupport.survivalPlayer(helper);
		TestSupport.equip(player, ModItems.SUPER_LUCK_CHARM);
		for (int round = 0; round < 4; round++) {
			breakOres(helper, player);
		}
		helper.runAfterDelay(2, () -> {
			int diamonds = dropped(helper, Items.DIAMOND);
			// Fortune is random: XX averages ~11 per ore (III ~2.2), so twenty ores rarely stray near 100.
			helper.assertTrue(diamonds > 100, "twenty ores with Fortune XX dropped only " + diamonds + " diamonds");
			TestSupport.remove(player);
			helper.succeed();
		});
	}

	@GameTest(maxTicks = 40)
	public void noCharmNoBonus(GameTestHelper helper) {
		TestSupport.floor(helper);
		ServerPlayer player = TestSupport.survivalPlayer(helper);
		breakOres(helper, player);
		helper.runAfterDelay(2, () -> {
			helper.assertValueEqual(dropped(helper, Items.DIAMOND), 5, "diamonds from five ores without a charm");
			TestSupport.remove(player);
			helper.succeed();
		});
	}

	@GameTest(maxTicks = 40)
	public void superMiningCharmGivesSilkTouchBareHanded(GameTestHelper helper) {
		TestSupport.floor(helper);
		ServerPlayer player = TestSupport.survivalPlayer(helper);
		TestSupport.equip(player, ModItems.SUPER_MINING_CHARM);
		BlockPos pos = new BlockPos(3, 1, 5);
		helper.setBlock(pos, Blocks.DIAMOND_ORE);
		player.gameMode.destroyBlock(helper.absolutePos(pos));
		helper.runAfterDelay(2, () -> {
			helper.assertValueEqual(dropped(helper, Items.DIAMOND_ORE), 1, "silk-touched diamond ore (bare hand)");
			helper.assertValueEqual(dropped(helper, Items.DIAMOND), 0, "loose diamonds");
			TestSupport.remove(player);
			helper.succeed();
		});
	}

	@GameTest
	public void superMiningIsInstant(GameTestHelper helper) {
		ServerPlayer player = TestSupport.survivalPlayer(helper);
		TestSupport.equip(player, ModItems.SUPER_MINING_CHARM);
		float speed = player.getDestroySpeed(Blocks.OBSIDIAN.defaultBlockState());
		helper.assertTrue(speed >= MiningPower.INSTANT_SPEED, "obsidian break speed " + speed);
		helper.assertTrue(player.hasCorrectToolForDrops(Blocks.OBSIDIAN.defaultBlockState()), "harvests obsidian bare-handed");
		TestSupport.remove(player);
		helper.succeed();
	}

	@GameTest
	public void luckCharmsGiveLooting(GameTestHelper helper) {
		ServerPlayer player = TestSupport.survivalPlayer(helper);
		var looting = helper.getLevel().registryAccess().lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(Enchantments.LOOTING);
		helper.assertValueEqual(EnchantmentHelper.getEnchantmentLevel(looting, player), 0, "looting without a charm");
		TestSupport.equip(player, ModItems.BASIC_LUCK_CHARM);
		helper.assertValueEqual(EnchantmentHelper.getEnchantmentLevel(looting, player), LuckPower.BASIC_LUCK_LEVEL, "looting with Basic Luck");
		TestSupport.unequipAll(player);
		TestSupport.equip(player, ModItems.SUPER_LUCK_CHARM);
		helper.assertValueEqual(EnchantmentHelper.getEnchantmentLevel(looting, player), LuckPower.SUPER_LUCK_LEVEL, "looting with Super Luck");
		TestSupport.remove(player);
		helper.succeed();
	}
}
