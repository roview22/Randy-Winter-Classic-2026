package org.roview.randywinterclassic26.test;

import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

import org.roview.randywinterclassic26.item.ModItems;
import org.roview.randywinterclassic26.power.DoubleJumpPower;

/** The Wings Charm, server side. The jump itself is client-side: see CharmsClientTest. */
public class DoubleJumpTests {
	/** Fall {@code before} blocks, send a double jump, fall {@code after} more and land. Returns the health lost. */
	private static float fallDamage(GameTestHelper helper, double before, double after, boolean wings) {
		TestSupport.floor(helper);
		ServerPlayer player = TestSupport.survivalPlayer(helper);
		if (wings) {
			TestSupport.equip(player, ModItems.WINGS_CHARM);
		}
		player.updateFallDistanceAndCheckFallDamageForClientControlledEntity(new Vec3(0, -before, 0), false);
		DoubleJumpPower.onDoubleJump(player);
		player.updateFallDistanceAndCheckFallDamageForClientControlledEntity(new Vec3(0, -after, 0), false);
		player.updateFallDistanceAndCheckFallDamageForClientControlledEntity(new Vec3(0, 0, 0), true);
		float lost = player.getMaxHealth() - player.getHealth();
		TestSupport.remove(player);
		return lost;
	}

	@GameTest
	public void doubleJumpRestartsTheFall(GameTestHelper helper) {
		helper.assertTrue(fallDamage(helper, 12, 2, false) > 0, "without Wings a 14 block fall hurts (control)");
		helper.assertValueEqual(fallDamage(helper, 12, 2, true), 0.0F, "damage with a double jump 2 blocks from the ground");
		helper.succeed();
	}

	@GameTest
	public void fallingFarAfterTheDoubleJumpStillHurts(GameTestHelper helper) {
		helper.assertTrue(fallDamage(helper, 2, 12, true) > 0, "12 blocks after the double jump should hurt");
		helper.succeed();
	}

	@GameTest
	public void doubleJumpOnlyInOpenAir(GameTestHelper helper) {
		TestSupport.floor(helper);
		ServerPlayer player = TestSupport.player(helper, net.minecraft.world.level.GameType.SURVIVAL, new Vec3(1.5, 3, 1.5));
		player.setOnGround(false);
		helper.assertTrue(!DoubleJumpPower.canDoubleJump(player), "no double jump without Wings (control)");
		TestSupport.equip(player, ModItems.WINGS_CHARM);
		helper.assertTrue(DoubleJumpPower.canDoubleJump(player), "double jump in mid-air");

		player.setOnGround(true);
		helper.assertTrue(!DoubleJumpPower.canDoubleJump(player), "no double jump from the ground");
		player.setOnGround(false);

		player.getAbilities().flying = true;
		helper.assertTrue(!DoubleJumpPower.canDoubleJump(player), "no double jump while flying");
		player.getAbilities().flying = false;

		helper.setBlock(1, 3, 2, Blocks.STONE);
		helper.setBlock(1, 3, 1, Blocks.LADDER);
		// The game remembers which block a player is in until they move to another one.
		Vec3 here = player.position();
		player.snapTo(here.x, here.y + 2, here.z);
		player.snapTo(here.x, here.y, here.z);
		player.setOnGround(false);
		helper.assertTrue(!DoubleJumpPower.canDoubleJump(player), "no double jump on a ladder");
		helper.setBlock(1, 3, 1, Blocks.AIR);
		player.snapTo(here.x, here.y + 2, here.z);
		player.snapTo(here.x, here.y, here.z);
		player.setOnGround(false);

		TestSupport.unequipAll(player);
		helper.assertTrue(!DoubleJumpPower.canDoubleJump(player), "no double jump after taking Wings off");
		TestSupport.equip(player, ModItems.WINGS_CHARM);
		player.kill(helper.getLevel());
		helper.assertTrue(!DoubleJumpPower.canDoubleJump(player), "no double jump when dead");
		TestSupport.remove(player);
		helper.succeed();
	}
}
