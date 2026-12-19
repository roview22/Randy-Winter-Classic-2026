package org.roview.randywinterclassic26.test;

import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.projectile.arrow.ThrownTrident;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.scores.PlayerTeam;

import org.roview.randywinterclassic26.charm.Charm;
import org.roview.randywinterclassic26.item.ModItems;
import org.roview.randywinterclassic26.power.PhoenixPower;
import org.roview.randywinterclassic26.power.ProjectilePowers;
import org.roview.randywinterclassic26.power.RivalPower;
import org.roview.randywinterclassic26.power.ViltrumiteCombat;
import org.roview.randywinterclassic26.power.ViltrumiteMoves;

/** Edge cases found while auditing: relogging, respawning, adventure mode, teams and logging out mid-power. */
public class AuditTests {
	private static ServerPlayer respawn(GameTestHelper helper, ServerPlayer player) {
		player.kill(helper.getLevel());
		return helper.getLevel().getServer().getPlayerList().respawn(player, false, Entity.RemovalReason.KILLED);
	}

	@GameTest(maxTicks = 40)
	public void charmStatsComeBackAfterRespawn(GameTestHelper helper) {
		TestSupport.floor(helper);
		ServerPlayer player = TestSupport.survivalPlayer(helper);
		TestSupport.equip(player, ModItems.SUPER_HEALTH_CHARM, ModItems.BASIC_STRENGTH_CHARM);
		helper.runAfterDelay(3, () -> {
			helper.assertValueEqual(player.getMaxHealth(), 44.0F, "max health before dying");
			double damage = player.getAttributeValue(Attributes.ATTACK_DAMAGE);
			ServerPlayer again = respawn(helper, player);
			helper.runAfterDelay(3, () -> {
				helper.assertValueEqual(again.getMaxHealth(), 44.0F, "max health after respawning");
				helper.assertValueEqual(again.getHealth(), 44.0F, "respawns at full health");
				helper.assertValueEqual(again.getAttributeValue(Attributes.ATTACK_DAMAGE), damage, "damage after respawning");
				TestSupport.remove(again);
				helper.succeed();
			});
		});
	}

	@GameTest(maxTicks = 40)
	public void relogKeepsExtraHealth(GameTestHelper helper) {
		TestSupport.floor(helper);
		ServerPlayer player = TestSupport.survivalPlayer(helper);
		TestSupport.equip(player, ModItems.SUPER_HEALTH_CHARM);
		helper.runAfterDelay(3, () -> {
			player.setHealth(37.0F);
			ServerPlayer again = TestSupport.rejoin(helper, player);
			helper.runAfterDelay(1, () -> {
				helper.assertValueEqual(again.getMaxHealth(), 44.0F, "max health after relog");
				// The Super Health Charm may have healed a half heart meanwhile.
				helper.assertTrue(again.getHealth() >= 37.0F, "health lost on relog: " + again.getHealth());
				TestSupport.remove(again);
				helper.succeed();
			});
		});
	}

	@GameTest(environment = "randywinterclassic26-test:alone_audit_flashtime", maxTicks = 40)
	public void flashtimeEndsWithTheCharm(GameTestHelper helper) {
		TestSupport.floor(helper);
		ServerPlayer speedster = TestSupport.survivalPlayer(helper);
		ServerPlayer other = TestSupport.player(helper, GameType.SURVIVAL, new Vec3(4.5, 1, 4.5));
		TestSupport.equip(speedster, ModItems.RIVAL_CHARM);
		RivalPower.flashtime(speedster);
		helper.assertTrue(RivalPower.isSlowed(other), "slowed while it runs (control)");
		TestSupport.unequipAll(speedster);
		helper.assertTrue(!RivalPower.isSlowed(other), "still slowed after the charm came off");
		TestSupport.remove(speedster);
		TestSupport.remove(other);
		helper.succeed();
	}

	@GameTest(environment = "randywinterclassic26-test:alone_audit_phase_logout", maxTicks = 40)
	public void loggingOutInsideAWallWhilePhasingDoesNotTrapYou(GameTestHelper helper) {
		TestSupport.floor(helper);
		ServerPlayer player = TestSupport.player(helper, GameType.SURVIVAL, new Vec3(1.5, 1, 1.5));
		TestSupport.equip(player, ModItems.RIVAL_CHARM);
		for (int y = 1; y <= 2; y++) {
			helper.setBlock(4, y, 1, Blocks.STONE);
		}
		helper.assertTrue(RivalPower.startPhasing(player), "phasing");
		Vec3 wall = helper.absoluteVec(new Vec3(4.5, 1, 1.5));
		player.snapTo(wall.x, wall.y, wall.z);
		ServerPlayer again = TestSupport.rejoin(helper, player);
		helper.assertTrue(helper.getLevel().noCollision(again), "logged back in inside the wall");
		TestSupport.remove(again);
		helper.succeed();
	}

