package org.roview.randywinterclassic26.test;

import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.Vec3;

import org.roview.randywinterclassic26.item.ModItems;
import org.roview.randywinterclassic26.power.InvisibilityPower;
import org.roview.randywinterclassic26.power.XrayPower;

/** The Invisibility and X-Ray Charms. */
public class StealthTests {
	@GameTest(maxTicks = 150)
	public void invisibilityBreaksWhenFighting(GameTestHelper helper) {
		ServerPlayer player = TestSupport.survivalPlayer(helper);
		ServerPlayer other = TestSupport.survivalPlayer(helper);
		helper.runAfterDelay(2, () -> {
			helper.assertFalse(InvisibilityPower.isHidden(player), "hidden without the charm (control)");
			TestSupport.equip(player, ModItems.INVISIBILITY_CHARM);
			helper.runAfterDelay(3, () -> {
				helper.assertTrue(InvisibilityPower.isHidden(player) && player.isInvisible(), "hidden with the charm");
				helper.assertValueEqual(player.getVisibilityPercent(helper.getLevel(), null), 0.0, "how visible to mobs");
				other.hurtServer(helper.getLevel(), player.damageSources().playerAttack(player), 2.0F);
				helper.assertFalse(InvisibilityPower.isHidden(player) || player.isInvisible(), "shown after attacking");
				helper.runAfterDelay(InvisibilityPower.REVEAL_TICKS + 3, () -> {
					helper.assertTrue(InvisibilityPower.isHidden(player), "hidden again");
					player.hurtServer(helper.getLevel(), player.damageSources().generic(), 2.0F);
					helper.assertFalse(InvisibilityPower.isHidden(player), "shown after being hurt");
					helper.runAfterDelay(InvisibilityPower.REVEAL_TICKS + 3, () -> {
						TestSupport.unequipAll(player);
						helper.runAfterDelay(2, () -> {
							helper.assertFalse(InvisibilityPower.isHidden(player) || player.isInvisible(), "shown after taking it off");
							TestSupport.remove(player);
							TestSupport.remove(other);
							helper.succeed();
						});
					});
				});
			});
		});
	}

	@GameTest
	public void xrayOutlinesPlayersAndAnimals(GameTestHelper helper) {
		ServerPlayer viewer = TestSupport.survivalPlayer(helper);
		ServerPlayer other = TestSupport.player(helper, GameType.SURVIVAL, new Vec3(3.5, 1, 1.5));
		Entity cow = helper.spawnWithNoFreeWill(EntityTypes.COW, 2, 1, 3);
		Entity zombie = helper.spawnWithNoFreeWill(EntityTypes.ZOMBIE, 4, 1, 3);
		helper.assertFalse(XrayPower.outlines(viewer, other) || XrayPower.outlines(viewer, cow), "outlines without the charm (control)");
		TestSupport.equip(viewer, ModItems.XRAY_CHARM);
		helper.assertTrue(XrayPower.outlines(viewer, other), "a player");
		helper.assertTrue(XrayPower.outlines(viewer, cow), "an animal");
		helper.assertFalse(XrayPower.outlines(viewer, zombie), "a monster");
		helper.assertFalse(XrayPower.outlines(viewer, viewer), "yourself");
		TestSupport.equip(other, ModItems.INVISIBILITY_CHARM);
		helper.assertTrue(XrayPower.outlines(viewer, other), "an invisible player");
		TestSupport.equip(other, ModItems.SHROUD_CHARM);
		helper.assertFalse(XrayPower.outlines(viewer, other), "a Shroud wearer");
		cow.setPos(viewer.getX() + XrayPower.RANGE + 1, viewer.getY(), viewer.getZ());
		helper.assertFalse(XrayPower.outlines(viewer, cow), "out of range");
		cow.discard();
		TestSupport.remove(viewer);
		TestSupport.remove(other);
		helper.succeed();
	}
}
