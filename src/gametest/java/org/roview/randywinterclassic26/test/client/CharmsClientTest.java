package org.roview.randywinterclassic26.test.client;

import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import java.util.List;

import net.minecraft.client.CameraType;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;

import org.roview.randywinterclassic26.client.mixin.AbstractContainerScreenAccessor;
import org.roview.randywinterclassic26.client.charms.CharmScreen;
import org.roview.randywinterclassic26.client.charms.CharmWorkstationScreen;
import org.roview.randywinterclassic26.charm.CharmWorkstationMenu;
import org.roview.randywinterclassic26.charm.Charm;
import org.roview.randywinterclassic26.item.ModItems;

/**
 * Drives a real client: opens the Charms menu, unlocks a notch by clicking, checks the HUD and the beam,
 * and saves screenshots of each step to build/run/clientGameTest/screenshots for a human (or Claude) to look at.
 */
public class CharmsClientTest implements FabricClientGameTest {
	@Override
	public void runTest(ClientGameTestContext context) {
		try (TestSingleplayerContext world = context.worldBuilder().create()) {
			world.getConnection().waitForChunksRender();
			world.getServer().runCommand("time set noon");
			world.getServer().runCommand("weather clear");
			world.getServer().runCommand("gamemode survival @a");
			context.waitTicks(5);

			// 1. Inventory: the Charms button sits next to the player model.
			context.getInput().pressKey(options -> options.keyInventory);
			context.waitForScreen(InventoryScreen.class);
			context.takeScreenshot("01_inventory_charms_button");
			context.setScreen(() -> null);

			// 2. K opens the Charms menu. One notch to start; one Common charm equipped.
			onServer(world, player -> {
				for (Item charm : List.of(ModItems.MAGNET_CHARM, ModItems.STRENGTH_CHARM, ModItems.HEARTBEAM_CHARM, ModItems.SPEED_CHARM,
						ModItems.HOMEWARD_CHARM, ModItems.LANTERN_CHARM, ModItems.GROWTH_CHARM)) {
					Charm.learn(player, charm);
				}
				Charm.equip(player, ModItems.MAGNET_CHARM);
				player.getInventory().add(new ItemStack(Items.DIAMOND, 1));
			});
			context.waitTicks(5);
			context.getInput().pressKey(InputConstants.KEY_K);
			context.waitForScreen(CharmScreen.class);
			context.waitTicks(2);
			context.takeScreenshot("02_charms_menu_one_notch");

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
			context.getInput().pressMouse(InputConstants.MOUSE_BUTTON_LEFT);
			world.getConnection().waitForServerboundPackets();
			int notches = world.getServer().computeOnServer(server -> Charm.capacity(player(server)));
			int diamonds = world.getServer().computeOnServer(server -> player(server).getInventory().countItem(Items.DIAMOND));
			check(notches == 2, "clicking the notch unlocked it (notches " + notches + ")");
			check(diamonds == 0, "unlocking used the diamond (diamonds left " + diamonds + ")");
			world.getConnection().waitForClientboundPackets();
			context.waitTicks(2);
			context.takeScreenshot("04_after_unlock");

			// 3b. Click Growth (first in the collection) to equip it with the second notch.
			context.getInput().setCursorPos(collectionSlot(context, ModItems.GROWTH_CHARM)[0], collectionSlot(context, ModItems.GROWTH_CHARM)[1]);
			context.waitTicks(2);
			context.getInput().pressMouse(InputConstants.MOUSE_BUTTON_LEFT);
			world.getConnection().waitForServerboundPackets();
			boolean growth = world.getServer().computeOnServer(server -> Charm.isWearing(player(server), ModItems.GROWTH_CHARM));
			check(growth, "clicking Growth in the collection equipped it");
			world.getConnection().waitForClientboundPackets();
			context.waitTicks(2);
			context.takeScreenshot("04b_clicked_to_equip");

			// 3c. Hover a charm not crafted yet: its recipe shows beside the window.
			double[] superSpeed = collectionSlot(context, ModItems.SUPER_SPEED_CHARM);
			context.getInput().setCursorPos(superSpeed[0], superSpeed[1]);
			context.waitTicks(2);
			context.takeScreenshot("04c_recipe_preview");
			context.setScreen(() -> null);

			// 4. Full loadout: all nine notches, a spread of rarities, as the menu shows it.
			onServer(world, player -> {
				player.setAttached(Charm.UNLOCKED_NOTCHES, Charm.NOTCHES);
				equip(player, ModItems.HEARTBEAM_CHARM, ModItems.SPEED_CHARM);
			});
			context.waitTicks(5);
			context.getInput().pressKey(InputConstants.KEY_K);
			context.waitForScreen(CharmScreen.class);
			context.waitTicks(2);
			context.takeScreenshot("05_charms_menu_full");
			context.setScreen(() -> null);

			// 5. Homeward HUD pointer, and third person to see the charm worn on the player.
			onServer(world, player -> equip(player, ModItems.HOMEWARD_CHARM, ModItems.LANTERN_CHARM));
			world.getServer().runCommand("tp @a ~10 ~ ~10");
			context.waitTicks(30);
			context.takeScreenshot("06_homeward_hud");
			context.runOnClient(client -> client.options.setCameraType(CameraType.THIRD_PERSON_FRONT));
			context.waitTicks(5);
			context.takeScreenshot("07_third_person_worn_charm");
			context.runOnClient(client -> client.options.setCameraType(CameraType.FIRST_PERSON));

			// 6. Heartbeam: R fires it.
			onServer(world, player -> equip(player, ModItems.HEARTBEAM_CHARM));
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
					player(server).getCooldowns().isOnCooldown(new ItemStack(ModItems.HEARTBEAM_CHARM)));
			check(cooling, "pressing R fired the Heartbeam (cooldown started)");
			context.runOnClient(client -> client.options.setCameraType(CameraType.FIRST_PERSON));
			// Let the beam end and its particles fade.
			context.waitTicks(100);

			// 6b. Charm Workstation: Basic Speed ingredients in the grid, then click the result.
			onServer(world, player -> {
				net.minecraft.core.BlockPos pos = player.blockPosition().offset(2, 0, 0);
				player.level().setBlockAndUpdate(pos, org.roview.randywinterclassic26.block.ModBlocks.CHARM_WORKSTATION.defaultBlockState());
				player.openMenu(new net.minecraft.world.SimpleMenuProvider((id, inventory, p) -> new CharmWorkstationMenu(id, inventory,
						net.minecraft.world.inventory.ContainerLevelAccess.create(player.level(), pos)),
						net.minecraft.network.chat.Component.translatable("container.randywinterclassic26.charm_workstation")));
				Item s = Items.SUGAR;
				Item f = Items.FEATHER;
				Item[] grid = {s, f, s, f, Items.REDSTONE_BLOCK, f, s, f, s};
				CharmWorkstationMenu menu = (CharmWorkstationMenu) player.containerMenu;
				for (int i = 0; i < 9; i++) {
					menu.getSlot(1 + i).set(new ItemStack(grid[i]));
				}
				menu.broadcastChanges();
			});
			context.waitForScreen(CharmWorkstationScreen.class);
			world.getConnection().waitForClientboundPackets();
			context.waitTicks(3);
			context.takeScreenshot("09a_workstation_ready");
			double[] result = context.computeOnClient(client -> {
				AbstractContainerScreenAccessor screen = (AbstractContainerScreenAccessor) client.gui.screen();
				double scale = client.getWindow().getGuiScale();
				return new double[] {(screen.randywinterclassic26$getLeftPos() + 124 + 8) * scale, (screen.randywinterclassic26$getTopPos() + 35 + 8) * scale};
			});
			context.getInput().setCursorPos(result[0], result[1]);
			context.waitTicks(2);
			context.getInput().pressMouse(InputConstants.MOUSE_BUTTON_LEFT);
			world.getConnection().waitForServerboundPackets();
			boolean crafted = world.getServer().computeOnServer(server -> Charm.owns(player(server), ModItems.BASIC_SPEED_CHARM));
			boolean noItem = world.getServer().computeOnServer(server -> player(server).getInventory().countItem(ModItems.BASIC_SPEED_CHARM) == 0
					&& player(server).containerMenu.getCarried().isEmpty());
			check(crafted, "clicking the result crafted the Basic Speed Charm into the collection");
			check(noItem, "crafting didn't give a charm item");
			world.getConnection().waitForClientboundPackets();
			context.waitTicks(3);
			context.takeScreenshot("09b_workstation_after_craft");
			context.setScreen(() -> null);

			// 7. A dropped charm: glow and particles on the ground.
			onServer(world, player -> {
				ItemEntity drop = new ItemEntity(player.level(), player.getX() + 2.5, player.getY() + 0.5, player.getZ(),
						new ItemStack(ModItems.PHOENIX_CHARM));
				player.level().addFreshEntity(drop);
			});
			context.getInput().lookAt(-90.0F, 30.0F);
			context.waitTicks(40);
			context.takeScreenshot("09_dropped_charm");
		}
	}

	/** Window coordinates of a charm's slot in the open Charms screen's collection grid. */
	private static double[] collectionSlot(ClientGameTestContext context, Item charm) {
		int index = ModItems.CHARMS.indexOf(charm);
		return context.computeOnClient(client -> {
			AbstractContainerScreenAccessor screen = (AbstractContainerScreenAccessor) client.gui.screen();
			double scale = client.getWindow().getGuiScale();
			return new double[] {(screen.randywinterclassic26$getLeftPos() + 8 + (index % 9) * 18 + 8) * scale,
					(screen.randywinterclassic26$getTopPos() + 64 + (index / 9) * 18 + 8) * scale};
		});
	}

	private static ServerPlayer player(net.minecraft.server.MinecraftServer server) {
		return server.getPlayerList().getPlayers().getFirst();
	}

	private static void onServer(TestSingleplayerContext world, java.util.function.Consumer<ServerPlayer> action) {
		world.getServer().runOnServer(server -> action.accept(player(server)));
	}

	private static void equip(ServerPlayer player, Item... charms) {
		for (Item charm : List.copyOf(Charm.equipped(player))) {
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
}
