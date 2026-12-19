package org.roview.randywinterclassic26.test.client;

import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.CameraType;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;

import org.roview.randywinterclassic26.client.mixin.AbstractContainerScreenAccessor;
import org.roview.randywinterclassic26.client.totems.TotemScreen;
import org.roview.randywinterclassic26.emblem.Emblem;
import org.roview.randywinterclassic26.item.ModItems;

/**
 * Drives a real client: opens the Totems menu, unlocks a notch by clicking, checks the HUD and the beam,
 * and saves screenshots of each step to build/run/clientGameTest/screenshots for a human (or Claude) to look at.
 */
public class TotemsClientTest implements FabricClientGameTest {
	@Override
	public void runTest(ClientGameTestContext context) {
		try (TestSingleplayerContext world = context.worldBuilder().create()) {
			world.getConnection().waitForChunksRender();
			world.getServer().runCommand("time set noon");
			world.getServer().runCommand("weather clear");
			world.getServer().runCommand("gamemode survival @a");
			context.waitTicks(5);

			// 1. Inventory: the Totems button sits next to the player model.
			context.getInput().pressKey(options -> options.keyInventory);
			context.waitForScreen(InventoryScreen.class);
			context.takeScreenshot("01_inventory_totems_button");
			context.setScreen(() -> null);

			// 2. K opens the Totems menu. One notch to start; one Common totem equipped.
			onServer(world, player -> {
				Emblem.set(player, 0, new ItemStack(ModItems.MAGNET_TOTEM));
				player.getInventory().add(new ItemStack(Items.DIAMOND, 1));
				player.getInventory().add(new ItemStack(ModItems.STRENGTH_TOTEM));
			});
			context.waitTicks(5);
			context.getInput().pressKey(InputConstants.KEY_K);
			context.waitForScreen(TotemScreen.class);
			context.waitTicks(2);
			context.takeScreenshot("02_totems_menu_one_notch");

			// 3. Hover the outlined next notch (tooltip shows the diamond cost), then click to unlock it.
			double[] pip = context.computeOnClient(client -> {
				AbstractContainerScreenAccessor screen = (AbstractContainerScreenAccessor) client.gui.screen();
				double scale = client.getWindow().getGuiScale();
				// Pip for notch index 1 (the second): x = left + 8 + 18 + 1 .. +16, y = top + 40 .. +7.
				return new double[] {(screen.randywinterclassic26$getLeftPos() + 8 + 18 + 1 + 8) * scale,
						(screen.randywinterclassic26$getTopPos() + 40 + 3) * scale};
			});
			context.getInput().setCursorPos(pip[0], pip[1]);
			context.waitTicks(2);
			context.takeScreenshot("03_unlock_tooltip");
			context.getInput().pressMouse(0);
			world.getConnection().waitForServerboundPackets();
			int notches = world.getServer().computeOnServer(server -> Emblem.capacity(player(server)));
			int diamonds = world.getServer().computeOnServer(server -> player(server).getInventory().countItem(Items.DIAMOND));
			check(notches == 2, "clicking the notch unlocked it (notches " + notches + ")");
			check(diamonds == 0, "unlocking used the diamond (diamonds left " + diamonds + ")");
			world.getConnection().waitForClientboundPackets();
			context.waitTicks(2);
			context.takeScreenshot("04_after_unlock");
			context.setScreen(() -> null);

			// 4. Full loadout: all nine notches, a spread of rarities, as the menu shows it.
			onServer(world, player -> {
				player.setAttached(Emblem.UNLOCKED_NOTCHES, Emblem.NOTCHES);
				equip(player, ModItems.HEARTBEAM_TOTEM, ModItems.SPEED_TOTEM);
			});
			context.waitTicks(5);
			context.getInput().pressKey(InputConstants.KEY_K);
			context.waitForScreen(TotemScreen.class);
			context.waitTicks(2);
			context.takeScreenshot("05_totems_menu_full");
			context.setScreen(() -> null);

			// 5. Homeward HUD pointer, and third person to see the totem worn on the player.
			onServer(world, player -> equip(player, ModItems.HOMEWARD_TOTEM, ModItems.LANTERN_TOTEM));
			world.getServer().runCommand("tp @a ~10 ~ ~10");
			context.waitTicks(30);
			context.takeScreenshot("06_homeward_hud");
			context.runOnClient(client -> client.options.setCameraType(CameraType.THIRD_PERSON_FRONT));
			context.waitTicks(5);
			context.takeScreenshot("07_third_person_worn_totem");
			context.runOnClient(client -> client.options.setCameraType(CameraType.FIRST_PERSON));

			// 6. Heartbeam: R fires it.
			onServer(world, player -> equip(player, ModItems.HEARTBEAM_TOTEM));
			context.waitTicks(5);
			context.getInput().lookAt(0.0F, -8.0F);
			context.getInput().pressKey(InputConstants.KEY_R);
			context.waitTicks(5);
			context.takeScreenshot("08a_heartbeam_charging");
			context.waitTicks(15);
			context.takeScreenshot("08b_heartbeam_first_person");
			context.runOnClient(client -> client.options.setCameraType(CameraType.THIRD_PERSON_BACK));
			context.waitTicks(10);
			context.takeScreenshot("08c_heartbeam_third_person");
			boolean cooling = world.getServer().computeOnServer(server ->
					player(server).getCooldowns().isOnCooldown(new ItemStack(ModItems.HEARTBEAM_TOTEM)));
			check(cooling, "pressing R fired the Heartbeam (cooldown started)");
			context.runOnClient(client -> client.options.setCameraType(CameraType.FIRST_PERSON));
			// Let the beam end and its particles fade.
			context.waitTicks(100);

			// 7. A dropped totem: glow and particles on the ground.
			onServer(world, player -> {
				ItemEntity drop = new ItemEntity(player.level(), player.getX() + 2.5, player.getY() + 0.5, player.getZ(),
						new ItemStack(ModItems.PHOENIX_TOTEM));
				player.level().addFreshEntity(drop);
			});
			context.getInput().lookAt(-90.0F, 30.0F);
			context.waitTicks(40);
			context.takeScreenshot("09_dropped_totem");
		}
	}

	private static ServerPlayer player(net.minecraft.server.MinecraftServer server) {
		return server.getPlayerList().getPlayers().getFirst();
	}

	private static void onServer(TestSingleplayerContext world, java.util.function.Consumer<ServerPlayer> action) {
		world.getServer().runOnServer(server -> action.accept(player(server)));
	}

	private static void equip(ServerPlayer player, Item... totems) {
		for (int i = 0; i < Emblem.SLOTS; i++) {
			Emblem.set(player, i, i < totems.length ? new ItemStack(totems[i]) : ItemStack.EMPTY);
		}
	}

	private static void check(boolean condition, String message) {
		if (!condition) {
			throw new AssertionError(message);
		}
	}
}
