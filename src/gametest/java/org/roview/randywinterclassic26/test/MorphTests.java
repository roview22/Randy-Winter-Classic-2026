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
import org.roview.randywinterclassic26.power.Cooldowns;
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
				// Hurt: the disguise breaks, and the 45 second wait starts.
				a.hurtServer(helper.getLevel(), a.damageSources().generic(), 1.0F);
				helper.assertTrue(MorphPower.morph(a) == null, "still disguised after being hurt");
				helper.assertTrue(MorphPower.cooldownTicks(a) > MorphPower.COOLDOWN_TICKS - 5, "cooldown " + MorphPower.cooldownTicks(a));
				MorphPower.use(a);
				helper.assertTrue(MorphPower.morph(a) == null, "morphed again straight after being hurt");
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
				a.removeAttached(Cooldowns.MORPH); // the wait that ending it started
				helper.runAfterDelay(2, () -> {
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

	@GameTest(maxTicks = 80)
	public void aMorphRunsOutAfterItsTime(GameTestHelper helper) {
		ServerPlayer[] p = pair(helper);
		ServerPlayer a = p[0];
		TestSupport.equip(a, ModItems.MIMIC_CHARM);
		helper.runAfterDelay(3, () -> {
			MorphPower.use(a);
			helper.assertTrue(MorphPower.morph(a) != null, "didn't copy");
			helper.assertTrue(MorphPower.remainingTicks(a) > MorphPower.DURATION_TICKS - 10, "time left " + MorphPower.remainingTicks(a));
			MorphPower.endIn(a, 3);
			helper.runAfterDelay(6, () -> {
				helper.assertTrue(MorphPower.morph(a) == null, "still disguised after the time ran out");
				helper.assertTrue(MorphPower.cooldownTicks(a) > MorphPower.COOLDOWN_TICKS - 10, "cooldown " + MorphPower.cooldownTicks(a));
				MorphPower.use(a);
				helper.assertTrue(MorphPower.morph(a) == null, "morphed during the cooldown");
				TestSupport.remove(a);
				TestSupport.remove(p[1]);
				helper.succeed();
			});
		});
	}

	@GameTest(maxTicks = 80)
	public void mimicBecomesAMobThatPassesOnBlows(GameTestHelper helper) {
		TestSupport.floor(helper);
		ServerPlayer player = TestSupport.survivalPlayer(helper);
		TestSupport.face(player, 0.0F);
		player.setXRot(20.0F);
		player.setYHeadRot(player.getYRot());
		var cow = helper.spawnWithNoFreeWill(net.minecraft.world.entity.EntityTypes.COW, new net.minecraft.world.phys.Vec3(1.5, 1, 3.5));
		helper.runAfterDelay(3, () -> {
			MorphPower.use(player);
			helper.assertTrue(MorphPower.morph(player) == null, "morphed without the charm (control)");
			TestSupport.equip(player, ModItems.MIMIC_CHARM);
			helper.runAfterDelay(3, () -> {
			MorphPower.use(player);
			String right = "right after: " + MorphPower.morph(player) + " cd " + MorphPower.cooldownTicks(player);
			helper.runAfterDelay(3, () -> {
				var morph = MorphPower.morph(player);
				helper.assertTrue(morph != null && morph.mob().isPresent() && morph.mob().get() == net.minecraft.world.entity.EntityTypes.COW, "didn't become a cow: " + right + " now " + morph + " cow at " + cow.position() + " player " + player.position() + " look " + player.getViewVector(1.0F));
				var stand = MorphPower.disguise(player);
				helper.assertTrue(stand != null && stand.isAlive() && stand.getType() == net.minecraft.world.entity.EntityTypes.COW, "no cow stands in");
				helper.assertTrue(stand.isNoAi(), "the stand-in is a real cow");
				helper.assertTrue(InvisibilityPower.isHidden(player), "the player isn't hidden");
				helper.assertTrue(player.getAttributeValue(Attributes.SCALE) < 1.0, "not smaller");
				float health = player.getHealth();
				stand.hurtServer(helper.getLevel(), player.damageSources().generic(), 2.0F);
				helper.assertTrue(player.getHealth() < health, "the blow on the cow didn't reach the player");
				helper.assertTrue(stand.getHealth() == stand.getMaxHealth(), "the cow was hurt");
				helper.assertTrue(MorphPower.morph(player) == null, "still a cow after being hurt");
				helper.runAfterDelay(2, () -> {
					helper.assertTrue(stand.isRemoved(), "the cow stayed");
					helper.assertValueEqual(player.getAttributeValue(Attributes.SCALE), 1.0, "size after the morph ended");
					cow.discard();
					TestSupport.remove(player);
					helper.succeed();
				});
			});
			});
		});
	}

	@GameTest(maxTicks = 80)
	public void aPropStandingStillLocksOntoTheGrid(GameTestHelper helper) {
		TestSupport.floor(helper);
		ServerPlayer player = TestSupport.survivalPlayer(helper);
		TestSupport.face(player, 0.0F);
		player.setXRot(0.0F);
		helper.setBlock(1, 2, 4, Blocks.STONE_BRICKS);
		TestSupport.equip(player, ModItems.PROP_CHARM);
		helper.runAfterDelay(3, () -> {
			MorphPower.use(player);
			helper.runAfterDelay(MorphPower.SNAP_AFTER_TICKS + 15, () -> {
				var display = MorphPower.propDisplay(player);
				helper.assertTrue(display != null, "no block display");
				helper.assertTrue(display.getX() == Math.floor(display.getX()) && display.getZ() == Math.floor(display.getZ()),
						"not on the grid: " + display.position());
				helper.assertTrue(Math.abs(player.getX() - (display.getX() + 0.5)) < 0.01 && Math.abs(player.getZ() - (display.getZ() + 0.5)) < 0.01,
						"the player isn't in the middle of the block: " + player.position() + " vs " + display.position());
				TestSupport.remove(player);
				helper.succeed();
			});
		});
	}
}
