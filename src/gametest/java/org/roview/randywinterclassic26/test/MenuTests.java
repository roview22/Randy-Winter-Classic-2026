package org.roview.randywinterclassic26.test;

import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.Vec3;

import org.roview.randywinterclassic26.charm.Charm;
import org.roview.randywinterclassic26.charm.CharmItem;
import org.roview.randywinterclassic26.charm.CharmMenu;
import org.roview.randywinterclassic26.item.ModItems;
import org.roview.randywinterclassic26.power.CombatLock;

/** The Charms menu: its order, and the rule that charms can't be changed in combat. */
public class MenuTests {
	@GameTest
	public void charmsAreListedByRarityWithShrimpLast(GameTestHelper helper) {
		var charms = ModItems.CHARMS;
		for (int i = 1; i < charms.size(); i++) {
			helper.assertTrue(charms.get(i - 1).rarity().ordinal() <= charms.get(i).rarity().ordinal(),
					charms.get(i - 1) + " is listed before the lower " + charms.get(i));
		}
		helper.assertTrue(charms.get(charms.size() - 1) == ModItems.SHRIMP_CHARM, "Shrimp isn't last");
		helper.assertTrue(charms.get(0).rarity() == org.roview.randywinterclassic26.charm.CharmRarity.COMMON, "doesn't start with a Common");
		helper.succeed();
	}

	/**
	 * Default keys are shared on purpose: the powers on V (One Shot, Enderman, The Rival, Shrimp's slam, Portal's
	 * blue) and on C (Shrimp's grab, Portal's orange) can never be worn together, so one key never does two jobs.
	 * If a notch cost changes so that two of them fit, give one a key of its own (see CLAUDE.md, Keys).
	 */
	@GameTest
	public void charmsSharingADefaultKeyCannotBeWornTogether(GameTestHelper helper) {
		java.util.List<java.util.List<net.minecraft.world.item.Item>> groups = java.util.List.of(
				java.util.List.of(ModItems.HEARTBEAM_CHARM, ModItems.ENDERMAN_CHARM, ModItems.RIVAL_CHARM, ModItems.SHRIMP_CHARM, ModItems.PORTAL_CHARM),
				java.util.List.of(ModItems.SHRIMP_CHARM, ModItems.PORTAL_CHARM));
		for (var group : groups) {
			for (var first : group) {
				for (var second : group) {
					if (first == second) {
						continue;
					}
					ServerPlayer player = TestSupport.survivalPlayer(helper);
					player.setAttached(Charm.UNLOCKED_NOTCHES, Charm.NOTCHES);
					Charm.learn(player, first);
					Charm.learn(player, second);
					helper.assertTrue(Charm.equip(player, first), first + " doesn't fit alone");
					helper.assertTrue(Charm.checkEquip(player, second) != Charm.EquipResult.OK, first + " and " + second + " share a key but fit together");
					TestSupport.remove(player);
				}
			}
		}
		helper.succeed();
	}

	private static boolean click(ServerPlayer player, net.minecraft.world.item.Item charm) {
		CharmMenu menu = new CharmMenu(1, player.getInventory());
		return menu.clickMenuButton(player, CharmMenu.toggleButton(ModItems.CHARMS.indexOf((CharmItem) charm)));
	}

	@GameTest(maxTicks = 60)
	public void charmsCantBeChangedInCombat(GameTestHelper helper) {
		TestSupport.floor(helper);
		ServerPlayer player = TestSupport.survivalPlayer(helper);
		player.setAttached(Charm.UNLOCKED_NOTCHES, Charm.NOTCHES);
		Charm.learn(player, ModItems.GROWTH_CHARM);
		Charm.learn(player, ModItems.QUIVER_CHARM);
		var cow = helper.spawnWithNoFreeWill(EntityTypes.COW, new Vec3(3.5, 1, 3.5));
		helper.runAfterDelay(3, () -> {
			helper.assertTrue(click(player, ModItems.GROWTH_CHARM) && Charm.isWearing(player, ModItems.GROWTH_CHARM), "couldn't equip out of combat (control)");
			// Hitting something starts the lock.
			cow.hurtServer(helper.getLevel(), player.damageSources().playerAttack(player), 1.0F);
			helper.assertTrue(CombatLock.remaining(player) > CombatLock.LOCK_TICKS - 5, "no lock after dealing damage");
			helper.assertFalse(click(player, ModItems.QUIVER_CHARM), "equipped in combat");
			helper.assertFalse(click(player, ModItems.GROWTH_CHARM), "took off in combat");
			helper.assertTrue(Charm.isWearing(player, ModItems.GROWTH_CHARM) && !Charm.isWearing(player, ModItems.QUIVER_CHARM), "loadout changed in combat");
			// Taking damage locks as well, and the lock runs out.
			CombatLock.clear(player);
			player.setInvulnerableTime(0);
			player.hurtServer(helper.getLevel(), player.damageSources().generic(), 1.0F);
			helper.assertTrue(CombatLock.remaining(player) > 0, "no lock after taking damage");
			CombatLock.clear(player);
			helper.assertTrue(click(player, ModItems.GROWTH_CHARM) && !Charm.isWearing(player, ModItems.GROWTH_CHARM), "couldn't take off after the lock ended");
			TestSupport.remove(player);
			helper.succeed();
		});
	}

	@GameTest(maxTicks = 40)
	public void creativePlayersAreNeverLocked(GameTestHelper helper) {
		TestSupport.floor(helper);
		ServerPlayer player = TestSupport.player(helper, GameType.CREATIVE, new Vec3(1.5, 1, 1.5));
		player.setAttached(Charm.UNLOCKED_NOTCHES, Charm.NOTCHES);
		Charm.learn(player, ModItems.GROWTH_CHARM);
		helper.runAfterDelay(3, () -> {
			CombatLock.mark(player);
			helper.assertValueEqual(CombatLock.remaining(player), 0, "creative lock");
			helper.assertTrue(click(player, ModItems.GROWTH_CHARM) && Charm.isWearing(player, ModItems.GROWTH_CHARM), "creative player couldn't equip");
			TestSupport.remove(player);
			helper.succeed();
		});
	}
}
