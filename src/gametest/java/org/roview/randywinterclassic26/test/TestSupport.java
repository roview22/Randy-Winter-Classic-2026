package org.roview.randywinterclassic26.test;

import java.util.UUID;

import com.mojang.authlib.GameProfile;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.DisconnectionDetails;
import net.minecraft.network.chat.Component;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.level.storage.TagValueOutput;
import net.minecraft.world.level.storage.ValueInput;
import io.netty.channel.embedded.EmbeddedChannel;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.network.protocol.game.ServerboundPlayerLoadedPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.CommonListenerCookie;
import net.minecraft.world.item.Item;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

import org.roview.randywinterclassic26.charm.Charm;

/** Shared setup: a stone floor and fake players that are really in the world (so server-tick powers see them). */
final class TestSupport {
	private TestSupport() {
	}

	/** Stone floor across the 8x8 test area at relative y = 0. */
	static void floor(GameTestHelper helper) {
		for (int x = 0; x < 8; x++) {
			for (int z = 0; z < 8; z++) {
				helper.setBlock(x, 0, z, Blocks.STONE);
			}
		}
	}

	static ServerPlayer survivalPlayer(GameTestHelper helper) {
		return player(helper, GameType.SURVIVAL, new Vec3(1.5, 1, 1.5));
	}

	/** A player joined to the server (in the player list) standing at {@code relative}, ready to take damage. */
	static ServerPlayer player(GameTestHelper helper, GameType mode, Vec3 relative) {
		ServerPlayer player = join(helper, mode, UUID.randomUUID(), null);
		Vec3 pos = helper.absoluteVec(relative);
		player.snapTo(pos.x, pos.y, pos.z, 0.0F, 0.0F);
		player.setInvulnerableTime(0);
		return player;
	}

	/** Log out and back in: the player is saved, removed, and loaded into a new player object, as on a relog. */
	static ServerPlayer rejoin(GameTestHelper helper, ServerPlayer old) {
		return rejoin(helper, old, () -> { });
	}

	/** A relog with something happening while they are away. */
	static ServerPlayer rejoin(GameTestHelper helper, ServerPlayer old, Runnable whileAway) {
		var registries = helper.getLevel().registryAccess();
		// Leaving first: the game saves a player after the leave events have run.
		old.connection.onDisconnect(new DisconnectionDetails(Component.literal("relog")));
		TagValueOutput output = TagValueOutput.createWithContext(ProblemReporter.DISCARDING, registries);
		old.saveWithoutId(output);
		CompoundTag saved = output.buildResult();
		whileAway.run();
		return join(helper, old.gameMode(), old.getUUID(), TagValueInput.create(ProblemReporter.DISCARDING, registries, saved));
	}

	private static ServerPlayer join(GameTestHelper helper, GameType mode, UUID id, ValueInput saved) {
		var server = helper.getLevel().getServer();
		CommonListenerCookie cookie = CommonListenerCookie.createInitial(new GameProfile(id, "test-player"), false);
		ServerPlayer player = new ServerPlayer(server, helper.getLevel(), cookie.gameProfile(), cookie.clientInformation()) {
			@Override
			public GameType gameMode() {
				return mode;
			}
		};
		if (saved != null) {
			player.load(saved);
		}
		Connection connection = new Connection(PacketFlow.SERVERBOUND);
		new EmbeddedChannel(connection);
		// Before joining, as vanilla does it: the mod may change abilities when a player joins.
		mode.updatePlayerAbilities(player.getAbilities());
		server.getPlayerList().placeNewPlayer(connection, player, cookie);
		// Fake clients never send "loaded"; without it the player is invulnerable.
		player.connection.handleAcceptPlayerLoad(new ServerboundPlayerLoadedPacket());
		return player;
	}

	/**
	 * Respawn as a real server does: it also points the connection at the new player. PlayerList.respawn alone leaves it
	 * on the old one, so teleporting the new player would move the dead one instead.
	 */
	static ServerPlayer respawn(ServerPlayer old, boolean keepData, Entity.RemovalReason reason) {
		ServerPlayer player = old.level().getServer().getPlayerList().respawn(old, keepData, reason);
		player.connection.player = player;
		return player;
	}

	/** Turn body and head to {@code yaw} (aiming uses the head; real clients keep the two in step). */
	static void face(ServerPlayer player, float yaw) {
		player.snapTo(player.getX(), player.getY(), player.getZ(), yaw, 0.0F);
		player.setYHeadRot(yaw);
		player.yHeadRotO = yaw;
	}

	/** Remove a test player from the server. Call before succeeding. */
	static void remove(ServerPlayer player) {
		player.level().getServer().getPlayerList().remove(player);
	}

	/** Unlock every notch, add {@code charms} to the collection and equip them. Fails the test if one won't go on. */
	static void equip(ServerPlayer player, Item... charms) {
		player.setAttached(Charm.UNLOCKED_NOTCHES, Charm.NOTCHES);
		for (Item charm : charms) {
			Charm.learn(player, charm);
			if (!Charm.equip(player, charm)) {
				throw new IllegalStateException("couldn't equip " + charm + ": " + Charm.checkEquip(player, charm));
			}
		}
	}

	/** Take every charm off (they stay in the collection). */
	static void unequipAll(ServerPlayer player) {
		for (Item charm : java.util.List.copyOf(Charm.equipped(player))) {
			Charm.unequip(player, charm);
		}
	}

	static BlockPos abs(GameTestHelper helper, int x, int y, int z) {
		return helper.absolutePos(new BlockPos(x, y, z));
	}
}
