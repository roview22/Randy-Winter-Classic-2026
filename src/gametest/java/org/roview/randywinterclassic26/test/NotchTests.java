package org.roview.randywinterclassic26.test;

import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.Vec3;

import org.roview.randywinterclassic26.emblem.Emblem;
import org.roview.randywinterclassic26.item.ModItems;

/** Notch budget, unlocking, the one-per-family rule and enforcement. */
public class NotchTests {
	@GameTest
	public void startsWithOneNotch(GameTestHelper helper) {
		ServerPlayer player = TestSupport.survivalPlayer(helper);
		helper.assertValueEqual(Emblem.capacity(player), 1, "starting notches");
		helper.assertTrue(Emblem.canEquip(player, 0, new ItemStack(ModItems.GROWTH_TOTEM)), "a Common (1 notch) totem fits");
		helper.assertFalse(Emblem.canEquip(player, 0, new ItemStack(ModItems.BASIC_SPEED_TOTEM)), "an Uncommon (2 notch) totem doesn't fit");
		helper.assertFalse(Emblem.canEquip(player, 0, new ItemStack(Items.DIAMOND)), "non-totems never fit");
		TestSupport.remove(player);
		helper.succeed();
	}

	@GameTest
	public void unlockSpendsTheRightItem(GameTestHelper helper) {
		ServerPlayer player = TestSupport.survivalPlayer(helper);
		helper.assertFalse(Emblem.tryUnlockNotch(player), "can't unlock without a diamond");
		player.getInventory().add(new ItemStack(Items.DIAMOND, 2));
		helper.assertTrue(Emblem.tryUnlockNotch(player), "unlock with a diamond");
		helper.assertValueEqual(Emblem.capacity(player), 2, "notches after one unlock");
		helper.assertValueEqual(player.getInventory().countItem(Items.DIAMOND), 1, "diamonds left");
		helper.assertFalse(Emblem.tryUnlockNotch(player), "notch 3 needs a nautilus shell, not a diamond");
		player.getInventory().add(new ItemStack(Items.NAUTILUS_SHELL));
		helper.assertTrue(Emblem.tryUnlockNotch(player), "unlock with a nautilus shell");
		helper.assertValueEqual(Emblem.capacity(player), 3, "notches after two unlocks");
		TestSupport.remove(player);
		helper.succeed();
	}

	@GameTest
	public void unlocksStopAtNine(GameTestHelper helper) {
		ServerPlayer player = TestSupport.player(helper, GameType.CREATIVE, new Vec3(1.5, 1, 1.5));
		for (int i = 0; i < 20; i++) {
			Emblem.tryUnlockNotch(player);
		}
		helper.assertValueEqual(Emblem.capacity(player), Emblem.NOTCHES, "notches after unlocking everything (free in creative)");
		helper.assertTrue(Emblem.nextUnlockCost(player) == null, "nothing left to unlock");
		TestSupport.remove(player);
		helper.succeed();
	}

	@GameTest
	public void oneTotemPerFamily(GameTestHelper helper) {
		ServerPlayer player = TestSupport.survivalPlayer(helper);
		TestSupport.equip(player, ModItems.SPEED_TOTEM);
		helper.assertFalse(Emblem.canEquip(player, 1, new ItemStack(ModItems.SUPER_SPEED_TOTEM)), "Super Speed next to Speed");
		helper.assertFalse(Emblem.canEquip(player, 1, new ItemStack(ModItems.BASIC_SPEED_TOTEM)), "Basic Speed next to Speed");
		helper.assertTrue(Emblem.canEquip(player, 0, new ItemStack(ModItems.SUPER_SPEED_TOTEM)), "swapping Speed for Super Speed in the same slot");
		helper.assertTrue(Emblem.canEquip(player, 1, new ItemStack(ModItems.STRENGTH_TOTEM)), "a different family");
		TestSupport.remove(player);
		helper.succeed();
	}

	@GameTest
	public void budgetIsEnforcedWhenEquipping(GameTestHelper helper) {
		ServerPlayer player = TestSupport.survivalPlayer(helper);
		TestSupport.equip(player, ModItems.SUPER_MINING_TOTEM, ModItems.SUPER_LUCK_TOTEM);
		helper.assertValueEqual(Emblem.usedNotches(player, -1), 8, "two Epics use 8 notches");
		helper.assertFalse(Emblem.canEquip(player, 2, new ItemStack(ModItems.STRENGTH_TOTEM)), "a Rare doesn't fit in the last notch");
		helper.assertTrue(Emblem.canEquip(player, 2, new ItemStack(ModItems.MAGNET_TOTEM)), "a Common fits in the last notch");
		helper.assertFalse(Emblem.canEquip(player, 2, new ItemStack(ModItems.SHRIMP_TOTEM)), "the Shrimp Totem needs all nine");
		TestSupport.unequipAll(player);
		helper.assertTrue(Emblem.canEquip(player, 0, new ItemStack(ModItems.SHRIMP_TOTEM)), "the Shrimp Totem alone fits");
		TestSupport.remove(player);
		helper.succeed();
	}

	@GameTest(maxTicks = 40)
	public void overBudgetTotemsGoBackToInventory(GameTestHelper helper) {
		ServerPlayer player = TestSupport.survivalPlayer(helper);
		// Equipped behind the menu's back (e.g. from before notches had to be unlocked).
		Emblem.set(player, 0, new ItemStack(ModItems.STRENGTH_TOTEM));
		helper.runAfterDelay(3, () -> {
			helper.assertTrue(Emblem.get(player, 0).isEmpty(), "over-budget totem unequipped");
			helper.assertValueEqual(player.getInventory().countItem(ModItems.STRENGTH_TOTEM), 1, "totem returned to inventory");
			TestSupport.remove(player);
			helper.succeed();
		});
	}
}