	@GameTest(environment = "randywinterclassic26-test:alone_audit_grab_logout", maxTicks = 40)
	public void loggingOutDropsWhatYouWereCarrying(GameTestHelper helper) {
		TestSupport.floor(helper);
		ServerPlayer player = TestSupport.survivalPlayer(helper);
		TestSupport.equip(player, ModItems.SHRIMP_CHARM);
		TestSupport.face(player, 0.0F);
		LivingEntity cow = helper.spawnWithNoFreeWill(EntityTypes.COW, new Vec3(1.5, 1, 3.5));
		helper.assertTrue(ViltrumiteMoves.grab(player), "grabbed");
		ServerPlayer again = TestSupport.rejoin(helper, player);
		helper.assertTrue(ViltrumiteMoves.held(again) == null, "still holding the cow after logging back in");
		TestSupport.remove(again);
		cow.discard();
		helper.succeed();
	}

	@GameTest(environment = "randywinterclassic26-test:alone_audit_friendly_fire", maxTicks = 40)
	public void teammatesCannotBeManhandled(GameTestHelper helper) {
		TestSupport.floor(helper);
		ServerPlayer player = TestSupport.survivalPlayer(helper);
		ServerPlayer mate = TestSupport.player(helper, GameType.SURVIVAL, new Vec3(1.5, 1, 3.5));
		var scoreboard = helper.getLevel().getScoreboard();
		PlayerTeam team = scoreboard.addPlayerTeam("audit-team");
		team.setAllowFriendlyFire(false);
		// Test players share a name, and teams go by name.
		scoreboard.addPlayerToTeam(player.getScoreboardName(), team);
		TestSupport.equip(player, ModItems.SHRIMP_CHARM);
		TestSupport.face(player, 0.0F);
		boolean grabbed = ViltrumiteMoves.grab(player);
		boolean slammed = ViltrumiteMoves.slam(player);
		Vec3 pushed = mate.getDeltaMovement();
		scoreboard.removePlayerTeam(team);
		TestSupport.remove(player);
		TestSupport.remove(mate);
		helper.assertTrue(!grabbed, "grabbed a teammate with friendly fire off");
		helper.assertTrue(slammed && pushed.horizontalDistance() < 0.1, "slam threw a teammate: " + pushed);
		helper.succeed();
	}

	@GameTest(environment = "randywinterclassic26-test:alone_audit_phoenix_creative", maxTicks = 40)
	public void phoenixBurstLeavesCreativePlayersAlone(GameTestHelper helper) {
		TestSupport.floor(helper);
		ServerPlayer player = TestSupport.survivalPlayer(helper);
		ServerPlayer builder = TestSupport.player(helper, GameType.CREATIVE, new Vec3(1.5, 1, 3.5));
		builder.getAbilities().invulnerable = true;
		LivingEntity cow = helper.spawnWithNoFreeWill(EntityTypes.COW, new Vec3(4.5, 1, 1.5));
		TestSupport.equip(player, ModItems.PHOENIX_CHARM);
		helper.assertTrue(PhoenixPower.tryRebirth(player, helper.getLevel().damageSources().generic()), "reborn");
		boolean cowBurns = cow.getRemainingFireTicks() > 0;
		boolean builderBurns = builder.getRemainingFireTicks() > 0;
		Vec3 pushed = builder.getDeltaMovement();
		TestSupport.remove(player);
		TestSupport.remove(builder);
		cow.discard();
		helper.assertTrue(cowBurns, "the cow burns (control)");
		helper.assertTrue(!builderBurns && pushed.horizontalDistance() < 0.1, "a creative player was burned or thrown");
		helper.succeed();
	}

	@GameTest
	public void growthDoesNotWorkInAdventureMode(GameTestHelper helper) {
		TestSupport.floor(helper);
		ServerPlayer player = TestSupport.survivalPlayer(helper);
		TestSupport.equip(player, ModItems.GROWTH_CHARM);
		BlockPos crop = new BlockPos(3, 2, 3);
		helper.setBlock(3, 1, 3, Blocks.FARMLAND);
		helper.setBlock(crop, Blocks.WHEAT);
		player.getAbilities().mayBuild = false;
		BlockPos at = helper.absolutePos(crop);
		UseBlockCallback.EVENT.invoker().interact(player, helper.getLevel(), InteractionHand.MAIN_HAND,
				new BlockHitResult(Vec3.atCenterOf(at), net.minecraft.core.Direction.UP, at, false));
		helper.assertValueEqual(helper.getBlockState(crop).getValue(CropBlock.AGE), 0, "crop grown in adventure mode");
		TestSupport.remove(player);
		helper.succeed();
	}

	@GameTest(environment = "randywinterclassic26-test:alone_audit_punch_adventure", maxTicks = 40)
	public void viltrumiteInAdventureModeBreaksNothing(GameTestHelper helper) {
		TestSupport.floor(helper);
		ServerPlayer player = TestSupport.survivalPlayer(helper);
		TestSupport.equip(player, ModItems.SHRIMP_CHARM);
		player.getAbilities().mayBuild = false;
		ViltrumiteMoves.slam(player);
		for (int x = 0; x < 8; x++) {
			for (int z = 0; z < 8; z++) {
				helper.assertBlockPresent(Blocks.STONE, new BlockPos(x, 0, z));
			}
		}
		helper.assertTrue(!ViltrumiteCombat.maySmash(player), "may smash in adventure mode");
		player.getAbilities().mayBuild = true;
		helper.assertTrue(ViltrumiteCombat.maySmash(player), "may smash in survival (control)");
		TestSupport.remove(player);
		helper.succeed();
	}

