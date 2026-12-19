package org.roview.randywinterclassic26.test;

import java.util.EnumSet;
import java.util.Set;

import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.Vec3;

import org.roview.randywinterclassic26.item.ModItems;
import org.roview.randywinterclassic26.power.MapPower;
import org.roview.randywinterclassic26.power.MapPower.Feature;

/** Map and Shroud Charms, against the real Xaero mods' effects. */
public class MapTests {
	private static Set<Feature> locked(ServerPlayer player) {
		Set<Feature> locked = EnumSet.noneOf(Feature.class);
		for (Feature feature : Feature.values()) {
			if (player.hasEffect(feature.lock())) {
				locked.add(feature);
			}
		}
		return locked;
	}

	@GameTest(maxTicks = 40)
	public void eachTierUnlocksMore(GameTestHelper helper) {
		Item[] charms = {null, ModItems.BASIC_MAP_CHARM, ModItems.MAP_CHARM, ModItems.SUPER_MAP_CHARM};
		ServerPlayer[] players = new ServerPlayer[charms.length];
		for (int i = 0; i < charms.length; i++) {
			players[i] = TestSupport.survivalPlayer(helper);
			if (charms[i] != null) {
				TestSupport.equip(players[i], charms[i]);
			}
		}
		helper.runAfterDelay(3, () -> {
			helper.assertValueEqual(locked(players[0]), EnumSet.allOf(Feature.class), "locked without a charm (control)");
			helper.assertValueEqual(locked(players[1]), EnumSet.complementOf(EnumSet.of(Feature.MINIMAP)), "locked with Basic");
			helper.assertValueEqual(locked(players[2]), EnumSet.complementOf(EnumSet.of(Feature.MINIMAP, Feature.WORLD_MAP)), "locked with Map");
			helper.assertValueEqual(locked(players[3]), EnumSet.noneOf(Feature.class), "locked with Super");
			TestSupport.unequipAll(players[3]);
			helper.runAfterDelay(3, () -> {
				helper.assertValueEqual(locked(players[3]), EnumSet.allOf(Feature.class), "locked after taking Super off");
				for (ServerPlayer player : players) {
					TestSupport.remove(player);
				}
				helper.succeed();
			});
		});
	}

	@GameTest(maxTicks = 40)
	public void locksComeBackAndCreativeIsFree(GameTestHelper helper) {
		ServerPlayer survival = TestSupport.survivalPlayer(helper);
		ServerPlayer creative = TestSupport.player(helper, GameType.CREATIVE, new Vec3(3.5, 1, 1.5));
		helper.runAfterDelay(3, () -> {
			helper.assertValueEqual(locked(creative), EnumSet.noneOf(Feature.class), "locked in creative");
			survival.removeAllEffects(); // what milk does
			helper.runAfterDelay(3, () -> {
				helper.assertValueEqual(locked(survival), EnumSet.allOf(Feature.class), "locked again after milk");
				// A lock someone else gave (timed, visible) isn't ours to remove.
				survival.removeAllEffects();
				survival.addEffect(new MobEffectInstance(Feature.MINIMAP.lock(), 1200));
				TestSupport.equip(survival, ModItems.SUPER_MAP_CHARM);
				helper.runAfterDelay(3, () -> {
					helper.assertValueEqual(locked(survival), EnumSet.of(Feature.MINIMAP), "locks left with Super");
					TestSupport.remove(survival);
					TestSupport.remove(creative);
					helper.succeed();
				});
			});
		});
	}

	@GameTest(maxTicks = 40)
	public void shroudHidesFromTheLocatorBar(GameTestHelper helper) {
		ServerPlayer player = TestSupport.survivalPlayer(helper);
		helper.assertTrue(player.getAttributeValue(Attributes.WAYPOINT_TRANSMIT_RANGE) > 0, "shown without Shroud (control)");
		TestSupport.equip(player, ModItems.SHROUD_CHARM);
		helper.runAfterDelay(3, () -> {
			helper.assertValueEqual(player.getAttributeValue(Attributes.WAYPOINT_TRANSMIT_RANGE), 0.0, "locator range with Shroud");
			TestSupport.unequipAll(player);
			helper.runAfterDelay(3, () -> {
				helper.assertTrue(player.getAttributeValue(Attributes.WAYPOINT_TRANSMIT_RANGE) > 0, "shown again after taking it off");
				TestSupport.remove(player);
				helper.succeed();
			});
		});
	}
}
