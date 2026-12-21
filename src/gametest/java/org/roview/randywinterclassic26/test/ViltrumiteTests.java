package org.roview.randywinterclassic26.test;

import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.zombie.Husk;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

import org.roview.randywinterclassic26.item.ModItems;
import org.roview.randywinterclassic26.power.ViltrumiteCombat;
import org.roview.randywinterclassic26.power.ViltrumiteFlight;
import org.roview.randywinterclassic26.power.ViltrumiteMoves;
import org.roview.randywinterclassic26.power.ViltrumitePower;

/** The Shrimp Charm. Moves reach far, so each test runs in a batch of its own. */
public class ViltrumiteTests {
	@GameTest(environment = "randywinterclassic26-test:alone_viltrumite_stats_are_near_godlike", maxTicks = 60)
	public void statsAreNearGodlike(GameTestHelper helper) {
		ServerPlayer player = TestSupport.survivalPlayer(helper);
		helper.runAfterDelay(2, () -> {
			helper.assertValueEqual(player.getMaxHealth(), 20.0F, "health without the charm (control)");
			TestSupport.equip(player, ModItems.SHRIMP_CHARM);
			helper.runAfterDelay(3, () -> {
				helper.assertValueEqual(player.getMaxHealth(), 200.0F, "max health");
				helper.assertTrue(player.getAttributeValue(Attributes.ATTACK_DAMAGE) >= 40.0, "a punch kills the unarmored");
				helper.assertTrue(player.fireImmune(), "fireproof");
				TestSupport.remove(player);
				helper.succeed();
			});
		});
	}

	@GameTest(environment = "randywinterclassic26-test:alone_viltrumite_toughness_ignores_most_damage", maxTicks = 60)
	public void toughnessIgnoresMostDamage(GameTestHelper helper) {
		ServerPlayer player = TestSupport.survivalPlayer(helper);
		TestSupport.equip(player, ModItems.SHRIMP_CHARM);
		helper.runAfterDelay(3, () -> {
			player.setHealth(200.0F);
			// Magic skips armor, so this shows the cut alone.
			player.hurtServer(helper.getLevel(), player.damageSources().magic(), 100.0F);
			helper.assertTrue(Math.abs(player.getHealth() - 190.0F) < 0.01F, "health after 100 damage: " + player.getHealth());
			player.damageCooldownTime = 0;
			player.hurtServer(helper.getLevel(), player.damageSources().genericKill(), Float.MAX_VALUE);
			helper.assertTrue(player.isDeadOrDying(), "/kill still works");
			TestSupport.remove(player);
			helper.succeed();
		});
	}

	@GameTest(environment = "randywinterclassic26-test:alone_viltrumite_legendaries_and_viltrumites_get_through", maxTicks = 60)
	public void legendariesAndViltrumitesGetThrough(GameTestHelper helper) {
		ServerPlayer player = TestSupport.survivalPlayer(helper);
		ServerPlayer other = TestSupport.survivalPlayer(helper);
		TestSupport.equip(player, ModItems.SHRIMP_CHARM);
		TestSupport.equip(other, ModItems.SHRIMP_CHARM);
		helper.runAfterDelay(3, () -> {
			player.setHealth(200.0F);
			ViltrumitePower.legendary(() -> player.hurtServer(helper.getLevel(), player.damageSources().magic(), 20.0F));
			helper.assertValueEqual(player.getHealth(), 180.0F, "health after a Legendary strike");
			helper.assertValueEqual(ViltrumitePower.reduction(player, player.damageSources().playerAttack(other)), 0.0F, "reduction against a Viltrumite");
			helper.assertValueEqual(ViltrumitePower.reduction(player, player.damageSources().magic()), 0.9F, "reduction afterwards");
			TestSupport.remove(other);
			TestSupport.remove(player);
			helper.succeed();
		});
	}

	@GameTest(environment = "randywinterclassic26-test:alone_viltrumite_heals_fast", maxTicks = 80)
	public void healsFast(GameTestHelper helper) {
		ServerPlayer player = TestSupport.survivalPlayer(helper);
		TestSupport.equip(player, ModItems.SHRIMP_CHARM);
		helper.runAfterDelay(3, () -> {
			player.setHealth(100.0F);
			helper.runAfterDelay(40, () -> {
				helper.assertTrue(player.getHealth() >= 106.0F, "healed to " + player.getHealth());
				TestSupport.remove(player);
				helper.succeed();
			});
		});
	}

