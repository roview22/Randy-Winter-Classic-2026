package org.roview.randywinterclassic26.test;

import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

import org.roview.randywinterclassic26.item.ModItems;
import org.roview.randywinterclassic26.power.PortalPower;

/** The Portal Charm. */
public class PortalTests {
	/** A stone wall two blocks west of the east edge, at x=4, in two columns (z=2 and z=6), three blocks high. */
	private static void walls(GameTestHelper helper) {
		TestSupport.floor(helper);
		for (int y = 1; y <= 3; y++) {
			helper.setBlock(4, y, 2, Blocks.STONE);
			helper.setBlock(4, y, 6, Blocks.STONE);
		}
	}

	/** Stand at the given z, look east at the wall, and press a portal key. */
	private static boolean shoot(GameTestHelper helper, ServerPlayer player, double z, int colour) {
		Vec3 at = helper.absoluteVec(new Vec3(1.5, 1, z));
		player.snapTo(at.x, at.y, at.z, -90.0F, 0.0F);
		player.setYHeadRot(-90.0F);
		return PortalPower.place(player, colour);
	}

	@GameTest(maxTicks = 80)
	public void portalsNeedTheCharmAndGoOnPlainWalls(GameTestHelper helper) {
		walls(helper);
		helper.setBlock(4, 1, 4, Blocks.BEDROCK);
		helper.setBlock(4, 2, 4, Blocks.BEDROCK);
		ServerPlayer player = TestSupport.survivalPlayer(helper);
		helper.runAfterDelay(3, () -> {
			helper.assertFalse(shoot(helper, player, 2.5, PortalPower.BLUE), "a portal without the charm (control)");
			TestSupport.equip(player, ModItems.PORTAL_CHARM);
			helper.assertTrue(shoot(helper, player, 2.5, PortalPower.BLUE), "no portal on a stone wall");
			PortalPower.Portal blue = PortalPower.portal(player.getUUID(), PortalPower.BLUE);
			helper.assertTrue(blue != null && blue.face() == Direction.WEST && blue.height() == 2, "wrong portal: " + blue);
			helper.assertFalse(shoot(helper, player, 4.5, PortalPower.ORANGE), "a portal on bedrock");
			helper.assertTrue(PortalPower.portal(player.getUUID(), PortalPower.ORANGE) == null, "bedrock portal exists");
			// A new blue one replaces the old.
			helper.assertTrue(shoot(helper, player, 6.5, PortalPower.BLUE), "no second portal");
			helper.assertTrue(PortalPower.portal(player.getUUID(), PortalPower.BLUE).first().getZ() == helper.absolutePos(new net.minecraft.core.BlockPos(3, 1, 6)).getZ(), "the old portal stayed");
			TestSupport.remove(player);
			helper.succeed();
		});
	}

	@GameTest(maxTicks = 120)
	public void walkingIntoOnePortalComesOutOfTheOther(GameTestHelper helper) {
		walls(helper);
		ServerPlayer player = TestSupport.survivalPlayer(helper);
		boolean[] walking = {false};
		helper.onEachTick(() -> {
			if (walking[0] && helper.relativeVec(player.position()).z < 4.0) {
				player.setPos(player.getX() + 0.2, player.getY(), player.getZ());
			}
		});
		helper.runAfterDelay(3, () -> {
			TestSupport.equip(player, ModItems.PORTAL_CHARM);
			helper.assertTrue(shoot(helper, player, 2.5, PortalPower.BLUE), "no blue portal");
			helper.assertTrue(shoot(helper, player, 6.5, PortalPower.ORANGE), "no orange portal");
			Vec3 start = helper.absoluteVec(new Vec3(1.5, 1, 2.5));
			player.snapTo(start.x, start.y, start.z, -90.0F, 0.0F);
			walking[0] = true;
			helper.runAfterDelay(30, () -> {
				walking[0] = false;
				Vec3 rel = helper.relativeVec(player.position());
				helper.assertTrue(Math.abs(rel.z - 6.5) < 0.4, "didn't come out of the orange portal: " + rel);
				helper.assertTrue(rel.x < 3.2, "didn't come out in front of the wall: " + rel);
				helper.assertTrue(player.getDeltaMovement().x < 0.0 || player.getLookAngle().x < 0.0, "not facing away from the wall");
				TestSupport.remove(player);
				helper.succeed();
			});
		});
	}

