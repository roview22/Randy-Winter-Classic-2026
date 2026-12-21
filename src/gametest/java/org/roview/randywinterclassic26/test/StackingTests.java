package org.roview.randywinterclassic26.test;

import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.monster.zombie.Husk;
import net.minecraft.world.entity.projectile.arrow.Arrow;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

import org.roview.randywinterclassic26.item.ModItems;

/** Charms that can be worn together must work together. Each test wears a pair (or more) and checks both effects. */
public class StackingTests {
	private static final String ISOLATED = "randywinterclassic26-test:isolated";
	private static final String LONG_RANGE = "randywinterclassic26-test:long_range";

	private static boolean hurt(Husk husk) {
		return husk.getHealth() < husk.getMaxHealth() || husk.isDeadOrDying();
	}

	/** Homing steers the bolt into the first husk, and Explosive makes it blast the second one standing beside it. */
	@GameTest(environment = ISOLATED, structure = LONG_RANGE, maxTicks = 80)
	public void homingAndExplosiveArrowsWorkTogether(GameTestHelper helper) {
		ServerPlayer player = TestSupport.player(helper, GameType.CREATIVE, new Vec3(1.5, 1, 1.5));
		TestSupport.equip(player, ModItems.HOMING_CHARM, ModItems.EXPLOSIVE_ARROW_CHARM);
		Husk aimed = husk(helper, 4.5, 16.0);
		Husk beside = husk(helper, 4.5, 18.0);
		Arrow arrow = new Arrow(helper.getLevel(), player, new ItemStack(Items.ARROW), new ItemStack(Items.CROSSBOW));
		Vec3 pos = helper.absoluteVec(new Vec3(1.5, 2.0, 1.5));
		arrow.setPos(pos.x, pos.y, pos.z);
		arrow.shoot(0, 0.1, 1, 1.5F, 0.0F);
		helper.getLevel().addFreshEntity(arrow);
		helper.succeedWhen(() -> {
			helper.assertTrue(hurt(aimed), "the homing, exploding arrow missed its target");
			helper.assertTrue(hurt(beside), "no area damage from the explosion");
			helper.assertTrue(arrow.isRemoved(), "the arrow didn't explode");
		});
	}

	private static Husk husk(GameTestHelper helper, double x, double z) {
		Husk husk = helper.spawn(EntityTypes.HUSK, new Vec3(x, 1, z));
		husk.setNoAi(true);
		return husk;
	}

	/** Keepsake keeps the wearer's own experience even while Infinity holds the level at 9999. */
	@GameTest(environment = "randywinterclassic26-test:alone_stacking_infinity_keepsake", maxTicks = 60)
	public void infinityAndKeepsakeKeepTheRealExperience(GameTestHelper helper) {
		ServerPlayer player = TestSupport.player(helper, GameType.SURVIVAL, new Vec3(3.5, 1, 3.5));
		player.giveExperienceLevels(7);
		TestSupport.equip(player, ModItems.INFINITY_CHARM, ModItems.KEEPSAKE_CHARM);
		helper.runAfterDelay(3, () -> {
			player.kill(helper.getLevel());
			ServerPlayer again = TestSupport.respawn(player, false, Entity.RemovalReason.KILLED);
			helper.runAfterDelay(5, () -> {
				TestSupport.unequipAll(again);
				helper.runAfterDelay(3, () -> {
					helper.assertValueEqual(again.experienceLevel, 7, "real level after dying with both charms");
					TestSupport.remove(again);
					helper.succeed();
				});
			});
		});
	}

	/** Sneak-mining a vein with Super Mining on: the whole vein goes, with every drop. */
	@GameTest(maxTicks = 40)
	public void veinminerAndSuperMiningTakeTheWholeVein(GameTestHelper helper) {
		ServerPlayer player = TestSupport.player(helper, GameType.SURVIVAL, new Vec3(3.5, 1, 3.5));
		for (int y = 1; y <= 4; y++) {
			helper.setBlock(5, y, 3, Blocks.IRON_ORE);
		}
		TestSupport.equip(player, ModItems.VEINMINER_CHARM, ModItems.SUPER_MINING_CHARM);
		player.setShiftKeyDown(true);
		player.gameMode.destroyBlock(helper.absolutePos(new BlockPos(5, 1, 3)));
		for (int y = 1; y <= 4; y++) {
			helper.assertBlockPresent(Blocks.AIR, new BlockPos(5, y, 3));
		}
		TestSupport.remove(player);
		helper.succeed();
	}

