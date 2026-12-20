package org.roview.randywinterclassic26.test;

import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

import org.roview.randywinterclassic26.item.ModItems;

/** Dropped charms and Shrimp Fragments never despawn and can't be destroyed. */
public class TreasureTests {
	private static void check(GameTestHelper helper, Item item) {
		Vec3 pos = helper.absoluteVec(new Vec3(3.5, 2, 3.5));
		ItemEntity entity = new ItemEntity(helper.getLevel(), pos.x, pos.y, pos.z, new ItemStack(item));
		helper.getLevel().addFreshEntity(entity);
		helper.runAfterDelay(2, () -> {
			helper.assertFalse(entity.hurtServer(helper.getLevel(), entity.damageSources().lava(), 100.0F), "lava hurt " + item);
			helper.assertFalse(entity.hurtServer(helper.getLevel(), entity.damageSources().explosion(null, null), 100.0F), "explosion hurt " + item);
			helper.assertTrue(entity.isAlive(), item + " was destroyed");
			helper.assertTrue(entity.getAge() < 0, item + " will despawn (age " + entity.getAge() + ")");
			helper.succeed();
		});
	}

	@GameTest(maxTicks = 20)
	public void droppedCharmsAreProtected(GameTestHelper helper) {
		check(helper, ModItems.SUPER_STRENGTH_CHARM);
	}

	@GameTest(maxTicks = 20)
	public void droppedFragmentsAreProtected(GameTestHelper helper) {
		check(helper, ModItems.SHRIMP_FRAGMENT_HEAD);
	}
}
