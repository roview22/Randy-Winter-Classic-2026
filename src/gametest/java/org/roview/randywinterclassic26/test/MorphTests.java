package org.roview.randywinterclassic26.test;

import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

import org.roview.randywinterclassic26.item.ModItems;
import org.roview.randywinterclassic26.power.InvisibilityPower;
import org.roview.randywinterclassic26.power.MorphPower;

/** The Mimic and Prop Charms. */
public class MorphTests {
	/** A player at the near end of a short line facing a second one, who is looking back. */
	private static ServerPlayer[] pair(GameTestHelper helper) {
		ServerPlayer a = TestSupport.player(helper, GameType.SURVIVAL, new Vec3(1.5, 1, 1.5));
		ServerPlayer b = TestSupport.player(helper, GameType.SURVIVAL, new Vec3(1.5, 1, 4.5));
		TestSupport.face(a, 0.0F);
		a.setXRot(0.0F);
		return new ServerPlayer[] {a, b};
	}

	@GameTest(maxTicks = 80)
	public void mimicCopiesAPlayerButNotFightingOrAShroud(GameTestHelper helper) {
		ServerPlayer[] p = pair(helper);
		ServerPlayer a = p[0];
		ServerPlayer b = p[1];
		helper.runAfterDelay(3, () -> {
			MorphPower.use(a);
			helper.assertTrue(MorphPower.morph(a) == null, "morphed without the charm (control)");
			TestSupport.equip(a, ModItems.MIMIC_CHARM);
			TestSupport.equip(b, ModItems.SHROUD_CHARM);
			MorphPower.use(a);
			helper.assertTrue(MorphPower.morph(a) == null, "copied a Shroud wearer");
			TestSupport.unequipAll(b);
			helper.runAfterDelay(2, () -> {
				MorphPower.use(a);
				helper.assertTrue(MorphPower.morph(a) != null && MorphPower.morph(a).player().orElse(null).equals(b.getUUID()), "didn't copy the player in view");
				helper.assertFalse(b.hurtServer(helper.getLevel(), a.damageSources().playerAttack(a), 2.0F), "fought while disguised");
				// Hurt: the disguise breaks and can't be put on again at once.
				a.hurtServer(helper.getLevel(), a.damageSources().generic(), 1.0F);
				helper.assertTrue(MorphPower.morph(a) == null, "still disguised after being hurt");
				MorphPower.use(a);
				helper.assertTrue(MorphPower.morph(a) == null, "morphed again straight after being hurt");
				// Putting the charm on someone with the Shroud after the fact also ends it: see the next test's removal check.
				TestSupport.remove(a);
				TestSupport.remove(b);
				helper.succeed();
			});
		});
	}

	@GameTest(maxTicks = 120)
	public void mimicEndsWhenTheCharmComesOffOrTheTargetGoesShrouded(GameTestHelper helper) {
		ServerPlayer[] p = pair(helper);
		ServerPlayer a = p[0];
		ServerPlayer b = p[1];
		TestSupport.equip(a, ModItems.MIMIC_CHARM);
		helper.runAfterDelay(3, () -> {
			MorphPower.use(a);
			helper.assertTrue(MorphPower.morph(a) != null, "didn't copy");
			TestSupport.equip(b, ModItems.SHROUD_CHARM);
			helper.runAfterDelay(3, () -> {
				helper.assertTrue(MorphPower.morph(a) == null, "still a copy of a Shroud wearer");
				TestSupport.unequipAll(b);
				helper.runAfterDelay(MorphPower.CHANGE_LOCK_TICKS + 2, () -> {
					MorphPower.use(a);
					helper.assertTrue(MorphPower.morph(a) != null, "didn't copy again");
					TestSupport.unequipAll(a);
					helper.runAfterDelay(3, () -> {
						helper.assertTrue(MorphPower.morph(a) == null, "still disguised without the charm");
						TestSupport.remove(a);
						TestSupport.remove(b);
						helper.succeed();
					});
				});
			});
		});
	}

	@GameTest(maxTicks = 80)
	public void propBecomesABlockAndShrinks(GameTestHelper helper) {
		TestSupport.floor(helper);
		ServerPlayer player = TestSupport.survivalPlayer(helper);
		TestSupport.face(player, 0.0F);
		player.setXRot(0.0F);
		helper.setBlock(1, 2, 4, Blocks.STONE_BRICKS);
		helper.setBlock(1, 3, 4, Blocks.CHEST);
		TestSupport.equip(player, ModItems.PROP_CHARM);
		helper.runAfterDelay(3, () -> {
			double normal = player.getBbHeight();
			helper.assertTrue(MorphPower.propDisplay(player) == null && !InvisibilityPower.isHidden(player), "a prop before morphing (control)");
			MorphPower.use(player);
			helper.runAfterDelay(3, () -> {
				helper.assertTrue(MorphPower.isProp(player), "didn't become a block");
				helper.assertTrue(MorphPower.propDisplay(player) != null && MorphPower.propDisplay(player).isAlive(), "no block display");
				helper.assertTrue(InvisibilityPower.isHidden(player) && player.isInvisible(), "the player isn't hidden");
				player.refreshDimensions(); // fake players only do this on their own a little later
				helper.assertTrue(player.getBbHeight() < normal * 0.7, "not smaller: " + player.getBbHeight() + " scale " + player.getAttributeValue(Attributes.SCALE));
				helper.assertFalse(MorphPower.canBeProp(Blocks.CHEST.defaultBlockState()), "a chest can be a prop");
				helper.assertFalse(MorphPower.canBeProp(Blocks.AIR.defaultBlockState()), "air can be a prop");
				var display = MorphPower.propDisplay(player);
				player.hurtServer(helper.getLevel(), player.damageSources().generic(), 1.0F);
				helper.runAfterDelay(3, () -> {
					helper.assertFalse(MorphPower.isProp(player), "still a block after being hurt");
					helper.assertTrue(display.isRemoved(), "the block display stayed");
					helper.assertFalse(InvisibilityPower.isHidden(player) || player.isInvisible(), "still hidden");
					helper.assertValueEqual(player.getAttributeValue(Attributes.SCALE), 1.0, "size after the morph ended");
					TestSupport.remove(player);
					helper.succeed();
				});
			});
		});
	}
}
