package org.roview.randywinterclassic26.test;

import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.Vec3;

import org.roview.randywinterclassic26.charm.Charm;
import org.roview.randywinterclassic26.item.ModItems;

/** Notch budget, unlocking, the one-per-family rule and enforcement. */
public class NotchTests {
	@GameTest
	public void startsWithOneNotch(GameTestHelper helper) {
		ServerPlayer player = TestSupport.survivalPlayer(helper);
		helper.assertValueEqual(Charm.capacity(player), 1, "starting notches");
		helper.assertTrue(Charm.canEquip(player, 0, new ItemStack(ModItems.GROWTH_CHARM)), "a Common (1 notch) charm fits");
		helper.assertFalse(Charm.canEquip(player, 0, new ItemStack(ModItems.BASIC_SPEED_CHARM)), "an Uncommon (2 notch) charm doesn't fit");
		helper.assertFalse(Charm.canEquip(player, 0, new ItemStack(Items.DIAMOND)), "non-charms never fit");
		TestSupport.remove(player);
		helper.succeed();
	}

	@GameTest
	public void unlockSpendsTheRightItem(GameTestHelper helper) {
		ServerPlayer player = TestSupport.survivalPlayer(helper);
		helper.assertFalse(Charm.tryUnlockNotch(player), "can't unlock without a diamond");
		player.getInventory().add(new ItemStack(Items.DIAMOND, 2));
		helper.assertTrue(Charm.tryUnlockNotch(player), "unlock with a diamond");
		helper.assertValueEqual(Charm.capacity(player), 2, "notches after one unlock");
		helper.assertValueEqual(player.getInventory().countItem(Items.DIAMOND), 1, "diamonds left");
		helper.assertFalse(Charm.tryUnlockNotch(player), "notch 3 needs a nautilus shell, not a diamond");
		player.getInventory().add(new ItemStack(Items.NAUTILUS_SHELL));
		helper.assertTrue(Charm.tryUnlockNotch(player), "unlock with a nautilus shell");
		helper.assertValueEqual(Charm.capacity(player), 3, "notches after two unlocks");
		TestSupport.remove(player);
		helper.succeed();
	}

	@GameTest
	public void unlocksStopAtNine(GameTestHelper helper) {
		ServerPlayer player = TestSupport.player(helper, GameType.CREATIVE, new Vec3(1.5, 1, 1.5));
		for (int i = 0; i < 20; i++) {
			Charm.tryUnlockNotch(player);
		}
		helper.assertValueEqual(Charm.capacity(player), Charm.NOTCHES, "notches after unlocking everything (free in creative)");
		helper.assertTrue(Charm.nextUnlockCost(player) == null, "nothing left to unlock");
		TestSupport.remove(player);
		helper.succeed();
	}

	@GameTest
	public void oneCharmPerFamily(GameTestHelper helper) {
		ServerPlayer player = TestSupport.survivalPlayer(helper);
		TestSupport.equip(player, ModItems.SPEED_CHARM);
		helper.assertFalse(Charm.canEquip(player, 1, new ItemStack(ModItems.SUPER_SPEED_CHARM)), "Super Speed next to Speed");
		helper.assertFalse(Charm.canEquip(player, 1, new ItemStack(ModItems.BASIC_SPEED_CHARM)), "Basic Speed next to Speed");
		helper.assertTrue(Charm.canEquip(player, 0, new ItemStack(ModItems.SUPER_SPEED_CHARM)), "swapping Speed for Super Speed in the same slot");
		helper.assertTrue(Charm.canEquip(player, 1, new ItemStack(ModItems.STRENGTH_CHARM)), "a different family");
		TestSupport.remove(player);
		helper.succeed();
	}

	@GameTest
	public void budgetIsEnforcedWhenEquipping(GameTestHelper helper) {
		ServerPlayer player = TestSupport.survivalPlayer(helper);
		TestSupport.equip(player, ModItems.SUPER_MINING_CHARM, ModItems.SUPER_LUCK_CHARM);
		helper.assertValueEqual(Charm.usedNotches(player, -1), 8, "two Epics use 8 notches");
		helper.assertFalse(Charm.canEquip(player, 2, new ItemStack(ModItems.STRENGTH_CHARM)), "a Rare doesn't fit in the last notch");
		helper.assertTrue(Charm.canEquip(player, 2, new ItemStack(ModItems.MAGNET_CHARM)), "a Common fits in the last notch");
		helper.assertFalse(Charm.canEquip(player, 2, new ItemStack(ModItems.SHRIMP_CHARM)), "the Shrimp Charm needs all nine");
		TestSupport.unequipAll(player);
		helper.assertTrue(Charm.canEquip(player, 0, new ItemStack(ModItems.SHRIMP_CHARM)), "the Shrimp Charm alone fits");
		TestSupport.remove(player);
		helper.succeed();
	}

	@GameTest(maxTicks = 40)
	public void overBudgetCharmsGoBackToInventory(GameTestHelper helper) {
		ServerPlayer player = TestSupport.survivalPlayer(helper);
		// Equipped behind the menu's back (e.g. from before notches had to be unlocked).
		Charm.set(player, 0, new ItemStack(ModItems.STRENGTH_CHARM));
		helper.runAfterDelay(3, () -> {
			helper.assertTrue(Charm.get(player, 0).isEmpty(), "over-budget charm unequipped");
			helper.assertValueEqual(player.getInventory().countItem(ModItems.STRENGTH_CHARM), 1, "charm returned to inventory");
			TestSupport.remove(player);
			helper.succeed();
		});
	}
}
