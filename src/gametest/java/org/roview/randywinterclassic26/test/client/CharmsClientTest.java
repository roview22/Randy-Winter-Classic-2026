package org.roview.randywinterclassic26.test.client;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Block;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.core.BlockPos;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import java.util.List;
import java.util.UUID;

import com.mojang.authlib.GameProfile;

import net.minecraft.client.CameraType;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.player.RemotePlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;

import org.roview.randywinterclassic26.client.mixin.AbstractContainerScreenAccessor;
import org.roview.randywinterclassic26.client.charms.CharmScreen;
import org.roview.randywinterclassic26.charm.Charm;
import org.roview.randywinterclassic26.item.ModItems;

/**
 * Drives a real client: opens the Charms menu, unlocks a notch by clicking, checks the HUD and the beam,
 * and saves screenshots of each step to build/run/clientGameTest/screenshots for a human (or Claude) to look at.
 */
public class CharmsClientTest implements FabricClientGameTest {
	@Override
	public void runTest(ClientGameTestContext context) {
		// A window that's hidden can be held to about a frame a second by vsync, and the run takes all day.
		context.runOnClient(client -> {
			client.options.enableVsync().set(false);
			client.options.inactivityFpsLimit().set(net.minecraft.client.InactivityFpsLimit.MINIMIZED);
		});
		try (TestSingleplayerContext world = context.worldBuilder().create()) {
			world.getConnection().waitForChunksRender();
			world.getServer().runCommand("time set noon");
			world.getServer().runCommand("weather clear");
			world.getServer().runCommand("gamemode survival @a");
			context.waitTicks(5);

			// 1. The plain inventory: nothing of the mod's without a charm (K opens the Charms menu).
			context.getInput().pressKey(options -> options.keyInventory);
			context.waitForScreen(InventoryScreen.class);
			context.takeScreenshot("01_inventory");
			context.setScreen(() -> null);

			// 2. K opens the Charms menu. One notch to start; one Common charm equipped.
			onServer(world, player -> {
				for (Item charm : List.of(ModItems.MAGNET_CHARM, ModItems.SUPER_LUCK_CHARM, ModItems.HEARTBEAM_CHARM, ModItems.SUPER_HEALTH_CHARM,
						ModItems.LANTERN_CHARM, ModItems.GROWTH_CHARM)) {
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

			// 3b'. Click Basic Strength (not owned) with its ingredients in the inventory: crafts it into the collection.
			onServer(world, player -> {
				player.getInventory().add(new ItemStack(Items.BLAZE_POWDER, 4));
				player.getInventory().add(new ItemStack(Items.IRON_BLOCK, 4));
				player.getInventory().add(new ItemStack(Items.IRON_SWORD));
			});
			world.getConnection().waitForClientboundPackets();
			double[] basicSpeed = collectionSlot(context, ModItems.BASIC_STRENGTH_CHARM);
			context.getInput().setCursorPos(basicSpeed[0], basicSpeed[1]);
			context.waitTicks(2);
			boolean clientSeesCraftable = context.computeOnClient(client -> org.roview.randywinterclassic26.client.charms.CharmRecipesClient
					.recipeFor(ModItems.BASIC_STRENGTH_CHARM).canCraft(client.player));
			check(clientSeesCraftable, "the open Charms screen sees ingredients added to the inventory");
			context.takeScreenshot("04b2_craftable_charm");
			context.getInput().pressMouse(InputConstants.MOUSE_BUTTON_LEFT);
			world.getConnection().waitForServerboundPackets();
			boolean crafted = world.getServer().computeOnServer(server -> Charm.owns(player(server), ModItems.BASIC_STRENGTH_CHARM)
					&& player(server).getInventory().countItem(Items.BLAZE_POWDER) == 0);
			check(crafted, "clicking an uncrafted charm with its ingredients crafted it");
			world.getConnection().waitForClientboundPackets();
			context.waitTicks(2);
			int clientPowder = context.computeOnClient(client -> client.player.getInventory().countItem(Items.BLAZE_POWDER));
			check(clientPowder == 0, "the open Charms screen sees the ingredients a craft used (client blaze powder " + clientPowder + ")");
			context.takeScreenshot("04b3_after_craft");

			// 3c. Hover a charm not crafted yet: its recipe shows beside the window.
			double[] superSpeed = collectionSlot(context, ModItems.SUPER_STRENGTH_CHARM);
			context.getInput().setCursorPos(superSpeed[0], superSpeed[1]);
			context.waitTicks(2);
			context.takeScreenshot("04c_recipe_preview");
			context.setScreen(() -> null);

			// 4. Full loadout: all nine notches, a spread of rarities, as the menu shows it.
			onServer(world, player -> {
				player.setAttached(Charm.UNLOCKED_NOTCHES, Charm.NOTCHES);
				equip(player, ModItems.HEARTBEAM_CHARM, ModItems.BASIC_STRENGTH_CHARM);
			});
			context.waitTicks(5);
			context.getInput().pressKey(InputConstants.KEY_K);
			context.waitForScreen(CharmScreen.class);
			context.waitTicks(2);
			context.takeScreenshot("05_charms_menu_full");
			context.setScreen(() -> null);
			// A new Shrimp Fragment fills the screen, then shows in the menu.
			onServer(world, player -> org.roview.randywinterclassic26.charm.ShrimpFragments.grant(player, ModItems.SHRIMP_FRAGMENT_HEAD));
			context.waitTicks(15);
			context.takeScreenshot("05b_fragment_animation");
			context.waitTicks(50);
			context.getInput().pressKey(InputConstants.KEY_K);
			context.waitForScreen(CharmScreen.class);
			double[] shrimpSlot = collectionSlot(context, ModItems.SHRIMP_CHARM);
			context.getInput().setCursorPos(shrimpSlot[0], shrimpSlot[1]);
			context.waitTicks(2);
			context.takeScreenshot("05c_shrimp_requirements");
			context.setScreen(() -> null);

			// 5. Third person to see the charm worn on the player.
			onServer(world, player -> equip(player, ModItems.LANTERN_CHARM));
			world.getServer().runCommand("tp @a ~10 ~ ~10");
			context.waitTicks(30);
			context.takeScreenshot("06_after_teleport");
			context.runOnClient(client -> client.options.setCameraType(CameraType.THIRD_PERSON_FRONT));
			context.waitTicks(5);
			context.takeScreenshot("07_third_person_worn_charm");
			// From the front at an angle (head turned, body not): the charm lies on the shirt, or on a chestplate.
			context.runOnClient(client -> client.options.setCameraType(CameraType.THIRD_PERSON_FRONT));
			context.getInput().lookAt(0.0F, 0.0F);
			context.waitTicks(30);
			context.getInput().lookAt(48.0F, 0.0F);
			context.waitTicks(10);
			context.takeScreenshot("07d_charm_on_shirt");
			onServer(world, player -> player.setItemSlot(EquipmentSlot.CHEST, new ItemStack(Items.IRON_CHESTPLATE)));
			context.waitTicks(10);
			context.takeScreenshot("07e_charm_on_chestplate");
			onServer(world, player -> player.setItemSlot(EquipmentSlot.CHEST, ItemStack.EMPTY));
			context.getInput().lookAt(0.0F, 0.0F);
			context.runOnClient(client -> client.options.setCameraType(CameraType.FIRST_PERSON));

			// 6. Heartbeam: R fires it.
			// Cooldown display: Phoenix first, then Heartbeam (two Legendaries don't fit together).
			onServer(world, player -> equip(player, ModItems.PHOENIX_CHARM));
			context.waitTicks(5);
			context.takeScreenshot("07b_phoenix_ready");
			onServer(world, player -> equip(player, ModItems.HEARTBEAM_CHARM));
			context.waitTicks(5);
			context.takeScreenshot("07c_heartbeam_ready");
			context.waitTicks(5);
			context.getInput().lookAt(0.0F, -8.0F);
			context.getInput().pressKey(InputConstants.KEY_R);
			context.waitTicks(5);
			context.takeScreenshot("08a_heartbeam_charging");
			context.waitTicks(9);
			context.takeScreenshot("08b_heartbeam_first_person");
			context.runOnClient(client -> client.options.setCameraType(CameraType.THIRD_PERSON_BACK));
			context.waitTicks(2);
			context.takeScreenshot("08c_heartbeam_third_person");
			boolean cooling = world.getServer().computeOnServer(server ->
					player(server).getCooldowns().isOnCooldown(new ItemStack(ModItems.HEARTBEAM_CHARM)));
			check(cooling, "pressing R fired the Heartbeam (cooldown started)");
			context.runOnClient(client -> client.options.setCameraType(CameraType.FIRST_PERSON));
			// Let the beam end and its particles fade.
			context.waitTicks(100);

			// 6b. Wings: jump, then press jump again in mid-air to rise a second time.
			onServer(world, player -> equip(player));
			context.waitTicks(10);
			double singleJump = jumpHeight(context, 0);
			context.waitTicks(20);
			onServer(world, player -> equip(player, ModItems.WINGS_CHARM));
			context.waitTicks(10);
			double doubleJump = jumpHeight(context, 1);
			check(singleJump < 1.5, "one jump without Wings (rose " + singleJump + ")");
			check(doubleJump > singleJump + 0.7, "Wings jumped again in mid-air (rose " + doubleJump + ", one jump " + singleJump + ")");
			context.waitTicks(20);
			onServer(world, player -> equip(player, ModItems.DOUBLE_DOUBLE_JUMP_CHARM));
			context.waitTicks(10);
			double doubleDouble = jumpHeight(context, 3);
			check(doubleDouble > doubleJump + 1.4, "Double Double Jump went higher (rose " + doubleDouble + ", double jump " + doubleJump + ")");
			context.waitTicks(30);
			onServer(world, player -> equip(player, ModItems.WINGS_CHARM));
			context.waitTicks(10);

			// With an elytra on: the first press in the air is the double jump, the next one opens the elytra.
			onServer(world, player -> player.setItemSlot(EquipmentSlot.CHEST, new ItemStack(Items.ELYTRA)));
			context.waitTicks(10);
			tapJump(context);
			context.waitTicks(3);
			tapJump(context);
			check(!context.computeOnClient(client -> client.player.isFallFlying()), "the double jump came before the elytra");
			tapJump(context);
			check(context.computeOnClient(client -> client.player.isFallFlying()), "the next press opened the elytra");
			context.waitTicks(60);
			onServer(world, player -> player.setItemSlot(EquipmentSlot.CHEST, ItemStack.EMPTY));
			context.waitTicks(5);

			// 6c. Map charms: nothing without one, the minimap with Basic, the world map from Map up.
			context.getInput().lookAt(0.0F, 20.0F);
			onServer(world, player -> equip(player));
			context.waitTicks(20);
			context.takeScreenshot("10_no_map_charm");
			context.getInput().pressKey(InputConstants.KEY_M);
			context.waitTicks(10);
			context.takeScreenshot("11_world_map_locked");
			context.setScreen(() -> null);
			onServer(world, player -> equip(player, ModItems.BASIC_MAP_CHARM));
			context.waitTicks(40);
			context.takeScreenshot("12_basic_minimap");
			onServer(world, player -> equip(player, ModItems.SUPER_MAP_CHARM));
			context.waitTicks(20);
			context.getInput().pressKey(InputConstants.KEY_M);
			context.waitTicks(30);
			context.takeScreenshot("13_super_world_map");
			context.setScreen(() -> null);
			check(context.computeOnClient(client -> radarHides(client, List.of())) == false, "radar shows a player without Shroud");
			check(context.computeOnClient(client -> radarHides(client, List.of(ModItems.SHROUD_CHARM))), "radar skips a Shroud wearer");

			// 6d. Zoom: nothing without the charm; with it, holding C narrows the view and scrolling adjusts it.
			onServer(world, player -> equip(player));
			context.waitTicks(10);
			float normal = fov(context);
			context.getInput().holdKey(InputConstants.KEY_C);
			context.waitTicks(10);
			check(Math.abs(fov(context) - normal) < 0.5F, "C zoomed without the Zoom Charm");
			context.getInput().releaseKey(InputConstants.KEY_C);
			onServer(world, player -> equip(player, ModItems.ZOOM_CHARM));
			context.waitTicks(10);
			int slot = context.computeOnClient(client -> client.player.getInventory().getSelectedSlot());
			context.getInput().holdKey(InputConstants.KEY_C);
			context.waitTicks(10);
			check(Math.abs(fov(context) - normal / 4) < 0.5F, "C zooms 4x (fov " + fov(context) + " from " + normal + ")");
			context.takeScreenshot("14_zoomed");
			for (int i = 0; i < 4; i++) {
				context.getInput().scroll(1.0);
				context.waitTick();
			}
			context.waitTicks(10);
			check(Math.abs(fov(context) - normal / 6) < 0.5F, "scrolling up stops at 6x (fov " + fov(context) + ")");
			check(context.computeOnClient(client -> client.player.getInventory().getSelectedSlot()) == slot,
					"scrolling while zoomed left the hotbar alone");
			context.getInput().releaseKey(InputConstants.KEY_C);
			context.waitTicks(10);
			check(Math.abs(fov(context) - normal) < 0.5F, "the view went back after letting go");

			// 6e. Icarus: double-tap jump takes off, the wings show, and they fail above the clouds.
			onServer(world, player -> equip(player, ModItems.ICARUS_CHARM));
			context.waitTicks(10);
			context.runOnClient(client -> client.options.setCameraType(net.minecraft.client.CameraType.THIRD_PERSON_BACK));
			context.takeScreenshot("15_wings_folded");
			tapJump(context);
			context.getInput().holdKey(options -> options.keyJump);
			context.waitTicks(12);
			context.getInput().releaseKey(options -> options.keyJump);
			check(context.computeOnClient(client -> client.player.getAbilities().flying), "double-tapping jump didn't take off");
			context.waitTicks(20);
			context.takeScreenshot("16_wings_flying");
			context.getInput().holdKey(options -> options.keyUp);
			context.waitTicks(15);
			float swing = context.computeOnClient(client -> ((net.minecraft.client.renderer.entity.state.LivingEntityRenderState)
					client.getEntityRenderDispatcher().extractEntity(client.player, 1.0F)).walkAnimationSpeed);
			context.takeScreenshot("16b_wings_flying_forward");
			context.getInput().releaseKey(options -> options.keyUp);
			check(swing == 0.0F, "arms and legs swing in flight: " + swing);
			context.waitTicks(10);
			double[] perch = new double[3];
			onServer(world, player -> {
				perch[0] = player.getX();
				perch[1] = player.getY();
				perch[2] = player.getZ();
				player.teleportTo(player.getX(), org.roview.randywinterclassic26.power.IcarusPower.CEILING + 5, player.getZ());
			});
			context.waitTicks(10);
			check(context.computeOnClient(client -> !client.player.getAbilities().flying), "the wings didn't fail on the client");
			context.takeScreenshot("17_wings_failed");
			// Put them back down before the fall kills them.
			onServer(world, player -> {
				player.teleportTo(perch[0], perch[1], perch[2]);
				player.resetFallDistance();
			});
			context.waitTicks(40);
			context.runOnClient(client -> client.options.setCameraType(net.minecraft.client.CameraType.FIRST_PERSON));

			// 6f. Viltrumite flight: hover, three gears of sprint, stopping, tunnelling and the slam.
			onServer(world, player -> {
				equip(player, ModItems.SHRIMP_CHARM);
				player.teleportTo(player.getX(), player.getY() + 1, player.getZ());
			});
			context.waitTicks(20);
			tapJump(context);
			context.getInput().holdKey(options -> options.keyJump);
			context.waitTicks(30);
			context.getInput().releaseKey(options -> options.keyJump);
			context.waitTicks(20);
			check(context.computeOnClient(client -> client.player.getAbilities().flying), "Viltrumite didn't take off");
			check(speed(context) < 0.05, "doesn't hover still: " + speed(context));
			context.runOnClient(client -> client.player.setXRot(-8.0F));
			context.getInput().holdKey(options -> options.keySprint);
			context.waitTicks(20);
			check(Math.abs(speed(context) - 1.2) < 0.15, "gear 1 speed " + speed(context));
			context.waitTicks(35);
			check(Math.abs(speed(context) - 2.8) < 0.3, "gear 2 speed " + speed(context));
			context.waitTicks(45);
			check(speed(context) > 4.5, "gear 3 speed " + speed(context));
			context.takeScreenshot("18_hypersonic");
			context.getInput().releaseKey(options -> options.keySprint);
			context.waitTicks(20);
			check(speed(context) < 0.1, "didn't stop: " + speed(context));
			// Straight down through the ground.
			double height = context.computeOnClient(client -> client.player.getY());
			context.runOnClient(client -> client.player.setXRot(60.0F));
			context.getInput().holdKey(options -> options.keySprint);
			context.waitTicks((int) Math.min(60, 10 + (height + 60) / 1.0));
			context.getInput().releaseKey(options -> options.keySprint);
			context.takeScreenshot("19_tunnelled");
			// From high up, slam (it works flying or falling).
			onServer(world, player -> player.teleportTo(player.getX() + 30, 40, player.getZ()));
			context.waitTicks(10);
			double beforeSlam = context.computeOnClient(client -> client.player.getY());
			context.runOnClient(client -> client.player.setXRot(50.0F));
			context.getInput().pressKey(InputConstants.KEY_I);
			context.waitTicks(30);
			check(context.computeOnClient(client -> client.player.getY()) < beforeSlam - 10, "the slam didn't dive");
			context.takeScreenshot("20_slam_crater");

			// A mountain: flying into it from a standstill goes all the way through.
			onServer(world, player -> {
				equip(player, ModItems.SHRIMP_CHARM);
				ServerLevel level = player.level();
				for (BlockPos pos : BlockPos.betweenClosed(392, -60, 405, 408, -40, 445)) {
					level.setBlock(pos, Blocks.STONE.defaultBlockState(), Block.UPDATE_CLIENTS);
				}
				player.teleportTo(400.5, -52, 403.5);
				player.getAbilities().flying = true;
				player.onUpdateAbilities();
			});
			context.getInput().lookAt(0.0F, 0.0F);
			context.waitTicks(40);
			context.getInput().holdKey(options -> options.keySprint);
			context.waitTicks(80);
			context.getInput().releaseKey(options -> options.keySprint);
			context.waitTicks(10);
			double through = context.computeOnClient(client -> client.player.getZ());
			context.takeScreenshot("19b_mountain");
			check(through > 446, "stopped inside the mountain at z=" + through);

			// With griefing off the same flight stops at a wall: the client mustn't clear it and get pulled back.
			world.getServer().runCommand("gamerule randywinterclassic26:viltrumite_griefing false");
			onServer(world, player -> {
				player.teleportTo(350.5, -52, 403.5);
				player.getAbilities().flying = true;
				player.onUpdateAbilities();
				wall(player, 12);
			});
			context.getInput().lookAt(0.0F, 0.0F);
			context.waitTicks(30);
			context.getInput().holdKey(options -> options.keySprint);
			context.waitTicks(60);
			context.getInput().releaseKey(options -> options.keySprint);
			double stopped = context.computeOnClient(client -> client.player.getZ());
			check(stopped > 410 && stopped < 415.5, "didn't stop at the wall with griefing off: z=" + stopped);
			check(context.computeOnClient(client -> !client.level.getBlockState(new BlockPos(350, -52, 415)).isAir()), "the client cleared the wall");
			world.getServer().runCommand("gamerule randywinterclassic26:viltrumite_griefing true");

			// Dying and respawning keeps the hundred hearts, and the client is told.
			world.getServer().runCommand("kill @a");
			context.waitTicks(30);
			context.runOnClient(client -> client.player.respawn());
			context.waitTicks(20);
			context.setScreen(() -> null);
			check(context.computeOnClient(client -> client.player.getMaxHealth() == 200.0F && client.player.getHealth() == 200.0F),
					"health after respawn: " + context.computeOnClient(client -> client.player.getHealth() + "/" + client.player.getMaxHealth()));

			// The Rival runs from a bank straight out over a lake.
			onServer(world, player -> {
				player.getAbilities().flying = false;
				player.onUpdateAbilities();
				equip(player, ModItems.RIVAL_CHARM);
				ServerLevel level = player.level();
				for (BlockPos pos : BlockPos.betweenClosed(492, -61, 410, 508, -61, 480)) {
					level.setBlock(pos, Blocks.WATER.defaultBlockState(), Block.UPDATE_CLIENTS);
				}
				player.teleportTo(500.5, -60, 402.5);
			});
			context.getInput().lookAt(0.0F, 0.0F);
			context.waitTicks(30);
			context.getInput().holdKey(options -> options.keySprint);
			context.getInput().holdKey(options -> options.keyUp);
			context.waitTicks(30);
			double wetY = context.computeOnClient(client -> client.player.getY());
			double wetZ = context.computeOnClient(client -> client.player.getZ());
			context.takeScreenshot("19c_water_run");
			context.getInput().releaseKey(options -> options.keyUp);
			context.getInput().releaseKey(options -> options.keySprint);
			check(wetZ > 415 && wetY > -60.2, "didn't run on water: y=" + wetY + " z=" + wetZ);
			context.waitTicks(20);

			// Satchel, ender chest button, hidden hunger and endless experience.
			onServer(world, player -> {
				player.getAbilities().flying = false;
				player.onUpdateAbilities();
				equip(player, ModItems.SUPER_SATCHEL_CHARM);
				for (var charm : new Item[] {ModItems.ENDER_CHEST_CHARM, ModItems.SATIETY_CHARM}) {
					Charm.learn(player, charm);
					Charm.equip(player, charm);
				}
				player.teleportTo(300.5, -60, 300.5);
				player.getInventory().setItem(9, new ItemStack(Items.DIAMOND, 5));
			});
			context.waitTicks(120); // let the advancement popups go
			context.takeScreenshot("21_satiety_hud");
			context.getInput().pressKey(options -> options.keyInventory);
			context.waitTicks(10);
			context.takeScreenshot("22_satchel_inventory");
			// The ender chest button, clicked with the mouse.
			double[] chest = context.computeOnClient(client -> {
				AbstractContainerScreenAccessor screen = (AbstractContainerScreenAccessor) client.gui.screen();
				double scale = client.getWindow().getGuiScale();
				return new double[] {(screen.randywinterclassic26$getLeftPos() + 137) * scale, (screen.randywinterclassic26$getTopPos() + 70) * scale};
			});
			context.getInput().setCursorPos(chest[0], chest[1]);
			context.getInput().pressMouse(InputConstants.MOUSE_BUTTON_LEFT);
			context.waitTicks(20);
			context.takeScreenshot("22b_ender_chest");
			check(context.computeOnClient(client -> client.gui.screen() instanceof net.minecraft.client.gui.screens.inventory.ContainerScreen),
					"the ender chest didn't open: " + context.computeOnClient(client -> String.valueOf(client.gui.screen())));
			// Close it the way a player does, so the server closes the chest too.
			context.runOnClient(client -> client.player.closeContainer());
			context.waitTicks(5);
			context.getInput().pressKey(options -> options.keyInventory);
			context.waitTicks(10);
			// Shift-click the diamonds (first main slot) into the satchel, by the server's own rules.
			onServer(world, player -> player.inventoryMenu.quickMoveStack(player, 9));
			context.waitTicks(10);
			check(context.computeOnClient(client -> client.player.inventoryMenu.getSlot(46).getItem().getCount()) == 5, "satchel not synced");
			context.takeScreenshot("23_satchel_filled");
			context.setScreen(() -> null);
			// The recipe book shifts the inventory, and the panel with it.
			context.runOnClient(client -> client.player.getRecipeBook().setOpen(net.minecraft.world.inventory.RecipeBookType.CRAFTING, true));
			context.getInput().pressKey(options -> options.keyInventory);
			context.waitTicks(10);
			context.takeScreenshot("23b_satchel_recipe_book");
			context.setScreen(() -> null);
			// At 1080p (480 GUI pixels) the book, inventory and panel all fit.
			context.getInput().resizeWindow(1920, 1080);
			context.waitTicks(10);
			context.getInput().pressKey(options -> options.keyInventory);
			context.waitTicks(10);
			context.takeScreenshot("23b2_satchel_recipe_book_1080p");
			int[] edge = context.computeOnClient(client -> new int[] {((AbstractContainerScreenAccessor) client.gui.screen())
					.randywinterclassic26$getLeftPos() + 176 + org.roview.randywinterclassic26.client.SatchelPanel.width(), client.gui.screen().width});
			check(edge[0] <= edge[1], "the satchel panel is off screen: " + edge[0] + " > " + edge[1]);
			context.setScreen(() -> null);
			context.getInput().resizeWindow(854, 480);
			context.waitTicks(10);
			context.runOnClient(client -> client.player.getRecipeBook().setOpen(net.minecraft.world.inventory.RecipeBookType.CRAFTING, false));
			// The creative inventory has no satchel: its slots mustn't show up over the hotbar.
			world.getServer().runCommand("gamemode creative @a");
			context.waitTicks(5);
			context.getInput().pressKey(options -> options.keyInventory);
			context.waitTicks(5);
			context.runOnClient(client -> {
				try {
					var select = net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen.class
							.getDeclaredMethod("selectTab", net.minecraft.world.item.CreativeModeTab.class);
					select.setAccessible(true);
					select.invoke(client.gui.screen(), net.minecraft.core.registries.BuiltInRegistries.CREATIVE_MODE_TAB
							.getValueOrThrow(net.minecraft.world.item.CreativeModeTabs.INVENTORY));
				} catch (ReflectiveOperationException e) {
					throw new AssertionError(e);
				}
			});
			context.waitTicks(5);
			context.takeScreenshot("23c_creative_inventory");
			context.setScreen(() -> null);
			world.getServer().runCommand("gamemode survival @a");
			context.waitTicks(5);
			onServer(world, player -> equip(player, ModItems.INFINITY_CHARM));
			context.waitTicks(120);
			check(context.computeOnClient(client -> client.player.experienceLevel) > 9000, "no endless experience");
			context.takeScreenshot("24_infinity_hud");

			// 6g-pre. Remembrance's trail, then Enderman: look at the ground ahead and press N.
			onServer(world, player -> {
				equip(player, ModItems.REMEMBRANCE_CHARM);
				player.teleportTo(150.5, -60, 150.5);
			});
			context.waitTicks(20);
			context.runOnClient(client -> client.player.setLastDeathLocation(java.util.Optional.of(
					net.minecraft.core.GlobalPos.of(client.level.dimension(), client.player.blockPosition().offset(0, 0, 60)))));
			context.getInput().lookAt(0.0F, 10.0F);
			context.waitTicks(20);
			context.takeScreenshot("20b_death_trail");
			onServer(world, player -> equip(player, ModItems.ENDERMAN_CHARM));
			context.getInput().lookAt(0.0F, 8.0F);
			context.waitTicks(10);
			double beforeTeleport = context.computeOnClient(client -> client.player.getZ());
			context.getInput().pressKey(InputConstants.KEY_N);
			context.waitTicks(10);
			check(context.computeOnClient(client -> client.player.getZ()) > beforeTeleport + 5, "N didn't teleport");

			// Tiny and Giant, seen from behind.
			onServer(world, player -> {
				equip(player, ModItems.TINY_CHARM);
				player.teleportTo(220.5, -60, 220.5);
			});
			context.getInput().lookAt(0.0F, 15.0F);
			context.runOnClient(client -> client.options.setCameraType(net.minecraft.client.CameraType.THIRD_PERSON_BACK));
			context.waitTicks(30);
			check(context.computeOnClient(client -> client.player.getBbHeight()) < 0.3F, "not tiny on the client");
			context.takeScreenshot("20c_tiny");
			onServer(world, player -> equip(player, ModItems.GIANT_CHARM));
			context.waitTicks(30);
			check(context.computeOnClient(client -> client.player.getBbHeight()) > 8.0F, "not giant on the client");
			context.takeScreenshot("20d_giant");
			onServer(world, player -> equip(player, ModItems.LANTERN_CHARM));
			context.runOnClient(client -> client.options.setCameraType(net.minecraft.client.CameraType.FIRST_PERSON));
			context.waitTicks(10);

			// 6g. The Rival: gears on the ground, then up a wall, Flashtime, and phasing through a wall.
			onServer(world, player -> {
				equip(player, ModItems.RIVAL_CHARM);
				player.teleportTo(300.5, -60, 300.5);
			});
			context.waitTicks(40);
			context.runOnClient(client -> {
				client.player.setYRot(0.0F);
				client.player.setXRot(0.0F);
			});
			context.getInput().holdKey(options -> options.keySprint);
			context.getInput().holdKey(options -> options.keyUp);
			context.waitTicks(14);
			check(Math.abs(runSpeed(context) - 0.9) < 0.1, "gear 1 speed " + runSpeed(context));
			context.waitTicks(22);
			check(Math.abs(runSpeed(context) - 1.9) < 0.15, "gear 2 speed " + runSpeed(context));
			double z = context.computeOnClient(client -> client.player.getZ());
			context.waitTicks(30);
			check(runSpeed(context) > 3.3, "gear 3 speed " + runSpeed(context));
			check(context.computeOnClient(client -> client.player.getZ()) - z > 70, "didn't cover ground at light speed");
			context.takeScreenshot("21_light_speed");
			context.getInput().releaseKey(options -> options.keyUp);
			context.getInput().releaseKey(options -> options.keySprint);
			context.waitTicks(20);
			check(context.computeOnClient(client -> client.player.getDeltaMovement().horizontalDistance()) < 0.05, "didn't stop");
			// A wall across the way: run up it.
			onServer(world, player -> wall(player, 12));
			context.waitTicks(10);
			double ground = context.computeOnClient(client -> client.player.getY());
			context.getInput().holdKey(options -> options.keySprint);
			context.getInput().holdKey(options -> options.keyUp);
			context.waitTicks(30);
			double highest = context.computeOnClient(client -> client.player.getY());
			context.getInput().releaseKey(options -> options.keyUp);
			context.getInput().releaseKey(options -> options.keySprint);
			check(highest - ground > 4, "didn't run up the wall: " + (highest - ground));
			context.waitTicks(20);
			context.getInput().pressKey(InputConstants.KEY_H);
			context.waitTicks(5);
			check(context.computeOnClient(client -> org.roview.randywinterclassic26.power.RivalPower.inFlashtime(client.player)), "H didn't start Flashtime");
			context.takeScreenshot("22_flashtime");
			// Phase through a fresh wall.
			onServer(world, player -> {
				player.teleportTo(500.5, -60, 500.5);
			});
			context.waitTicks(30);
			onServer(world, player -> wall(player, 3));
			context.waitTicks(10);
			context.getInput().holdKey(InputConstants.KEY_J);
			context.waitTicks(5);
			context.getInput().holdKey(options -> options.keyUp);
			context.waitTicks(25);
			context.getInput().releaseKey(options -> options.keyUp);
			context.getInput().releaseKey(InputConstants.KEY_J);
			context.waitTicks(10);
			check(context.computeOnClient(client -> client.player.getZ()) > 505, "didn't phase through: z " + context.computeOnClient(client -> client.player.getZ()));
			context.takeScreenshot("23_phased");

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

	/** Jump (and optionally press jump again near the top); the most the player rose, in blocks. */
	private static double jumpHeight(ClientGameTestContext context, int extraJumps) {
		double start = context.computeOnClient(client -> client.player.getY());
		double highest = start;
		// Press jump on the ground, then again every six ticks.
		for (int tick = 0; tick < 25 + extraJumps * 6; tick++) {
			if (tick % 6 == 0 && tick <= extraJumps * 6) {
				context.getInput().holdKey(options -> options.keyJump);
			} else if (tick % 6 == 2) {
				context.getInput().releaseKey(options -> options.keyJump);
			}
			context.waitTick();
			highest = Math.max(highest, context.computeOnClient(client -> client.player.getY()));
		}
		return highest - start;
	}

	/** Ask Xaero's radar whether it leaves out another player wearing {@code charms} (XaeroRadarMixin). */
	private static boolean radarHides(net.minecraft.client.Minecraft client, List<Item> charms) {
		RemotePlayer other = new RemotePlayer(client.level, new GameProfile(UUID.randomUUID(), "other"));
		other.setAttached(Charm.EQUIPPED, charms);
		try {
			Class<?> radar = Class.forName("xaero.hud.minimap.radar.state.RadarStateUpdater");
			var constructor = radar.getConstructors()[0];
			var method = radar.getDeclaredMethod("isInvisibleTo", Entity.class, Player.class);
			method.setAccessible(true);
			return (boolean) method.invoke(constructor.newInstance(null, null), other, client.player);
		} catch (ReflectiveOperationException e) {
			throw new AssertionError("Xaero's radar changed", e);
		}
	}

	private static double speed(ClientGameTestContext context) {
		return context.computeOnClient(client -> client.player.getDeltaMovement().length());
	}

	private static double runSpeed(ClientGameTestContext context) {
		return context.computeOnClient(client -> org.roview.randywinterclassic26.client.speed.RivalClient.runSpeed());
	}

	/** A stone wall across the way, {@code ahead} blocks south of the player. */
	private static void wall(ServerPlayer player, int ahead) {
		var origin = player.blockPosition();
		for (int x = -4; x <= 4; x++) {
			for (int y = 0; y < 6; y++) {
				player.level().setBlockAndUpdate(origin.offset(x, y, ahead), net.minecraft.world.level.block.Blocks.STONE.defaultBlockState());
			}
		}
	}

	private static float fov(ClientGameTestContext context) {
		return context.computeOnClient(client -> client.gameRenderer.mainCamera().getFov());
	}

	private static void tapJump(ClientGameTestContext context) {
		context.getInput().holdKey(options -> options.keyJump);
		context.waitTicks(2);
		context.getInput().releaseKey(options -> options.keyJump);
		context.waitTick();
	}

	/** Window coordinates of a charm's slot in the open Charms screen's collection grid. */
	private static double[] collectionSlot(ClientGameTestContext context, Item charm) {
		int index = ModItems.CHARMS.indexOf(charm);
		return context.computeOnClient(client -> {
			AbstractContainerScreenAccessor screen = (AbstractContainerScreenAccessor) client.gui.screen();
			double scale = client.getWindow().getGuiScale();
			// The Shrimp Charm, last in the list, sits at the end of the fragment row under the six grid rows.
			boolean shrimp = charm == ModItems.SHRIMP_CHARM;
			int column = shrimp ? 8 : index % 9;
			int top = shrimp ? 64 + 6 * 18 + 4 : 64 + (index / 9) * 18;
			return new double[] {(screen.randywinterclassic26$getLeftPos() + 8 + column * 18 + 8) * scale,
					(screen.randywinterclassic26$getTopPos() + top + 8) * scale};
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
