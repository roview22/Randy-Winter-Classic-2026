package org.roview.randywinterclassic26.test;

import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

import org.roview.randywinterclassic26.charm.Charm;
import org.roview.randywinterclassic26.item.ModItems;

/** The Reach, Tiny and Giant charms. */
public class SizeTests {
	private static ServerPlayer player(GameTestHelper helper) {
		TestSupport.floor(helper);
		return TestSupport.player(helper, GameType.SURVIVAL, new Vec3(3.5, 1, 3.5));
	}

	private static void done(GameTestHelper helper, ServerPlayer player) {
		TestSupport.remove(player);
		helper.succeed();
	}

	@GameTest(maxTicks = 40)
	public void reachExtendsBothRanges(GameTestHelper helper) {
		ServerPlayer player = player(helper);
		double blocks = player.blockInteractionRange();
		double entities = player.entityInteractionRange();
		TestSupport.equip(player, ModItems.REACH_CHARM);
		helper.runAfterDelay(3, () -> {
			helper.assertValueEqual(player.blockInteractionRange(), blocks + 3, "block reach");
			helper.assertValueEqual(player.entityInteractionRange(), entities + 3, "attack reach");
			done(helper, player);
		});
	}

	@GameTest(maxTicks = 40)
	public void tinyIsSmallAndFragile(GameTestHelper helper) {
		ServerPlayer player = player(helper);
		double height = player.getBbHeight();
		TestSupport.equip(player, ModItems.TINY_CHARM);
		helper.runAfterDelay(4, () -> {
			player.refreshDimensions();
			helper.assertTrue(Math.abs(player.getBbHeight() - height / 8) < 0.01, "height " + player.getBbHeight());
			helper.assertValueEqual(player.getMaxHealth(), 10.0F, "max health");
			helper.assertValueEqual(Charm.checkEquip(player, ModItems.GIANT_CHARM), Charm.EquipResult.NOT_OWNED, "giant before owning");
			Charm.learn(player, ModItems.GIANT_CHARM);
			helper.assertValueEqual(Charm.checkEquip(player, ModItems.GIANT_CHARM), Charm.EquipResult.SAME_FAMILY, "both sizes");
			TestSupport.unequipAll(player);
			helper.runAfterDelay(4, () -> {
				player.refreshDimensions();
				helper.assertValueEqual((double) player.getBbHeight(), height, "height after taking it off");
				done(helper, player);
			});
		});
	}

	@GameTest(maxTicks = 40, skyAccess = true)
	public void giantIsBigAndSurvivesRespawn(GameTestHelper helper) {
		ServerPlayer player = player(helper);
		double height = player.getBbHeight();
		TestSupport.equip(player, ModItems.GIANT_CHARM);
		helper.runAfterDelay(4, () -> {
			player.refreshDimensions();
			helper.assertTrue(Math.abs(player.getBbHeight() - height * 5) < 0.01, "height " + player.getBbHeight());
			helper.assertValueEqual(player.getMaxHealth(), 40.0F, "max health");
			player.kill(helper.getLevel());
			ServerPlayer again = helper.getLevel().getServer().getPlayerList().respawn(player, false, Entity.RemovalReason.KILLED);
			helper.runAfterDelay(4, () -> {
				helper.assertValueEqual(again.getAttributeValue(Attributes.SCALE), 5.0, "scale after respawn, in the open");
				done(helper, again);
			});
		});
	}

	@GameTest(maxTicks = 60, skyAccess = true)
	public void giantWaitsForRoom(GameTestHelper helper) {
		ServerPlayer player = player(helper);
		helper.setBlock(3, 4, 3, Blocks.STONE);
		TestSupport.equip(player, ModItems.GIANT_CHARM);
		helper.runAfterDelay(6, () -> {
			helper.assertValueEqual(player.getAttributeValue(Attributes.SCALE), 1.0, "scale under a ceiling");
			helper.setBlock(3, 4, 3, Blocks.AIR);
			helper.runAfterDelay(4, () -> {
				helper.assertValueEqual(player.getAttributeValue(Attributes.SCALE), 5.0, "scale once clear");
				done(helper, player);
			});
		});
	}

	@GameTest(maxTicks = 60)
	public void tinyStaysSmallInACrack(GameTestHelper helper) {
		ServerPlayer player = player(helper);
		TestSupport.equip(player, ModItems.TINY_CHARM);
		helper.runAfterDelay(4, () -> {
			helper.setBlock(3, 2, 3, Blocks.STONE);
			TestSupport.unequipAll(player);
			helper.runAfterDelay(4, () -> {
				helper.assertValueEqual(player.getAttributeValue(Attributes.SCALE), 0.125, "scale in a one block gap");
				helper.setBlock(3, 2, 3, Blocks.AIR);
				helper.runAfterDelay(4, () -> {
					helper.assertValueEqual(player.getAttributeValue(Attributes.SCALE), 1.0, "scale once clear");
					done(helper, player);
				});
			});
		});
	}
}
