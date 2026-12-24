package org.roview.randywinterclassic26.test.client;

import java.util.List;

import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestDedicatedServerConnection;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestDedicatedServerContext;
import net.minecraft.client.CameraType;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Item;

import org.roview.randywinterclassic26.charm.Charm;
import org.roview.randywinterclassic26.charm.ShrimpFall;
import org.roview.randywinterclassic26.charm.ShrimpFragments;
import org.roview.randywinterclassic26.charm.ShrimpThrone;
import org.roview.randywinterclassic26.client.charms.CharmScreen;
import org.roview.randywinterclassic26.item.ModItems;

/**
 * Screenshots of the newer things a real client draws, against a dedicated server: worn charms on the HUD, the player
 * list, the One Shot's wind-up and recoil, the menu around the Viltrumite, and the show of its fall.
 */
public class LatestFeaturesClientTest implements FabricClientGameTest {
	private static void check(boolean condition, String message) {
		if (!condition) {
			throw new AssertionError(message);
		}
	}

	private static ServerPlayer player(net.minecraft.server.MinecraftServer server) {
		return server.getPlayerList().getPlayers().getFirst();
	}

	private static void wear(TestDedicatedServerContext server, Item... charms) {
		server.runOnServer(s -> {
			ServerPlayer player = player(s);
			player.setAttached(Charm.UNLOCKED_NOTCHES, Charm.NOTCHES);
			for (Item charm : List.copyOf(Charm.equipped(player))) {
				Charm.unequip(player, charm);
			}
			for (Item charm : charms) {
				Charm.learn(player, charm);
				check(Charm.equip(player, charm), "couldn't equip " + charm);
			}
		});
	}