	private static ThrownTrident trident(GameTestHelper helper, ServerPlayer owner) {
		ThrownTrident trident = helper.spawn(EntityTypes.TRIDENT, new Vec3(1.5, 3, 1.5));
		trident.setOwner(owner);
		trident.setDeltaMovement(0, 0, 1.0);
		return trident;
	}

	@GameTest(environment = "randywinterclassic26-test:alone_audit_homing_return", maxTicks = 40, skyAccess = true)
	public void homingLeavesAReturningTridentAlone(GameTestHelper helper) {
		TestSupport.floor(helper);
		ServerPlayer player = TestSupport.survivalPlayer(helper);
		TestSupport.equip(player, ModItems.HOMING_CHARM);
		LivingEntity zombie = helper.spawnWithNoFreeWill(EntityTypes.ZOMBIE, new Vec3(3.5, 1, 6.5));
		ThrownTrident flying = trident(helper, player);
		ProjectilePowers.steer(flying, false);
		boolean steers = flying.getDeltaMovement().x > 0.01;
		flying.setDeltaMovement(0, 0, 1.0);
		// How a loyalty trident flies home.
		flying.setNoPhysics(true);
		ProjectilePowers.steer(flying, false);
		double drift = flying.getDeltaMovement().x;
		flying.discard();
		zombie.discard();
		TestSupport.remove(player);
		helper.assertTrue(steers, "an outgoing trident homes (control)");
		helper.assertValueEqual(drift, 0.0, "a returning trident was pulled off course");
		helper.succeed();
	}

	@GameTest(environment = "randywinterclassic26-test:alone_audit_homing_wall", maxTicks = 40, skyAccess = true)
	public void homingIgnoresTargetsBehindWalls(GameTestHelper helper) {
		TestSupport.floor(helper);
		ServerPlayer player = TestSupport.survivalPlayer(helper);
		TestSupport.equip(player, ModItems.HOMING_CHARM);
		for (int x = 0; x <= 2; x++) {
			for (int y = 1; y <= 5; y++) {
				helper.setBlock(x, y, 4, Blocks.STONE);
			}
		}
		// Straight ahead but hidden, and off to the side in the open.
		LivingEntity hidden = helper.spawnWithNoFreeWill(EntityTypes.ZOMBIE, new Vec3(1.5, 2, 6.5));
		LivingEntity open = helper.spawnWithNoFreeWill(EntityTypes.ZOMBIE, new Vec3(5.5, 2, 6.5));
		ThrownTrident flying = trident(helper, player);
		ProjectilePowers.steer(flying, false);
		double turned = flying.getDeltaMovement().x;
		flying.discard();
		hidden.discard();
		open.discard();
		TestSupport.remove(player);
		helper.assertTrue(turned > 0.01, "didn't turn to the visible zombie");
		helper.succeed();
	}

	@GameTest(maxTicks = 40)
	public void returningFromTheEndKeepsCharmHealth(GameTestHelper helper) {
		TestSupport.floor(helper);
		ServerPlayer player = TestSupport.survivalPlayer(helper);
		TestSupport.equip(player, ModItems.SUPER_HEALTH_CHARM);
		helper.runAfterDelay(3, () -> {
			player.setHealth(33.0F);
			// The respawn vanilla does for the end portal: everything is kept.
			ServerPlayer again = helper.getLevel().getServer().getPlayerList().respawn(player, true, Entity.RemovalReason.CHANGED_DIMENSION);
			helper.assertValueEqual(again.getMaxHealth(), 44.0F, "max health");
			helper.assertTrue(again.getHealth() >= 33.0F, "health lost: " + again.getHealth());
			TestSupport.remove(again);
			helper.succeed();
		});
	}

	@GameTest(maxTicks = 40, skyAccess = true)
	public void relogInMidAirKeepsYouFlying(GameTestHelper helper) {
		TestSupport.floor(helper);
		ServerPlayer player = TestSupport.survivalPlayer(helper);
		ServerPlayer walker = TestSupport.player(helper, GameType.SURVIVAL, new Vec3(4.5, 1, 4.5));
		TestSupport.equip(player, ModItems.ICARUS_CHARM);
		TestSupport.equip(walker, ModItems.ICARUS_CHARM);
		helper.runAfterDelay(3, () -> {
			player.getAbilities().flying = true;
			helper.runAfterDelay(2, () -> {
				ServerPlayer again = TestSupport.rejoin(helper, player);
				ServerPlayer onFoot = TestSupport.rejoin(helper, walker);
				helper.assertTrue(again.getAbilities().flying, "dropped out of the sky on relog");
				helper.assertTrue(!onFoot.getAbilities().flying, "took off on relog without having been flying");
				TestSupport.remove(again);
				TestSupport.remove(onFoot);
				helper.succeed();
			});
		});
	}
}