	@GameTest(environment = "randywinterclassic26-test:alone_viltrumite_breaks_what_one_shot_breaks", maxTicks = 20)
	public void breaksWhatOneShotBreaks(GameTestHelper helper) {
		Block[] breakable = {Blocks.STONE, Blocks.DIRT, Blocks.OAK_PLANKS, Blocks.STONE_BRICKS, Blocks.OBSIDIAN, Blocks.GLASS, Blocks.CHEST,
				Blocks.REINFORCED_DEEPSLATE};
		Block[] spared = {Blocks.BEDROCK, Blocks.BARRIER, Blocks.END_PORTAL_FRAME, Blocks.WATER, Blocks.LAVA, Blocks.AIR};
		for (Block block : breakable) {
			helper.assertTrue(ViltrumiteFlight.canSmash(block.defaultBlockState(), helper.getLevel(), BlockPos.ZERO), "can't smash " + block);
		}
		for (Block block : spared) {
			helper.assertFalse(ViltrumiteFlight.canSmash(block.defaultBlockState(), helper.getLevel(), BlockPos.ZERO), "can smash " + block);
		}
		helper.succeed();
	}

	/** A tough husk in front of a Viltrumite, with a wall of {@code block} behind it. */
	private static Husk victim(GameTestHelper helper, Block wall) {
		if (wall != null) {
			for (int y = 1; y < 4; y++) {
				for (int z = 1; z < 6; z++) {
					helper.setBlock(5, y, z, wall);
				}
			}
		}
		Husk husk = helper.spawn(EntityTypes.HUSK, new Vec3(3.5, 1, 3.5));
		husk.getAttribute(Attributes.MAX_HEALTH).setBaseValue(500.0);
		husk.getAttribute(Attributes.ARMOR).setBaseValue(0.0);
		husk.setHealth(500.0F);
		return husk;
	}

	@GameTest(environment = "randywinterclassic26-test:alone_viltrumite_charged_punch_sends_them_through_stone", maxTicks = 60)
	public void chargedPunchSendsThemThroughStone(GameTestHelper helper) {
		TestSupport.floor(helper);
		ServerPlayer player = TestSupport.player(helper, GameType.SURVIVAL, new Vec3(1.5, 1, 3.5));
		TestSupport.face(player, -90.0F);
		Husk husk = victim(helper, Blocks.STONE);
		helper.assertFalse(ViltrumiteMoves.punch(player), "punched without the charm (control)");
		TestSupport.equip(player, ModItems.SHRIMP_CHARM);
		helper.runAfterDelay(3, () -> {
			helper.assertTrue(ViltrumiteMoves.punch(player), "punch missed");
			helper.assertTrue(husk.getHealth() <= 440.0F, "punch damage, health " + husk.getHealth());
			helper.runAfterDelay(10, () -> {
				helper.assertTrue(husk.getX() > helper.absoluteVec(new Vec3(5.5, 1, 3.5)).x, "didn't fly through the stone wall");
				TestSupport.remove(player);
				helper.succeed();
			});
		});
	}

	@GameTest(environment = "randywinterclassic26-test:alone_viltrumite_bedrock_stops_a_punched_victim", maxTicks = 60)
	public void bedrockStopsAPunchedVictim(GameTestHelper helper) {
		TestSupport.floor(helper);
		ServerPlayer player = TestSupport.player(helper, GameType.SURVIVAL, new Vec3(1.5, 1, 3.5));
		TestSupport.face(player, -90.0F);
		Husk husk = victim(helper, Blocks.BEDROCK);
		TestSupport.equip(player, ModItems.SHRIMP_CHARM);
		helper.runAfterDelay(3, () -> {
			ViltrumiteMoves.punch(player);
			helper.runAfterDelay(10, () -> {
				helper.assertTrue(husk.getX() < helper.absoluteVec(new Vec3(5.0, 1, 3.5)).x, "went through planks");
				helper.assertBlockPresent(Blocks.BEDROCK, new BlockPos(5, 2, 3));
				helper.assertTrue(husk.getHealth() < 440.0F, "no crash damage, health " + husk.getHealth());
				TestSupport.remove(player);
				helper.succeed();
			});
		});
	}