	@Override
	public void runTest(ClientGameTestContext context) {
		try (TestDedicatedServerContext server = context.worldBuilder().createServer()) {
			try (TestDedicatedServerConnection connection = server.connect()) {
				connection.waitForChunksRender();
				server.runCommand("gamemode survival @a");
				server.runCommand("time set noon");
				context.waitTicks(20);
				// The test mod switches the one-Viltrumite rules off for the server tests.
				server.runOnServer(s -> ShrimpThrone.setEnforced(true));

				// Worn charms top left, and the player list.
				wear(server, ModItems.MAGNET_CHARM, ModItems.PHOENIX_CHARM, ModItems.FEATHER_CHARM);
				context.waitTicks(200);
				context.takeScreenshot("latest_00_hud");
				context.getInput().holdKey(options -> options.keyPlayerList);
				context.waitTicks(5);
				context.takeScreenshot("latest_01_player_list");
				context.getInput().releaseKey(options -> options.keyPlayerList);

				// One Shot: the wind-up from behind, then the recoil.
				wear(server, ModItems.HEARTBEAM_CHARM);
				context.runOnClient(client -> client.options.setCameraType(CameraType.THIRD_PERSON_BACK));
				context.getInput().lookAt(0.0F, 0.0F);
				context.waitTicks(10);
				double z = context.computeOnClient(client -> client.player.getZ());
				context.getInput().pressKey(InputConstants.KEY_V);
				context.waitTicks(14);
				context.takeScreenshot("latest_02_one_shot_charging");
				context.waitTicks(14);
				context.takeScreenshot("latest_03_one_shot_firing");
				context.waitTicks(20);
				double thrown = z - context.computeOnClient(client -> client.player.getZ());
				System.out.println("RECOIL " + thrown);
				check(thrown > 1.0, "the client wasn't thrown back: " + thrown);
				context.runOnClient(client -> client.options.setCameraType(CameraType.FIRST_PERSON));

				// The beam itself, seen by its owner.
				server.runOnServer(s -> player(s).removeAttached(org.roview.randywinterclassic26.power.Cooldowns.HEARTBEAM));
				context.getInput().lookAt(90.0F, 5.0F);
				context.waitTicks(10);
				context.getInput().pressKey(InputConstants.KEY_V);
				context.waitTicks(26);
				context.takeScreenshot("latest_03b_one_shot_beam");
				context.waitTicks(20);

				// The menu before becoming the Viltrumite: one click only warns.
				wear(server);
				server.runOnServer(s -> {
					ShrimpThrone.reset(s);
					ShrimpFragments.ALL.forEach(fragment -> ShrimpFragments.grant(player(s), fragment));
					Charm.learn(player(s), ModItems.SHRIMP_CHARM);
				});
				context.waitTicks(100);
				context.getInput().pressKey(InputConstants.KEY_K);
				context.waitForScreen(CharmScreen.class);
				context.waitTicks(10);
				click(context);
				context.takeScreenshot("latest_04_viltrumite_warning");
				check(!context.computeOnClient(client -> Charm.isWearing(client.player, ModItems.SHRIMP_CHARM)), "one click was enough");
				click(context);
				context.waitTicks(10);
				context.takeScreenshot("latest_05_viltrumite_worn");
				check(context.computeOnClient(client -> Charm.isWearing(client.player, ModItems.SHRIMP_CHARM)), "not worn after two clicks");
				context.runOnClient(client -> client.player.closeContainer());
				context.waitTicks(10);

				// The show, watched from a way off, then as the Viltrumite.
				for (boolean asViltrumite : new boolean[] {false, true}) {
					String who = asViltrumite ? "viltrumite" : "bystander";
					server.runOnServer(s -> {
						ServerPlayer player = player(s);
						ShrimpThrone.reset(s);
						player.teleportTo(player.getX() + 200, 90, player.getZ());
					});
					connection.waitForChunksRender();
					context.waitTicks(60);
					server.runOnServer(s -> ShrimpFall.preview(player(s), asViltrumite));
					context.getInput().lookAt(0.0F, -55.0F);
					int at = 0;
					for (int when : new int[] {20, 110, 250, 330, 390, 404, 440, 500, 560, 600, 640, 690}) {
						context.waitTicks(when - at);
						at = when;
						context.takeScreenshot("latest_show_" + who + "_" + String.format("%03d", when));
					}
					context.waitTicks(ShrimpFall.END - at + 40);
					context.takeScreenshot("latest_show_" + who + "_after");
					check(context.computeOnClient(client -> client.player != null && client.player.isAlive()), "died or disconnected in the show");
				}

				// The Pure stage: the fall itself, then the menu.
				server.runOnServer(s -> {
					ShrimpThrone.reset(s);
					ServerPlayer player = player(s);
					Charm.equip(player, ModItems.SHRIMP_CHARM);
				});
				context.waitTicks(10);
				server.runOnServer(s -> {
					ServerPlayer player = player(s);
					player.kill(player.level());
				});
				context.waitTicks(20);
				context.takeScreenshot("latest_06_fallen");
				check(context.computeOnClient(client -> client.player.isAlive() && !Charm.isWearing(client.player, ModItems.SHRIMP_CHARM)), "not spared");
				context.waitTicks(ShrimpFall.END);
				server.runOnServer(s -> {
					ShrimpFragments.ALL.forEach(fragment -> ShrimpFragments.grant(player(s), fragment));
					Charm.learn(player(s), ModItems.SHRIMP_CHARM);
					Charm.equip(player(s), ModItems.SHRIMP_CHARM);
				});
				context.waitTicks(100);
				context.takeScreenshot("latest_07_pure_shrimp_hud");
				check(context.computeOnClient(client -> client.player.getMaxHealth() == 20.0F), "a Pure Viltrumite's health");
				context.getInput().pressKey(InputConstants.KEY_K);
				context.waitForScreen(CharmScreen.class);
				context.waitTicks(10);
				hover(context);
				context.takeScreenshot("latest_08_pure_shrimp_menu");
				context.runOnClient(client -> client.player.closeContainer());
				server.runOnServer(s -> {
					ShrimpThrone.reset(s);
					ShrimpThrone.setEnforced(false);
				});
			}
		}
	}

	private static void hover(ClientGameTestContext context) {
		double[] at = context.computeOnClient(client -> {
			double[] in = ((CharmScreen) client.gui.screen()).centreOf(ModItems.SHRIMP_CHARM);
			double scale = client.getWindow().getGuiScale();
			return new double[] {in[0] * scale, in[1] * scale};
		});
		context.getInput().setCursorPos(at[0], at[1]);
		context.waitTicks(4);
	}

	private static void click(ClientGameTestContext context) {
		hover(context);
		context.getInput().pressMouse(InputConstants.MOUSE_BUTTON_LEFT);
		context.waitTicks(6);
	}
}
