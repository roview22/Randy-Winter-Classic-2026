package org.roview.randywinterclassic26.test;

import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

import org.roview.randywinterclassic26.item.ModItems;

/** The 1-notch Common charms. */
public class CommonCharmTests {
	@GameTest
	public void wisdomBoostsXp(GameTestHelper helper) {
		ServerPlayer player = TestSupport.survivalPlayer(helper);
		TestSupport.equip(player, ModItems.WISDOM_CHARM);
		player.giveExperiencePoints(100);
		helper.assertValueEqual(player.totalExperience, 125, "total XP after gaining 100");
		TestSupport.remove(player);
		helper.succeed();
	}

	private static int foodAfterExhaustion(ServerPlayer player, float exhaustion) {
		player.getFoodData().setFoodLevel(20);
		player.getFoodData().setSaturation(0.0F);
		player.causeFoodExhaustion(exhaustion);
		player.getFoodData().tick(player);
		return player.getFoodData().getFoodLevel();
	}

	/** Food left after one dose of exhaustion, measured on a fresh player (leftover exhaustion carries over). */
	private static int foodAfter(GameTestHelper helper, float exhaustion, boolean sprinting, net.minecraft.world.item.Item... charms) {
		ServerPlayer player = TestSupport.survivalPlayer(helper);
		TestSupport.equip(player, charms);
		player.setSprinting(sprinting);
		int food = foodAfterExhaustion(player, exhaustion);
		TestSupport.remove(player);
		return food;
	}

	@GameTest
	public void hearthAndSprinterSlowHunger(GameTestHelper helper) {
		helper.assertValueEqual(foodAfter(helper, 5.0F, false), 19, "food without a charm (control)");
		helper.assertValueEqual(foodAfter(helper, 5.0F, false, ModItems.HEARTH_CHARM), 20, "food with Hearth (5 exhaustion becomes 3.5)");
		helper.assertValueEqual(foodAfter(helper, 7.0F, true, ModItems.SPRINTER_CHARM), 20, "food with Sprinter while sprinting (7 becomes 3.5)");
		helper.assertValueEqual(foodAfter(helper, 5.0F, false, ModItems.SPRINTER_CHARM), 19, "Sprinter does nothing while walking");
		helper.succeed();
	}

	@GameTest(maxTicks = 40)
	public void nightEyeComesAndGoesWithoutTouchingPotions(GameTestHelper helper) {
		ServerPlayer player = TestSupport.survivalPlayer(helper);
		TestSupport.equip(player, ModItems.NIGHT_EYE_CHARM);
		helper.runAfterDelay(2, () -> {
			MobEffectInstance effect = player.getEffect(MobEffects.NIGHT_VISION);
			helper.assertTrue(effect != null && !effect.showIcon(), "hidden Night Vision while worn");
			TestSupport.unequipAll(player);
			helper.runAfterDelay(2, () -> {
				helper.assertTrue(player.getEffect(MobEffects.NIGHT_VISION) == null, "Night Vision removed after unequipping");
				// A real potion must survive putting the charm on and off.
				player.addEffect(new MobEffectInstance(MobEffects.NIGHT_VISION, 3600));
				TestSupport.equip(player, ModItems.NIGHT_EYE_CHARM);
				TestSupport.unequipAll(player);
				helper.runAfterDelay(2, () -> {
					helper.assertTrue(player.getEffect(MobEffects.NIGHT_VISION) != null, "a potion's Night Vision was removed");
					TestSupport.remove(player);
					helper.succeed();
				});
			});
		});
	}

	@GameTest(maxTicks = 40)
	public void lanternLightFollowsAndCleansUp(GameTestHelper helper) {
		TestSupport.floor(helper);
		ServerPlayer player = TestSupport.survivalPlayer(helper);
		BlockPos head = BlockPos.containing(player.getEyePosition());
		BlockPos feet = player.blockPosition();
		TestSupport.equip(player, ModItems.LANTERN_CHARM);
		helper.runAfterDelay(2, () -> {
			var level = helper.getLevel();
			helper.assertTrue(level.getBlockState(head).is(Blocks.LIGHT) || level.getBlockState(feet).is(Blocks.LIGHT), "no light block placed");
			TestSupport.unequipAll(player);
			helper.runAfterDelay(2, () -> {
				helper.assertFalse(level.getBlockState(head).is(Blocks.LIGHT) || level.getBlockState(feet).is(Blocks.LIGHT), "light block left behind");
				TestSupport.remove(player);
				helper.succeed();
			});
		});
	}

	@GameTest(maxTicks = 60)
	public void magnetPullsItems(GameTestHelper helper) {
		TestSupport.floor(helper);
		ServerPlayer player = TestSupport.survivalPlayer(helper);
		TestSupport.equip(player, ModItems.MAGNET_CHARM);
		Vec3 start = helper.absoluteVec(new Vec3(6.5, 1, 1.5));
		ItemEntity item = new ItemEntity(helper.getLevel(), start.x, start.y, start.z, new ItemStack(Items.COBBLESTONE));
		helper.getLevel().addFreshEntity(item);
		double startDistance = item.distanceTo(player);
		helper.succeedWhen(() -> {
			helper.assertTrue(item.isRemoved() || item.distanceTo(player) < startDistance - 2.0, "item not pulled in");
			TestSupport.remove(player);
		});
	}

	@GameTest(maxTicks = 40)
	public void featherAndGillStats(GameTestHelper helper) {
		ServerPlayer player = TestSupport.survivalPlayer(helper);
		TestSupport.equip(player, ModItems.FEATHER_CHARM, ModItems.GILL_CHARM);
		helper.runAfterDelay(2, () -> {
			helper.assertValueEqual(player.getAttributeValue(Attributes.FALL_DAMAGE_MULTIPLIER), 0.5, "fall damage multiplier");
			helper.assertValueEqual(player.getAttributeValue(Attributes.OXYGEN_BONUS), 2.0, "oxygen bonus");
			helper.assertValueEqual(player.getAttributeValue(Attributes.SUBMERGED_MINING_SPEED), 1.0, "underwater mining speed");
			TestSupport.remove(player);
			helper.succeed();
		});
	}
}