	@GameTest(environment = "randywinterclassic26-test:alone_viltrumite_grab_carries_then_throws", maxTicks = 60)
	public void grabCarriesThenThrows(GameTestHelper helper) {
		TestSupport.floor(helper);
		ServerPlayer player = TestSupport.player(helper, GameType.SURVIVAL, new Vec3(1.5, 1, 3.5));
		TestSupport.face(player, -90.0F);
		Husk husk = victim(helper, null);
		husk.setNoAi(true);
		helper.assertFalse(ViltrumiteMoves.grab(player), "grabbed without the charm (control)");
		TestSupport.equip(player, ModItems.SHRIMP_CHARM);
		helper.runAfterDelay(3, () -> {
			helper.assertTrue(ViltrumiteMoves.grab(player), "grab missed");
			player.setPos(player.getX(), player.getY() + 3, player.getZ());
			helper.runAfterDelay(3, () -> {
				helper.assertTrue(husk.getY() > player.getY(), "victim didn't come along");
				husk.setNoAi(false);
				helper.assertTrue(ViltrumiteMoves.grab(player), "throw");
				helper.assertTrue(ViltrumiteMoves.held(player) == null, "still holding");
				helper.assertTrue(husk.getDeltaMovement().x > 2.0, "not thrown: " + husk.getDeltaMovement());
				TestSupport.remove(player);
				helper.succeed();
			});
		});
	}

	/**
	 * Vanilla disconnects a player who hangs in the air for 80 ticks; a grab can hold one for 160. The test server
	 * allows flight, so this reports the players as floating itself and runs their connections as a server would.
	 */
	@GameTest(environment = "randywinterclassic26-test:alone_viltrumite_grabbed_player_is_not_kicked", maxTicks = 160)
	public void grabbedPlayerIsNotKicked(GameTestHelper helper) {
		TestSupport.floor(helper);
		ServerPlayer player = TestSupport.player(helper, GameType.SURVIVAL, new Vec3(1.5, 1, 3.5));
		TestSupport.face(player, -90.0F);
		ServerPlayer victim = TestSupport.player(helper, GameType.SURVIVAL, new Vec3(3.5, 1, 3.5));
		ServerPlayer control = TestSupport.player(helper, GameType.SURVIVAL, new Vec3(1.5, 1, 6.5));
		TestSupport.equip(player, ModItems.SHRIMP_CHARM);
		// Registered out here: adding it from inside a scheduled step can make the framework run that step again.
		boolean[] hovering = {false};
		helper.onEachTick(() -> {
			if (hovering[0]) {
				hover(victim);
				hover(control);
			}
		});
		helper.runAfterDelay(3, () -> {
			helper.assertTrue(ViltrumiteMoves.grab(player), "grab missed");
			player.setPos(player.getX(), player.getY() + 3, player.getZ());
			hovering[0] = true;
			helper.runAfterDelay(120, () -> {
				helper.assertFalse(control.connection.isAcceptingMessages(), "a floating player wasn't kicked (control)");
				// A kick also ends the hold, so it is checked first.
				helper.assertTrue(victim.connection.isAcceptingMessages(), "the grabbed player was kicked");
				helper.assertTrue(ViltrumiteMoves.held(player) == victim, "not still held");
				TestSupport.remove(player);
				TestSupport.remove(victim);
				TestSupport.remove(control);
				helper.succeed();
			});
		});
	}

	private static void hover(ServerPlayer player) {
		if (!player.connection.isAcceptingMessages()) {
			return;
		}
		try {
			var floating = ServerGamePacketListenerImpl.class.getDeclaredField("clientIsFloating");
			floating.setAccessible(true);
			floating.setBoolean(player.connection, true);
		} catch (ReflectiveOperationException e) {
			throw new IllegalStateException(e);
		}
		player.connection.tick();
	}

