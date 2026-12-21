package org.roview.randywinterclassic26.test.client;

import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestDedicatedServerConnection;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestDedicatedServerContext;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Item;

import org.roview.randywinterclassic26.charm.Charm;
import org.roview.randywinterclassic26.item.ModItems;

/**
 * The real client against a real dedicated server (not the integrated one), so anything that only breaks over the
 * network or on the server's side of the mod shows up: the Viltrumite slam and a few other powers with their client keys.
 */
public class DedicatedServerClientTest implements FabricClientGameTest {
	private static void equip(ServerPlayer player, Item... charms) {
		player.setAttached(Charm.UNLOCKED_NOTCHES, Charm.NOTCHES);
		for (Item charm : java.util.List.copyOf(Charm.equipped(player))) {
			Charm.unequip(player, charm);
		}
		for (Item charm : charms) {
			Charm.learn(player, charm);
			Charm.equip(player, charm);
		}
	}

	private static void check(boolean condition, String message) {
		if (!condition) {
			throw new AssertionError(message);
		}
	}

	@Override
	public void runTest(ClientGameTestContext context) {
		try (TestDedicatedServerContext server = context.worldBuilder().createServer()) {
			try (TestDedicatedServerConnection connection = server.connect()) {
				connection.waitForChunksRender();
				server.runCommand("gamemode survival @a");
				server.runCommand("time set noon");
				context.waitTicks(10);

				server.runOnServer(s -> equip(s.getPlayerList().getPlayers().getFirst(), ModItems.SHRIMP_CHARM));
				context.waitTicks(10);
				context.takeScreenshot("server_00_joined");

				// Time the slam's server work directly, standing on the ground.
				for (int attempt = 0; attempt < 3; attempt++) {
					int n = attempt;
					server.runOnServer(s -> {
						ServerPlayer player = s.getPlayerList().getPlayers().getFirst();
						player.teleportTo(player.getX() + 20, player.getY(), player.getZ());
						long start = System.nanoTime();
						player.removeAttached(org.roview.randywinterclassic26.power.Cooldowns.SLAM);
						boolean ok = org.roview.randywinterclassic26.power.ViltrumiteMoves.slam(player);
						System.out.println("SLAM-TIME " + n + " ok=" + ok + " " + (System.nanoTime() - start) / 1_000_000 + " ms, items "
								+ s.overworld().getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class, player.getBoundingBox().inflate(40)).size());
					});
					context.waitTicks(60);
				}
				context.takeScreenshot("server_01_after_slam");
				check(context.computeOnClient(client -> client.player != null && client.getConnection() != null), "disconnected after the slam");

				// Again, flying: take off, then slam.
				server.runOnServer(s -> {
					ServerPlayer player = s.getPlayerList().getPlayers().getFirst();
					player.teleportTo(player.getX(), player.getY() + 30, player.getZ());
				});
				context.waitTicks(6);
				context.getInput().pressKey(options -> options.keyJump);
				context.waitTicks(3);
				context.getInput().pressKey(options -> options.keyJump);
				context.waitTicks(20);
				context.runOnClient(client -> client.player.setXRot(60.0F));
				context.getInput().pressKey(InputConstants.KEY_V);
				context.waitTicks(40);
				context.takeScreenshot("server_02_after_flying_slam");
				check(context.computeOnClient(client -> client.player != null && client.getConnection() != null), "disconnected after the flying slam");

				// Xaero's waypoint keys with no Super Map: its waypoints are locked, and its own code crashed the client here.
				server.runOnServer(s -> equip(s.getPlayerList().getPlayers().getFirst(), ModItems.BASIC_MAP_CHARM));
				context.waitTicks(20);
				for (int key : new int[] {InputConstants.KEY_B, InputConstants.KEY_U}) {
					context.getInput().pressKey(key);
					context.waitTicks(10);
					String screen = context.computeOnClient(client -> String.valueOf(client.gui.screen()));
					System.out.println("LOCKED-KEY " + key + " -> " + screen);
					check(!screen.contains("xaero.common.gui.Gui"), "a locked Xaero waypoint screen opened: " + screen);
					context.runOnClient(client -> client.gui.setScreen(null));
				}
				context.takeScreenshot("server_02b_waypoints_locked");

				// Enderman with the Super Map: teleport with V.
				server.runOnServer(s -> {
					ServerPlayer player = s.getPlayerList().getPlayers().getFirst();
					player.teleportTo(player.getX(), 80, player.getZ());
					equip(player, ModItems.ENDERMAN_CHARM, ModItems.SUPER_MAP_CHARM);
				});
				context.waitTicks(20);
				context.runOnClient(client -> client.player.setXRot(10.0F));
				net.minecraft.world.phys.Vec3 from = context.computeOnClient(client -> client.player.position());
				context.getInput().pressKey(InputConstants.KEY_V);
				context.waitTicks(20);
				context.takeScreenshot("server_03_enderman_teleport");
				check(context.computeOnClient(client -> client.player != null && client.getConnection() != null), "disconnected after the teleport");
				double moved = context.computeOnClient(client -> client.player.position().distanceTo(from));
				System.out.println("TELEPORT-MOVED " + moved);
				check(moved > 5, "the Enderman teleport didn't move the player: " + moved);

				// Xaero's own "add waypoint" key (B) on its own.
				context.getInput().pressKey(InputConstants.KEY_B);
				context.waitTicks(10);
				System.out.println("B-SCREEN " + context.computeOnClient(client -> String.valueOf(client.gui.screen())));
				context.takeScreenshot("server_04_after_b");
			}
		}
	}
}
