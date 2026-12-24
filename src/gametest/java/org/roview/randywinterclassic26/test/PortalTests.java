package org.roview.randywinterclassic26.test;

import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

import org.roview.randywinterclassic26.item.ModItems;
import org.roview.randywinterclassic26.power.PortalData;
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
			helper.assertTrue(PortalPower.portal(player.getUUID(), PortalPower.BLUE).first().getZ() == helper.absolutePos(new BlockPos(3, 1, 6)).getZ(), "the old portal stayed");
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
	public void aLonePortalDoesNothingAndTheCharmComingOffClearsThem(GameTestHelper helper) {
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

	@GameTest(maxTicks = 60)
	public void portalsSurviveARelogAndDeath(GameTestHelper helper) {
		walls(helper);
		ServerPlayer first = TestSupport.survivalPlayer(helper);
		helper.runAfterDelay(3, () -> {
			TestSupport.equip(first, ModItems.PORTAL_CHARM);
			helper.assertTrue(shoot(helper, first, 2.5, PortalPower.BLUE), "no blue portal");
			helper.assertTrue(shoot(helper, first, 6.5, PortalPower.ORANGE), "no orange portal");
			var blue = PortalPower.portal(first.getUUID(), PortalPower.BLUE);
			var orange = PortalPower.portal(first.getUUID(), PortalPower.ORANGE);
			ServerPlayer back = TestSupport.rejoin(helper, first);
			helper.assertTrue(blue.equals(PortalPower.portal(back.getUUID(), PortalPower.BLUE)), "blue went in a relog");
			helper.assertTrue(orange.equals(PortalPower.portal(back.getUUID(), PortalPower.ORANGE)), "orange went in a relog");
			back.kill(helper.getLevel());
			helper.runAfterDelay(3, () -> {
				helper.assertTrue(blue.equals(PortalPower.portal(back.getUUID(), PortalPower.BLUE)), "blue went when the owner died");
				// A new one of the same colour replaces it, and only that one.
				PortalPower.clear(back.getUUID());
				helper.assertTrue(PortalPower.portal(back.getUUID(), PortalPower.BLUE) == null, "clear left a portal");
				TestSupport.remove(back);
				helper.succeed();
			});
		});
	}

	@GameTest(maxTicks = 120)
	public void anOfflineOwnersPortalsStillWork(GameTestHelper helper) {
		walls(helper);
		ServerPlayer owner = TestSupport.survivalPlayer(helper);
		ServerPlayer walker = TestSupport.survivalPlayer(helper);
		boolean[] walking = {false};
		helper.onEachTick(() -> {
			if (walking[0] && helper.relativeVec(walker.position()).z < 4.0) {
				walker.setPos(walker.getX() + 0.2, walker.getY(), walker.getZ());
			}
		});
		helper.runAfterDelay(3, () -> {
			TestSupport.equip(owner, ModItems.PORTAL_CHARM);
			helper.assertTrue(shoot(helper, owner, 2.5, PortalPower.BLUE), "no blue portal");
			helper.assertTrue(shoot(helper, owner, 6.5, PortalPower.ORANGE), "no orange portal");
			TestSupport.remove(owner);
			Vec3 start = helper.absoluteVec(new Vec3(1.5, 1, 2.5));
			walker.snapTo(start.x, start.y, start.z, -90.0F, 0.0F);
			walking[0] = true;
			helper.runAfterDelay(30, () -> {
				walking[0] = false;
				Vec3 rel = helper.relativeVec(walker.position());
				helper.assertTrue(Math.abs(rel.z - 6.5) < 0.4, "didn't come out of the orange portal of an offline owner: " + rel);
				TestSupport.remove(walker);
				helper.succeed();
			});
		});
	}

	@GameTest(maxTicks = 40)
	public void savedPortalsReadBackAsTheyWereWritten(GameTestHelper helper) {
		walls(helper);
		ServerPlayer player = TestSupport.survivalPlayer(helper);
		helper.runAfterDelay(3, () -> {
			TestSupport.equip(player, ModItems.PORTAL_CHARM);
			helper.assertTrue(shoot(helper, player, 2.5, PortalPower.BLUE), "no blue portal");
			var storage = helper.getLevel().getServer().getDataStorage();
			var data = storage.computeIfAbsent(PortalData.TYPE);
			var tag = PortalData.CODEC.encodeStart(net.minecraft.nbt.NbtOps.INSTANCE, data).getOrThrow();
			var read = PortalData.CODEC.parse(net.minecraft.nbt.NbtOps.INSTANCE, tag).getOrThrow();
			var blue = PortalPower.portal(player.getUUID(), PortalPower.BLUE);
			helper.assertTrue(blue != null && blue.equals(read.get(player.getUUID(), PortalPower.BLUE)), "blue didn't read back: " + tag);
			helper.assertTrue(read.get(player.getUUID(), PortalPower.ORANGE) == null, "an empty slot came back full");
			helper.assertTrue(data.get(player.getUUID(), PortalPower.BLUE) == blue, "the portals aren't kept in the saved data");
			TestSupport.remove(player);
			helper.succeed();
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

	@GameTest(maxTicks = 400)
	public void aFarExitInAnUnloadedChunkStillWorks(GameTestHelper helper) {
		walls(helper);
		ServerPlayer player = TestSupport.survivalPlayer(helper);
		var level = helper.getLevel();
		// A second wall and floor 3000 blocks away, in a chunk that unloads again once built.
		BlockPos base = helper.absolutePos(new BlockPos(0, 1, 2)).offset(0, 0, 3000);
		for (int x = 0; x < 6; x++) {
			level.setBlockAndUpdate(base.offset(x, -1, 0), Blocks.STONE.defaultBlockState());
			level.setBlockAndUpdate(base.offset(x, 0, 0), Blocks.AIR.defaultBlockState());
			level.setBlockAndUpdate(base.offset(x, 1, 0), Blocks.AIR.defaultBlockState());
		}
		level.setBlockAndUpdate(base.offset(4, 0, 0), Blocks.STONE.defaultBlockState());
		level.setBlockAndUpdate(base.offset(4, 1, 0), Blocks.STONE.defaultBlockState());
		boolean[] walking = {false};
		boolean[] arrived = {false};
		helper.onEachTick(() -> {
			if (!walking[0] || arrived[0]) {
				return;
			}
			if (player.getZ() > base.getZ() - 100) {
				arrived[0] = true;
				helper.assertTrue(Math.abs(player.getZ() - (base.getZ() + 0.5)) < 0.5, "not at the far portal: " + player.position());
				TestSupport.remove(player);
				helper.succeed();
			} else if (helper.relativeVec(player.position()).x < 4.0) {
				player.setPos(player.getX() + 0.2, player.getY(), player.getZ());
			}
		});
		helper.runAfterDelay(3, () -> {
			TestSupport.equip(player, ModItems.PORTAL_CHARM);
			helper.assertTrue(shoot(helper, player, 2.5, PortalPower.BLUE), "no blue portal");
			helper.runAfterDelay(100, () -> {
				helper.assertFalse(level.hasChunkAt(base), "the far chunk never unloaded");
				PortalPower.restore(level.getServer(), player.getUUID(), PortalPower.ORANGE,
						new PortalPower.Portal(level.dimension(), base.offset(3, 0, 0), Direction.WEST, 2));
				Vec3 start = helper.absoluteVec(new Vec3(1.5, 1, 2.5));
				player.snapTo(start.x, start.y, start.z, -90.0F, 0.0F);
				walking[0] = true;
			});
		});
	}

	@GameTest(maxTicks = 100)
	public void tinyComingOutInANarrowPassageIsNotInsideTheFarWall(GameTestHelper helper) {
		walls(helper);
		ServerPlayer player = TestSupport.survivalPlayer(helper);
		boolean[] walking = {false};
		helper.onEachTick(() -> {
			if (walking[0] && helper.relativeVec(player.position()).z < 4.0) {
				player.setPos(player.getX() + 0.2, player.getY(), player.getZ());
			}
		});
		helper.runAfterDelay(3, () -> {
			TestSupport.equip(player, ModItems.PORTAL_CHARM, ModItems.TINY_CHARM);
			helper.assertTrue(shoot(helper, player, 2.5, PortalPower.BLUE), "no blue portal");
			helper.assertTrue(shoot(helper, player, 6.5, PortalPower.ORANGE), "no orange portal");
			// One block of room in front of the orange portal.
			helper.setBlock(2, 1, 6, Blocks.STONE);
			helper.setBlock(2, 2, 6, Blocks.STONE);
			helper.runAfterDelay(3, () -> {
				Vec3 start = helper.absoluteVec(new Vec3(3.0, 1, 2.5));
				player.snapTo(start.x, start.y, start.z, -90.0F, 0.0F);
				walking[0] = true;
				helper.runAfterDelay(20, () -> {
					walking[0] = false;
					Vec3 rel = helper.relativeVec(player.position());
					helper.assertTrue(Math.abs(rel.z - 6.5) < 0.4, "didn't come out of the orange portal: " + rel);
					helper.assertTrue(helper.getLevel().noCollision(player, player.getBoundingBox()), "stuck in a block: " + rel);
					TestSupport.remove(player);
					helper.succeed();
				});
			});
		});
	}
}