	@GameTest(environment = "randywinterclassic26-test:alone_viltrumite_slam_hurts_all_around", maxTicks = 60)
	public void slamHurtsAllAround(GameTestHelper helper) {
		TestSupport.floor(helper);
		ServerPlayer player = TestSupport.player(helper, GameType.SURVIVAL, new Vec3(1.5, 1, 3.5));
		TestSupport.face(player, -90.0F);
		Husk husk = victim(helper, null);
		husk.setNoAi(true);
		helper.setBlock(1, 1, 5, Blocks.OBSIDIAN);
		helper.setBlock(2, 1, 5, Blocks.BEDROCK);
		TestSupport.equip(player, ModItems.SHRIMP_CHARM);
		helper.runAfterDelay(3, () -> {
			helper.assertTrue(ViltrumiteMoves.slam(player), "slam");
			helper.assertFalse(ViltrumiteMoves.slam(player), "no cooldown");
			helper.assertTrue(husk.getHealth() < 470.0F, "slam damage, health " + husk.getHealth());
			helper.assertBlockPresent(Blocks.AIR, new BlockPos(1, 1, 5));
				helper.assertBlockPresent(Blocks.BEDROCK, new BlockPos(2, 1, 5));
			helper.assertBlockPresent(Blocks.AIR, new BlockPos(1, 0, 3));
			// What the crater breaks drops: the obsidian comes out as an item, and so do the floor's blocks.
			var drops = helper.getLevel().getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class, player.getBoundingBox().inflate(12));
			helper.assertTrue(drops.stream().anyMatch(item -> item.getItem().is(net.minecraft.world.item.Items.OBSIDIAN)), "the broken obsidian dropped nothing");
			helper.assertTrue(drops.stream().noneMatch(item -> item.getItem().is(net.minecraft.world.item.Items.BEDROCK)), "bedrock dropped");
			TestSupport.remove(player);
			helper.succeed();
		});
	}

	/** Gentle mode: no slam, no damage, and a hold that lasts past the usual 8 seconds, ending in a soft landing. */
	@GameTest(environment = "randywinterclassic26-test:alone_viltrumite_gentle_mode", maxTicks = 230)
	public void gentleModeCarriesWithoutHurting(GameTestHelper helper) {
		TestSupport.floor(helper);
		ServerPlayer player = TestSupport.player(helper, GameType.SURVIVAL, new Vec3(1.5, 1, 3.5));
		TestSupport.face(player, -90.0F);
		Husk husk = victim(helper, null);
		husk.setNoAi(true);
		helper.assertFalse(ViltrumiteMoves.toggleGentle(player), "toggled gentle without the charm (control)");
		TestSupport.equip(player, ModItems.SHRIMP_CHARM);
		helper.assertTrue(ViltrumiteMoves.toggleGentle(player), "gentle didn't switch on");
		helper.runAfterDelay(3, () -> {
			helper.assertFalse(ViltrumiteMoves.slam(player), "slammed while gentle");
			helper.assertTrue(husk.getHealth() >= husk.getMaxHealth(), "hurt by a refused slam");
			helper.assertTrue(ViltrumiteMoves.grab(player), "grab missed");
			player.setPos(player.getX(), player.getY() + 3, player.getZ());
			helper.runAfterDelay(175, () -> {
				helper.assertTrue(ViltrumiteMoves.held(player) != null, "gentle hold ended after the usual limit");
				helper.assertTrue(husk.getHealth() >= husk.getMaxHealth(), "hurt while carried");
				helper.assertTrue(ViltrumiteMoves.grab(player), "put down");
				helper.assertTrue(ViltrumiteMoves.held(player) == null, "still holding");
				helper.assertTrue(husk.getDeltaMovement().x < 1.0, "thrown, not put down: " + husk.getDeltaMovement());
				helper.assertTrue(husk.hasEffect(net.minecraft.world.effect.MobEffects.SLOW_FALLING), "no soft landing");
				helper.assertTrue(ViltrumiteMoves.toggleGentle(player) == false, "gentle didn't switch off");
				helper.assertTrue(ViltrumiteMoves.slam(player), "no slam once gentle is off");
				TestSupport.remove(player);
				helper.succeed();
			});
		});
	}

	@GameTest(environment = "randywinterclassic26-test:alone_viltrumite_griefing", maxTicks = 60)
	public void griefingRuleProtectsTerrain(GameTestHelper helper) {
		TestSupport.floor(helper);
		ServerPlayer player = TestSupport.player(helper, GameType.SURVIVAL, new Vec3(1.5, 1, 3.5));
		TestSupport.face(player, -90.0F);
		victim(helper, Blocks.STONE);
		TestSupport.equip(player, ModItems.SHRIMP_CHARM);
		helper.getLevel().getGameRules().set(ViltrumiteCombat.GRIEFING, false, helper.getLevel().getServer());
		helper.runAfterDelay(3, () -> {
			ViltrumiteMoves.punch(player);
			ViltrumiteMoves.slam(player);
			helper.runAfterDelay(10, () -> {
				helper.assertBlockPresent(Blocks.STONE, new BlockPos(5, 2, 3));
				helper.assertBlockPresent(Blocks.STONE, new BlockPos(1, 0, 3));
				helper.getLevel().getGameRules().set(ViltrumiteCombat.GRIEFING, true, helper.getLevel().getServer());
				TestSupport.remove(player);
				helper.succeed();
			});
		});
	}
}