	@GameTest(maxTicks = 120)
	public void aLoneOrOffPortalDoesNothing(GameTestHelper helper) {
		walls(helper);
		ServerPlayer player = TestSupport.survivalPlayer(helper);
		boolean[] walking = {false};
		helper.onEachTick(() -> {
			if (walking[0]) {
				player.setPos(player.getX() + 0.1, player.getY(), player.getZ());
			}
		});
		helper.runAfterDelay(3, () -> {
			TestSupport.equip(player, ModItems.PORTAL_CHARM);
			helper.assertTrue(shoot(helper, player, 2.5, PortalPower.BLUE), "no blue portal");
			Vec3 start = helper.absoluteVec(new Vec3(1.5, 1, 2.5));
			player.snapTo(start.x, start.y, start.z, -90.0F, 0.0F);
			walking[0] = true;
			helper.runAfterDelay(20, () -> {
				walking[0] = false;
				helper.assertTrue(Math.abs(helper.relativeVec(player.position()).z - 2.5) < 0.1, "went through a portal with no partner");
				// A pair, then the charm comes off: the portals go.
				helper.assertTrue(shoot(helper, player, 6.5, PortalPower.ORANGE), "no orange portal");
				TestSupport.unequipAll(player);
				helper.runAfterDelay(3, () -> {
					helper.assertTrue(PortalPower.portal(player.getUUID(), PortalPower.BLUE) == null
							&& PortalPower.portal(player.getUUID(), PortalPower.ORANGE) == null, "portals outlived the charm");
					TestSupport.remove(player);
					helper.succeed();
				});
			});
		});
	}

	@GameTest(maxTicks = 40)
	public void portalsVanishWhenTheirOwnerLeaves(GameTestHelper helper) {
		walls(helper);
		ServerPlayer player = TestSupport.survivalPlayer(helper);
		helper.runAfterDelay(3, () -> {
			TestSupport.equip(player, ModItems.PORTAL_CHARM);
			helper.assertTrue(shoot(helper, player, 2.5, PortalPower.BLUE), "no blue portal");
			java.util.UUID id = player.getUUID();
			TestSupport.remove(player);
			helper.runAfterDelay(2, () -> {
				helper.assertTrue(PortalPower.portal(id, PortalPower.BLUE) == null, "portal outlived its owner's visit");
				helper.succeed();
			});
		});
	}

	@GameTest
	public void speedTurnsWithThePortals(GameTestHelper helper) {
		// Into an east-facing wall, out of a north-facing one.
		helper.assertTrue(PortalPower.turn(new Vec3(-1, 0, 0), Direction.EAST, Direction.NORTH).distanceTo(new Vec3(0, 0, -1)) < 1.0E-6, "wall to wall");
		// Falling onto a floor, out of an east-facing wall.
		helper.assertTrue(PortalPower.turn(new Vec3(0, -1, 0), Direction.UP, Direction.EAST).distanceTo(new Vec3(1, 0, 0)) < 1.0E-6, "floor to wall");
		// Two floors: falling in, flying out.
		helper.assertTrue(PortalPower.turn(new Vec3(0.2, -1, 0), Direction.UP, Direction.UP).distanceTo(new Vec3(0.2, 1, 0)) < 1.0E-6, "floor to floor");
		// Same wall direction: a half turn, so sideways speed flips.
		helper.assertTrue(PortalPower.turn(new Vec3(-1, 0, 0.3), Direction.EAST, Direction.EAST).distanceTo(new Vec3(1, 0, -0.3)) < 1.0E-6, "wall to the same wall");
		helper.succeed();
	}
}