	private static int dropped(GameTestHelper helper, net.minecraft.world.item.Item item) {
		return helper.getLevel().getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class,
				new net.minecraft.world.phys.AABB(helper.absolutePos(BlockPos.ZERO)).inflate(12)).stream()
				.filter(entity -> entity.getItem().is(item)).mapToInt(entity -> entity.getItem().getCount()).sum();
	}

	/** Super Mining alone: Silk Touch everywhere. With Dream Luck too: Fortune on ores, Silk Touch on stone. */
	@GameTest(maxTicks = 40)
	public void silkTouchAndFortuneShareTheWork(GameTestHelper helper) {
		TestSupport.floor(helper);
		ServerPlayer control = TestSupport.player(helper, GameType.SURVIVAL, new Vec3(3.5, 1, 3.5));
		TestSupport.equip(control, ModItems.SUPER_MINING_CHARM);
		helper.setBlock(5, 1, 3, Blocks.IRON_ORE);
		control.gameMode.destroyBlock(helper.absolutePos(new BlockPos(5, 1, 3)));
		helper.assertTrue(dropped(helper, Items.IRON_ORE) == 1 && dropped(helper, Items.RAW_IRON) == 0, "Silk Touch alone didn't give the ore block (control)");
		TestSupport.remove(control);

		ServerPlayer player = TestSupport.player(helper, GameType.SURVIVAL, new Vec3(3.5, 1, 6.5));
		TestSupport.equip(player, ModItems.SUPER_MINING_CHARM, ModItems.SUPER_LUCK_CHARM);
		// Eight ores: one Fortune roll can come up as a single item, eight in a row practically never do.
		for (int x = 4; x < 8; x++) {
			for (int z = 6; z < 8; z++) {
				helper.setBlock(x, 1, z, Blocks.IRON_ORE);
			}
		}
		helper.setBlock(5, 2, 6, Blocks.STONE);
		for (int x = 4; x < 8; x++) {
			for (int z = 6; z < 8; z++) {
				player.gameMode.destroyBlock(helper.absolutePos(new BlockPos(x, 1, z)));
			}
		}
		player.gameMode.destroyBlock(helper.absolutePos(new BlockPos(5, 2, 6)));
		helper.assertTrue(dropped(helper, Items.RAW_IRON) > 8, "Fortune didn't apply to the ores: " + dropped(helper, Items.RAW_IRON));
		helper.assertTrue(dropped(helper, Items.STONE) == 1 && dropped(helper, Items.COBBLESTONE) == 0, "Silk Touch didn't apply to the stone");
		TestSupport.remove(player);
		helper.succeed();
	}

	/** The Magnet pulls an item in, and a full inventory sends it into the Satchel. */
	@GameTest(maxTicks = 80)
	public void magnetFeedsTheSatchel(GameTestHelper helper) {
		TestSupport.floor(helper);
		ServerPlayer player = TestSupport.survivalPlayer(helper);
		for (int i = 0; i < 36; i++) {
			player.getInventory().setItem(i, new ItemStack(Items.STONE, 64));
		}
		TestSupport.equip(player, ModItems.MAGNET_CHARM, ModItems.BASIC_SATCHEL_CHARM);
		Vec3 start = helper.absoluteVec(new Vec3(6.5, 1, 1.5));
		var item = new net.minecraft.world.entity.item.ItemEntity(helper.getLevel(), start.x, start.y, start.z, new ItemStack(Items.DIRT));
		item.setNoPickUpDelay();
		helper.getLevel().addFreshEntity(item);
		helper.succeedWhen(() -> {
			// The fake player doesn't run vanilla's touch checks, so do what they do once the item is in reach.
			if (item.isAlive() && item.distanceTo(player) < 1.5) {
				item.playerTouch(player);
			}
			helper.assertTrue(org.roview.randywinterclassic26.power.SatchelPower.contents(player).getFirst().is(Items.DIRT),
					"the pulled item didn't reach the satchel: alive " + item.isAlive() + ", distance " + item.distanceTo(player) + ", pickup delay " + item.hasPickUpDelay() + ", satchel " + org.roview.randywinterclassic26.power.SatchelPower.contents(player) + ", removal " + item.getRemovalReason());
			TestSupport.remove(player);
		});
	}

	/** Wisdom's bonus XP is kept by Infinity and handed back with the player's own experience. */
	@GameTest(maxTicks = 60)
	public void wisdomAndInfinityKeepTheBonus(GameTestHelper helper) {
		ServerPlayer player = TestSupport.survivalPlayer(helper);
		TestSupport.equip(player, ModItems.WISDOM_CHARM, ModItems.INFINITY_CHARM);
		helper.runAfterDelay(3, () -> {
			for (int i = 0; i < 10; i++) {
				player.giveExperiencePoints(10);
			}
			TestSupport.unequipAll(player);
			helper.runAfterDelay(3, () -> {
				helper.assertTrue(player.totalExperience >= 110, "Wisdom's bonus was lost: " + player.totalExperience);
				TestSupport.remove(player);
				helper.succeed();
			});
		});
	}

	/** Prop and Invisibility share one hidden flag: ending the morph doesn't un-hide Invisibility, and vice versa. */
	@GameTest(maxTicks = 60)
	public void propAndInvisibilityHideTogether(GameTestHelper helper) {
		ServerPlayer player = TestSupport.survivalPlayer(helper);
		TestSupport.equip(player, ModItems.PROP_CHARM, ModItems.INVISIBILITY_CHARM);
		helper.runAfterDelay(3, () -> {
			helper.assertTrue(org.roview.randywinterclassic26.power.InvisibilityPower.isHidden(player), "not hidden by Invisibility");
			org.roview.randywinterclassic26.power.MorphPower.set(player, org.roview.randywinterclassic26.power.MorphPower.Morph.ofBlock(Blocks.CRAFTING_TABLE.defaultBlockState()));
			helper.runAfterDelay(3, () -> {
				helper.assertTrue(org.roview.randywinterclassic26.power.InvisibilityPower.isHidden(player), "not hidden while a Prop");
				org.roview.randywinterclassic26.power.MorphPower.clear(player);
				helper.runAfterDelay(3, () -> {
					helper.assertTrue(org.roview.randywinterclassic26.power.InvisibilityPower.isHidden(player), "ending the Prop un-hid Invisibility");
					TestSupport.remove(player);
					helper.succeed();
				});
			});
		});
	}
}
