package org.roview.randywinterclassic26.test;

import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;

import org.roview.randywinterclassic26.charm.Charm;
import org.roview.randywinterclassic26.item.ModItems;

/** The Keepsake Charm. */
public class KeepsakeTests {
	/** A player carrying diamonds, a helmet and ten levels dies and respawns. Returns the new player. */
	private static ServerPlayer die(GameTestHelper helper, ServerPlayer player) {
		player.getInventory().add(new ItemStack(Items.DIAMOND, 5));
		player.setItemSlot(EquipmentSlot.HEAD, new ItemStack(Items.IRON_HELMET));
		player.giveExperienceLevels(10);
		player.kill(helper.getLevel());
		return helper.getLevel().getServer().getPlayerList().respawn(player, false, Entity.RemovalReason.KILLED);
	}

	private static int dropped(GameTestHelper helper, Vec3 died) {
		var area = net.minecraft.world.phys.AABB.ofSize(died, 16, 16, 16);
		return helper.getLevel().getEntitiesOfClass(ItemEntity.class, area).size()
				+ helper.getLevel().getEntitiesOfClass(ExperienceOrb.class, area).size();
	}

	@GameTest
	public void wearerKeepsItemsAndExperience(GameTestHelper helper) {
		TestSupport.floor(helper);
		ServerPlayer player = TestSupport.player(helper, net.minecraft.world.level.GameType.SURVIVAL, new net.minecraft.world.phys.Vec3(3.5, 1, 3.5));
		TestSupport.equip(player, ModItems.KEEPSAKE_CHARM);
		helper.runAfterDelay(5, () -> {
			Vec3 spot = player.position();
			ServerPlayer again = die(helper, player);
			helper.runAfterDelay(3, () -> {
				helper.assertValueEqual(dropped(helper, spot), 0, "things dropped");
				helper.assertValueEqual(again.getInventory().countItem(Items.DIAMOND), 5, "diamonds");
				helper.assertTrue(again.getItemBySlot(EquipmentSlot.HEAD).is(Items.IRON_HELMET), "helmet lost");
				helper.assertValueEqual(again.experienceLevel, 10, "levels");
				helper.assertTrue(Charm.isWearing(again, ModItems.KEEPSAKE_CHARM), "still worn");
				TestSupport.remove(again);
				helper.succeed();
			});
		});
	}

	@GameTest
	public void ownedButNotWornDoesNothing(GameTestHelper helper) {
		TestSupport.floor(helper);
		ServerPlayer player = TestSupport.player(helper, net.minecraft.world.level.GameType.SURVIVAL, new net.minecraft.world.phys.Vec3(3.5, 1, 3.5));
		Charm.learn(player, ModItems.KEEPSAKE_CHARM);
		helper.runAfterDelay(5, () -> {
			Vec3 spot = player.position();
			ServerPlayer again = die(helper, player);
			helper.runAfterDelay(3, () -> {
				helper.assertTrue(dropped(helper, spot) > 0, "nothing dropped (control)");
				helper.assertValueEqual(again.getInventory().countItem(Items.DIAMOND), 0, "diamonds");
				helper.assertValueEqual(again.experienceLevel, 0, "levels");
				TestSupport.remove(again);
				helper.succeed();
			});
		});
	}
}
