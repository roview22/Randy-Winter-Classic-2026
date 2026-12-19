package org.roview.randywinterclassic26.test;

import java.util.Optional;

import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

import org.roview.randywinterclassic26.item.ModItems;
import org.roview.randywinterclassic26.power.DeathGuidePower;
import org.roview.randywinterclassic26.power.EndermanPower;

/** The Enderman and Remembrance charms. */
public class EndermanAndGuideTests {
	private static ServerPlayer player(GameTestHelper helper, float pitch) {
		TestSupport.floor(helper);
		ServerPlayer player = TestSupport.player(helper, GameType.SURVIVAL, new Vec3(1.5, 1, 3.5));
		TestSupport.face(player, -90.0F);
		player.setXRot(pitch);
		return player;
	}

	@GameTest(environment = "randywinterclassic26-test:alone_enderman_teleports_onto_what_you_look_at", maxTicks = 40)
	public void teleportsOntoWhatYouLookAt(GameTestHelper helper) {
		ServerPlayer player = player(helper, 0.0F);
		// A two-high pillar: looking at its side puts you on top.
		helper.setBlock(5, 1, 3, Blocks.STONE);
		helper.setBlock(5, 2, 3, Blocks.STONE);
		helper.runAfterDelay(3, () -> {
			Vec3 before = player.position();
			helper.assertFalse(EndermanPower.teleport(player), "teleported without the charm (control)");
			TestSupport.equip(player, ModItems.ENDERMAN_CHARM);
			helper.assertTrue(EndermanPower.teleport(player), "didn't teleport");
			Vec3 top = helper.absoluteVec(new Vec3(5.5, 3, 3.5));
			helper.assertTrue(player.position().distanceTo(top) < 0.01, "landed at " + player.position() + " not " + top);
			player.snapTo(before.x, before.y, before.z);
			helper.assertFalse(EndermanPower.teleport(player), "no cooldown");
			TestSupport.remove(player);
			helper.succeed();
		});
	}

	@GameTest(environment = "randywinterclassic26-test:alone_enderman_never_goes_through_a_ceiling", maxTicks = 40)
	public void neverGoesThroughACeiling(GameTestHelper helper) {
		ServerPlayer player = player(helper, -90.0F);
		helper.setBlock(1, 6, 3, Blocks.STONE);
		TestSupport.equip(player, ModItems.ENDERMAN_CHARM);
		helper.runAfterDelay(3, () -> {
			helper.assertTrue(EndermanPower.teleport(player), "didn't teleport");
			double y = helper.absoluteVec(new Vec3(0, 4, 0)).y;
			helper.assertTrue(Math.abs(player.getY() - y) < 0.01, "not just under the ceiling: " + player.getY() + " vs " + y);
			TestSupport.remove(player);
			helper.succeed();
		});
	}

	@GameTest
	public void trailPointsAtTheLastDeath(GameTestHelper helper) {
		ServerPlayer player = player(helper, 0.0F);
		helper.assertTrue(DeathGuidePower.trail(player).isEmpty(), "a trail with no death (control)");
		BlockPos far = player.blockPosition().offset(100, 0, 0);
		player.setLastDeathLocation(Optional.of(GlobalPos.of(helper.getLevel().dimension(), far)));
		var trail = DeathGuidePower.trail(player);
		helper.assertTrue(!trail.isEmpty() && trail.getLast().x > player.getX() + 5, "doesn't lead there: " + trail);
		player.setLastDeathLocation(Optional.of(GlobalPos.of(Level.NETHER, far)));
		helper.assertTrue(DeathGuidePower.trail(player).isEmpty(), "a trail to another dimension");
		player.setLastDeathLocation(Optional.of(GlobalPos.of(helper.getLevel().dimension(), player.blockPosition())));
		helper.assertTrue(DeathGuidePower.trail(player).isEmpty(), "a trail after arriving");
		TestSupport.remove(player);
		helper.succeed();
	}
}
