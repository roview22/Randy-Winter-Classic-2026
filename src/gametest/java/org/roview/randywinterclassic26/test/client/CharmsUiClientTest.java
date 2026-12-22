package org.roview.randywinterclassic26.test.client;

import java.util.List;
import java.util.function.Consumer;

import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.CameraType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;

import org.roview.randywinterclassic26.charm.Charm;
import org.roview.randywinterclassic26.charm.ShrimpFragments;
import org.roview.randywinterclassic26.client.charms.CharmScreen;
import org.roview.randywinterclassic26.item.ModItems;
import org.roview.randywinterclassic26.power.CombatLock;
import org.roview.randywinterclassic26.power.DefenderPower;
import org.roview.randywinterclassic26.power.MorphPower;

/**
 * A UI survey, for a human (or Claude) to look at. It saves a screenshot of every charm in the Charms menu (the tooltip
 * and the recipe panel beside it), of the menu in its other states (locked notches, the combat lock, a charm that
 * doesn't fit, scrolled sections), and of the in-world look of the charms the main client test doesn't cover. Advancement
 * toasts are cleared before each shot so they don't hide the panel. Every in-world scene is wrapped: one that
 * fails is printed as UI-SCENE-FAILED and the rest still run.
 */
public class CharmsUiClientTest implements FabricClientGameTest {
	private static ClientGameTestContext context;

	@Override
	public void runTest(ClientGameTestContext testContext) {
		context = testContext;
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

			menuRecipes(world);
			menuStates(world);
			menuEdgeCases(world);
			pureScenes(world);
			worldScenes(world);
			comboScenes(world);
		}
	}

	// ---- The Charms menu ------------------------------------------------------------------------------------------------

	/** Nothing owned: hover each charm, so its tooltip and recipe panel show. */
	private static void menuRecipes(TestSingleplayerContext world) {
		onServer(world, player -> player.setAttached(Charm.UNLOCKED_NOTCHES, Charm.NOTCHES));
		context.waitTicks(3);
		openMenu();
		shot("menu_00_empty");
		for (Item charm : ModItems.CHARMS) {
			String name = BuiltInRegistries.ITEM.getKey(charm).getPath();
			scene("recipe " + name, () -> {
				double[] at = slot(charm);
				context.getInput().setCursorPos(at[0], at[1]);
				context.waitTicks(2);
				shot("recipe_" + name);
			});
		}
		closeMenu();
	}

	private static void menuStates(TestSingleplayerContext world) {
		onServer(world, player -> {
			for (Item charm : ModItems.CHARMS) {
				Charm.learn(player, charm);
			}
			ShrimpFragments.ALL.forEach(fragment -> ShrimpFragments.grant(player, fragment));
			player.setAttached(Charm.UNLOCKED_NOTCHES, 3);
		});
		context.waitTicks(5);
		openMenu();
		scene("menu notch hovers", () -> {
			shot("menu_01_everything_owned_three_notches");
			hover(pip(5));
			shot("menu_02_hover_a_later_locked_pip");
			hover(pip(3));
			shot("menu_03_hover_the_next_pip");
			hover(costIcon());
			shot("menu_04_hover_the_cost_icon");
			hover(slot(ModItems.PHOENIX_CHARM));
			shot("menu_05_a_charm_too_big_for_the_notches");
		});
		closeMenu();

		onServer(world, player -> {
			player.setAttached(Charm.UNLOCKED_NOTCHES, Charm.NOTCHES);
			equip(player, ModItems.BASIC_MINING_CHARM, ModItems.BASIC_HEALTH_CHARM, ModItems.HAT_CHARM, ModItems.ZOOM_CHARM,
					ModItems.TOOTHBRUSH_CHARM, ModItems.MAGNET_CHARM);
		});
		context.waitTicks(5);
		openMenu();
		scene("menu loadout", () -> {
			shot("menu_06_loadout");
			hover(slot(ModItems.SUPER_MINING_CHARM));
			shot("menu_07_same_family_as_an_equipped_charm");
			hover(slot(ModItems.HAT_CHARM));
			shot("menu_08_an_equipped_charm_takes_off");
			hover(slot(ModItems.SHRIMP_CHARM));
			shot("menu_09_shrimp_owned");
			for (Item charm : List.of(ModItems.SHROUD_CHARM, ModItems.PORTAL_CHARM, ModItems.PHOENIX_CHARM)) {
				hover(slot(charm));
				shot("menu_10_scrolled_to_" + BuiltInRegistries.ITEM.getKey(charm).getPath());
			}
		});
		closeMenu();

		onServer(world, player -> CombatLock.mark(player));
		context.waitTicks(3);
		openMenu();
		scene("menu combat lock", () -> {
			shot("menu_11_combat_lock_title");
			hover(slot(ModItems.HAT_CHARM));
			shot("menu_12_combat_lock_hover");
		});
		closeMenu();
		onServer(world, player -> CombatLock.clear(player));
	}

	// ---- The world ------------------------------------------------------------------------------------------------------

	private static void check(boolean condition, String message) {
		if (!condition) {
			throw new AssertionError(message);
		}
	}

	private static <T> T onServerGet(TestSingleplayerContext world, java.util.function.Function<ServerPlayer, T> read) {
		Object[] box = new Object[1];
		world.getServer().runOnServer(server -> box[0] = read.apply(server.getPlayerList().getPlayers().getFirst()));
		@SuppressWarnings("unchecked")
		T value = (T) box[0];
		return value;
	}

	private static void click(double[] at, int button) {
		context.getInput().setCursorPos(at[0], at[1]);
		context.waitTicks(2);
		context.getInput().pressMouse(button);
		context.waitTicks(4);
	}

	/** Mouse behaviour of the Charms menu: scrolling, wrong buttons, locked notches, uncraftable charms, closing. */
	private static void menuEdgeCases(TestSingleplayerContext world) {
		onServer(world, player -> {
			equip(player);
			for (Item charm : ModItems.CHARMS) {
				Charm.forget(player, charm);
			}
			player.getInventory().clearContent();
			player.setAttached(Charm.UNLOCKED_NOTCHES, 1);
			Charm.learn(player, ModItems.GROWTH_CHARM);
			Charm.learn(player, ModItems.HAT_CHARM);
		});
		context.waitTicks(5);
		openMenu();

		scene("menu: wheel scrolling is clamped", () -> {
			check(context.computeOnClient(c -> ((CharmScreen) c.gui.screen()).scrollAmount()) == 0, "didn't start at the top");
			context.getInput().scroll(1.0);
			context.waitTicks(2);
			check(context.computeOnClient(c -> ((CharmScreen) c.gui.screen()).scrollAmount()) == 0, "scrolled above the top");
			for (int i = 0; i < 40; i++) {
				context.getInput().scroll(-1.0);
			}
			context.waitTicks(2);
			int bottom = context.computeOnClient(c -> ((CharmScreen) c.gui.screen()).scrollAmount());
			check(bottom > 0, "the wheel didn't scroll");
			shot("menu_edge_scrolled_to_the_bottom");
			context.getInput().scroll(-1.0);
			context.waitTicks(2);
			check(context.computeOnClient(c -> ((CharmScreen) c.gui.screen()).scrollAmount()) == bottom, "scrolled past the bottom");
			for (int i = 0; i < 60; i++) {
				context.getInput().scroll(1.0);
			}
			context.waitTicks(2);
			check(context.computeOnClient(c -> ((CharmScreen) c.gui.screen()).scrollAmount()) == 0, "didn't come back to the top");
		});

		scene("menu: only left clicks act", () -> {
			context.getInput().setCursorPos(slot(ModItems.GROWTH_CHARM)[0], slot(ModItems.GROWTH_CHARM)[1]);
			context.waitTicks(2);
			click(slot(ModItems.GROWTH_CHARM), InputConstants.MOUSE_BUTTON_RIGHT);
			check(!onServerGet(world, p -> Charm.isWearing(p, ModItems.GROWTH_CHARM)), "a right click equipped a charm");
			click(slot(ModItems.GROWTH_CHARM), InputConstants.MOUSE_BUTTON_LEFT);
			check(onServerGet(world, p -> Charm.isWearing(p, ModItems.GROWTH_CHARM)), "a left click didn't equip");
			click(slot(ModItems.GROWTH_CHARM), InputConstants.MOUSE_BUTTON_LEFT);
			check(!onServerGet(world, p -> Charm.isWearing(p, ModItems.GROWTH_CHARM)), "a second left click didn't take it off");
		});

		scene("menu: a charm that doesn't fit stays off", () -> {
			click(slot(ModItems.GROWTH_CHARM), InputConstants.MOUSE_BUTTON_LEFT);
			click(slot(ModItems.HAT_CHARM), InputConstants.MOUSE_BUTTON_LEFT);
			check(onServerGet(world, p -> Charm.isWearing(p, ModItems.GROWTH_CHARM) && !Charm.isWearing(p, ModItems.HAT_CHARM)),
					"the second charm went on with one notch");
			click(slot(ModItems.GROWTH_CHARM), InputConstants.MOUSE_BUTTON_LEFT);
		});

		scene("menu: locked notches and uncraftable charms", () -> {
			// Two ahead of the next notch: nothing. The next one without its item: nothing.
			click(pip(3), InputConstants.MOUSE_BUTTON_LEFT);
			click(pip(1), InputConstants.MOUSE_BUTTON_LEFT);
			check(onServerGet(world, p -> Charm.capacity(p)) == 1, "a notch unlocked without its diamond");
			// An uncrafted charm with no ingredients stays uncrafted.
			click(slot(ModItems.QUIVER_CHARM), InputConstants.MOUSE_BUTTON_LEFT);
			check(onServerGet(world, p -> !Charm.owns(p, ModItems.QUIVER_CHARM)), "crafted from nothing");
			// With the diamond, the next pip unlocks exactly one notch.
			onServer(world, p -> p.getInventory().add(new ItemStack(Items.DIAMOND, 2)));
			context.waitTicks(5);
			click(pip(1), InputConstants.MOUSE_BUTTON_LEFT);
			check(onServerGet(world, p -> Charm.capacity(p)) == 2, "the diamond didn't unlock a notch");
			check(onServerGet(world, p -> p.getInventory().countItem(Items.DIAMOND)) == 1, "the unlock didn't cost exactly one diamond");
			shot("menu_edge_after_one_unlock");
		});

		scene("menu: combat lock", () -> {
			onServer(world, p -> org.roview.randywinterclassic26.power.CombatLock.mark(p));
			context.waitTicks(3);
			click(slot(ModItems.GROWTH_CHARM), InputConstants.MOUSE_BUTTON_LEFT);
			check(onServerGet(world, p -> !Charm.isWearing(p, ModItems.GROWTH_CHARM)), "equipped during the combat lock");
			shot("menu_edge_combat_lock");
		});

		scene("menu: escape closes it", () -> {
			context.getInput().pressKey(InputConstants.KEY_ESCAPE);
			context.waitTicks(5);
			check(context.computeOnClient(c -> c.gui.screen() == null), "escape didn't close the menu");
		});
		context.runOnClient(client -> {
			if (client.gui.screen() != null) {
				client.player.closeContainer();
			}
		});
		context.waitTicks(3);
	}

	private static boolean wearing(TestSingleplayerContext world, Item charm) {
		return onServerGet(world, player -> Charm.isWearing(player, charm));
	}

	private static boolean pure(TestSingleplayerContext world, Item charm) {
		return onServerGet(world, player -> Charm.isPure(player, charm));
	}

	private static void resetCollection(TestSingleplayerContext world) {
		onServer(world, player -> {
			equip(player);
			for (Item charm : ModItems.CHARMS) {
				Charm.forget(player, charm);
			}
			player.getInventory().clearContent();
			player.setAttached(Charm.UNLOCKED_NOTCHES, Charm.NOTCHES);
			// The combat-lock scene before this one leaves the player locked out of changing charms.
			CombatLock.clear(player);
		});
		context.waitTicks(5);
	}

	/** Pure charms with the real mouse: the recipe panel, shift + click, the pure row, and what must not happen. */
	private static void pureScenes(TestSingleplayerContext world) {
		resetCollection(world);
		onServer(world, player -> {
			Charm.learn(player, ModItems.MAGNET_CHARM);
			Charm.learn(player, ModItems.GROWTH_CHARM);
			Charm.learn(player, ModItems.HAT_CHARM);
			player.getInventory().add(new ItemStack(Items.DRAGON_BREATH, 8));
			player.getInventory().add(new ItemStack(Items.CORNFLOWER));
		});
		context.waitTicks(5);
		openMenu();

		scene("pure: owned qualifying charm shows the pure recipe and a hint", () -> {
			hover(slot(ModItems.MAGNET_CHARM));
			shot("pure_01_recipe_panel_for_an_owned_charm");
			check(context.computeOnClient(c -> org.roview.randywinterclassic26.client.charms.CharmRecipesClient.pureRecipeFor(ModItems.MAGNET_CHARM) != null),
					"the client has no pure recipe");
			hover(slot(ModItems.GROWTH_CHARM));
			shot("pure_01b_recipe_panel_for_a_charm_that_cant_be_pure");
		});

		scene("pure: a plain click only equips (control)", () -> {
			click(slot(ModItems.MAGNET_CHARM), InputConstants.MOUSE_BUTTON_LEFT);
			check(wearing(world, ModItems.MAGNET_CHARM), "a plain click didn't equip it");
			check(!pure(world, ModItems.MAGNET_CHARM), "a plain click made it pure");
			check(onServerGet(world, p -> p.getInventory().countItem(Items.DRAGON_BREATH)) == 8, "a plain click used the ingredients");
			click(slot(ModItems.MAGNET_CHARM), InputConstants.MOUSE_BUTTON_LEFT);
			check(!wearing(world, ModItems.MAGNET_CHARM), "didn't come off");
		});

		scene("pure: shift + click on a charm that can't be pure just equips it", () -> {
			context.getInput().holdShift();
			click(slot(ModItems.GROWTH_CHARM), InputConstants.MOUSE_BUTTON_LEFT);
			context.getInput().releaseShift();
			check(wearing(world, ModItems.GROWTH_CHARM) && !pure(world, ModItems.GROWTH_CHARM), "Growth: " + wearing(world, ModItems.GROWTH_CHARM));
			check(onServerGet(world, p -> p.getInventory().countItem(Items.DRAGON_BREATH)) == 8, "ingredients were used");
			click(slot(ModItems.GROWTH_CHARM), InputConstants.MOUSE_BUTTON_LEFT);
		});

		scene("pure: shift + click makes it pure", () -> {
			context.getInput().holdShift();
			click(slot(ModItems.MAGNET_CHARM), InputConstants.MOUSE_BUTTON_LEFT);
			context.getInput().releaseShift();
			check(pure(world, ModItems.MAGNET_CHARM), "shift + click didn't purify it");
			check(!wearing(world, ModItems.MAGNET_CHARM), "purifying equipped something that was off");
			check(onServerGet(world, p -> p.getInventory().countItem(Items.DRAGON_BREATH)) == 0, "breath not used");
			check(onServerGet(world, p -> Charm.owns(p, ModItems.MAGNET_CHARM)), "no longer owned");
			hover(slot(ModItems.MAGNET_CHARM));
			shot("pure_02_after_shift_click");
		});

		scene("pure: a second shift + click does nothing but toggle", () -> {
			onServer(world, player -> {
				player.getInventory().add(new ItemStack(Items.DRAGON_BREATH, 8));
				player.getInventory().add(new ItemStack(Items.CORNFLOWER));
			});
			context.getInput().holdShift();
			click(slot(ModItems.MAGNET_CHARM), InputConstants.MOUSE_BUTTON_LEFT);
			context.getInput().releaseShift();
			check(wearing(world, ModItems.MAGNET_CHARM), "it should now be worn in the pure row");
			check(onServerGet(world, p -> p.getInventory().countItem(Items.DRAGON_BREATH)) == 8, "a second purify used items");
			shot("pure_03_worn_in_the_pure_row");
			double[] pureSlot = window(screen -> screen.pureSlotCentre(0));
			hover(pureSlot);
			shot("pure_04_pure_slot_tooltip");
			click(pureSlot, InputConstants.MOUSE_BUTTON_LEFT);
			check(!wearing(world, ModItems.MAGNET_CHARM), "clicking the pure slot didn't take it off");
		});

		scene("pure: five pure slots and nine ordinary slots", () -> {
			onServer(world, player -> {
				equip(player);
				for (Item charm : ModItems.PURE_FLOWERS.keySet()) {
					Charm.learn(player, charm);
					Charm.purify(player, charm);
				}
			});
			context.waitTicks(5);
			List<Item> pureOnes = List.of(ModItems.QUIVER_CHARM, ModItems.NIGHT_EYE_CHARM, ModItems.FEATHER_CHARM, ModItems.GILL_CHARM, ModItems.HAT_CHARM);
			for (Item charm : pureOnes) {
				click(slot(charm), InputConstants.MOUSE_BUTTON_LEFT);
			}
			click(slot(ModItems.LANTERN_CHARM), InputConstants.MOUSE_BUTTON_LEFT);
			check(!wearing(world, ModItems.LANTERN_CHARM), "a sixth pure charm was equipped");
			shot("pure_05_five_pure_slots_full_sixth_refused");
			hover(slot(ModItems.LANTERN_CHARM));
			shot("pure_06_tooltip_when_pure_slots_full");
			onServer(world, player -> {
				for (Item charm : List.of(ModItems.GROWTH_CHARM, ModItems.TOOTHBRUSH_CHARM, ModItems.BASIC_MINING_CHARM)) {
					Charm.learn(player, charm);
					Charm.equip(player, charm);
				}
			});
			context.waitTicks(5);
			shot("pure_07_pure_and_ordinary_rows");
			check(onServerGet(world, p -> Charm.equipped(p).size()) == 8, "ordinary charms didn't fit beside five pure ones");
		});

		scene("pure: a pure charm on the chest is hidden", () -> {
			onServer(world, player -> {
				equip(player);
				Charm.learn(player, ModItems.KEEPSAKE_CHARM);
				Charm.purify(player, ModItems.KEEPSAKE_CHARM);
				Charm.equip(player, ModItems.KEEPSAKE_CHARM);
			});
			context.waitTicks(3);
			check(onServerGet(world, p -> Charm.displayed(p).isEmpty()), "a pure charm would be drawn on the chest");
		});
		closeMenu();

		scene("pure: ender chest button works with a pure ender chest and a pure super satchel", () -> {
			onServer(world, player -> {
				equip(player);
				for (Item charm : List.of(ModItems.ENDER_CHEST_CHARM, ModItems.SUPER_SATCHEL_CHARM)) {
					Charm.learn(player, charm);
					Charm.purify(player, charm);
					Charm.equip(player, charm);
				}
			});
			context.waitTicks(5);
			context.getInput().pressKey(options -> options.keyInventory);
			context.waitTicks(10);
			shot("pure_08_inventory_with_pure_satchel_and_ender_chest");
			double[] at = context.computeOnClient(client -> {
				var screen = (org.roview.randywinterclassic26.client.mixin.AbstractContainerScreenAccessor) client.gui.screen();
				double scale = client.getWindow().getGuiScale();
				return new double[] {(screen.randywinterclassic26$getLeftPos() + org.roview.randywinterclassic26.client.InventoryExtras.BUTTON_X + 9) * scale,
						(screen.randywinterclassic26$getTopPos() + org.roview.randywinterclassic26.client.InventoryExtras.BUTTON_Y + 9) * scale};
			});
			click(at, InputConstants.MOUSE_BUTTON_LEFT);
			context.waitTicks(15);
			check(context.computeOnClient(c -> c.gui.screen() instanceof net.minecraft.client.gui.screens.inventory.ContainerScreen), "the ender chest didn't open");
			shot("pure_09_ender_chest_opened");
			context.runOnClient(client -> client.player.closeContainer());
			context.waitTicks(5);
		});
		onServer(world, player -> equip(player));
	}

	private static void worldScenes(TestSingleplayerContext world) {
		onServer(world, player -> {
			equip(player);
			player.teleportTo(300.5, -60, 300.5);
		});
		context.getInput().lookAt(0.0F, 0.0F);
		context.waitTicks(40);

		scene("hat", () -> {
			onServer(world, player -> equip(player, ModItems.HAT_CHARM));
			context.runOnClient(client -> client.options.setCameraType(CameraType.THIRD_PERSON_FRONT));
			context.waitTicks(10);
			shot("hat_front");
			context.runOnClient(client -> client.options.setCameraType(CameraType.THIRD_PERSON_BACK));
			context.waitTicks(5);
			shot("hat_back");
			onServer(world, player -> player.setItemSlot(EquipmentSlot.HEAD, new ItemStack(Items.IRON_HELMET)));
			context.runOnClient(client -> client.options.setCameraType(CameraType.THIRD_PERSON_FRONT));
			context.waitTicks(10);
			shot("hat_over_a_helmet");
			onServer(world, player -> player.setItemSlot(EquipmentSlot.HEAD, ItemStack.EMPTY));
			context.runOnClient(client -> client.options.setCameraType(CameraType.FIRST_PERSON));
		});

		scene("toothbrush", () -> {
			onServer(world, player -> {
				equip(player, ModItems.TOOTHBRUSH_CHARM);
				player.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.SPEED, 2400, 1));
				player.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.POISON, 2400, 0));
			});
			context.waitTicks(10);
			shot("toothbrush_effects_before");
			context.getInput().holdKey(InputConstants.KEY_J);
			context.waitTicks(30);
			shot("toothbrush_brushing_halfway");
			context.waitTicks(40);
			context.getInput().releaseKey(InputConstants.KEY_J);
			shot("toothbrush_done_cooldown");
		});

		scene("portal", () -> {
			onServer(world, player -> {
				equip(player, ModItems.PORTAL_CHARM);
				var origin = player.blockPosition();
				for (int x = -6; x <= 6; x++) {
					for (int y = 0; y < 5; y++) {
						player.level().setBlockAndUpdate(origin.offset(x, y, 6), Blocks.STONE_BRICKS.defaultBlockState());
					}
				}
			});
			context.waitTicks(10);
			context.getInput().lookAt(-20.0F, 5.0F);
			context.waitTicks(5);
			context.getInput().pressKey(InputConstants.KEY_V);
			context.waitTicks(5);
			context.getInput().lookAt(20.0F, 5.0F);
			context.waitTicks(5);
			context.getInput().pressKey(InputConstants.KEY_C);
			context.waitTicks(10);
			context.getInput().lookAt(0.0F, 5.0F);
			shot("portal_pair_first_person");
			context.runOnClient(client -> client.options.setCameraType(CameraType.THIRD_PERSON_BACK));
			context.waitTicks(5);
			shot("portal_pair_third_person");
			context.runOnClient(client -> client.options.setCameraType(CameraType.FIRST_PERSON));
		});

		scene("mimic and prop", () -> {
			// The real key flow: aim at a cow and press H; then at a crafting table with Prop.
			world.getServer().runCommand("summon minecraft:cow 300.5 -60 304.5 {NoAI:1b}");
			onServer(world, player -> equip(player, ModItems.MIMIC_CHARM));
			context.waitTicks(10);
			context.getInput().lookAt(0.0F, 12.0F);
			context.waitTicks(5);
			context.getInput().pressKey(InputConstants.KEY_H);
			context.runOnClient(client -> client.options.setCameraType(CameraType.THIRD_PERSON_BACK));
			context.waitTicks(20);
			shot("mimic_as_a_cow_third_person");
			context.runOnClient(client -> client.options.setCameraType(CameraType.FIRST_PERSON));
			context.waitTicks(5);
			shot("mimic_as_a_cow_first_person_hud");
			onServer(world, player -> {
				MorphPower.clear(player);
				player.setAttached(org.roview.randywinterclassic26.power.Cooldowns.MORPH, 0L);
				equip(player, ModItems.PROP_CHARM);
				player.level().setBlockAndUpdate(player.blockPosition().offset(0, 0, 3), Blocks.CRAFTING_TABLE.defaultBlockState());
			});
			context.waitTicks(10);
			context.getInput().lookAt(0.0F, 22.0F);
			context.waitTicks(5);
			context.getInput().pressKey(InputConstants.KEY_H);
			context.runOnClient(client -> client.options.setCameraType(CameraType.THIRD_PERSON_BACK));
			context.waitTicks(20);
			shot("prop_as_a_crafting_table_third_person");
			context.runOnClient(client -> client.options.setCameraType(CameraType.FIRST_PERSON));
			context.waitTicks(5);
			shot("prop_first_person_hud");
			onServer(world, player -> MorphPower.clear(player));
			context.waitTicks(5);
			shot("after_morph_cooldown_hud");
		});

		scene("x-ray", () -> {
			onServer(world, player -> equip(player, ModItems.XRAY_CHARM));
			world.getServer().runCommand("fill 295 -60 304 305 -56 304 minecraft:stone");
			world.getServer().runCommand("summon minecraft:zombie 299.5 -60 309.5 {NoAI:1b}");
			world.getServer().runCommand("summon minecraft:cow 303.5 -60 308.5 {NoAI:1b}");
			world.getServer().runCommand("summon minecraft:skeleton 301.5 -60 312.5 {NoAI:1b}");
			context.getInput().lookAt(0.0F, 2.0F);
			context.waitTicks(20);
			shot("xray_outlines_through_a_wall");
		});

		scene("invisibility", () -> {
			onServer(world, player -> {
				equip(player, ModItems.INVISIBILITY_CHARM);
				player.setItemSlot(EquipmentSlot.CHEST, new ItemStack(Items.DIAMOND_CHESTPLATE));
				player.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.DIAMOND_SWORD));
			});
			context.runOnClient(client -> client.options.setCameraType(CameraType.THIRD_PERSON_FRONT));
			context.waitTicks(15);
			shot("invisible_third_person");
			context.runOnClient(client -> client.options.setCameraType(CameraType.FIRST_PERSON));
			context.waitTicks(5);
			shot("invisible_first_person");
			onServer(world, player -> {
				player.setItemSlot(EquipmentSlot.CHEST, ItemStack.EMPTY);
				player.setItemSlot(EquipmentSlot.MAINHAND, ItemStack.EMPTY);
			});
		});

		scene("ironclad", () -> {
			onServer(world, player -> {
				equip(player, ModItems.IRONCLAD_CHARM);
				var zombies = player.level().getEntitiesOfClass(LivingEntity.class, player.getBoundingBox().inflate(20), e -> e != player
						&& e.getType() == EntityTypes.ZOMBIE);
				DefenderPower.hurt(player, 4.0F, zombies.isEmpty() ? null : zombies.getFirst());
			});
			context.runOnClient(client -> client.options.setCameraType(CameraType.THIRD_PERSON_BACK));
			context.waitTicks(20);
			shot("ironclad_golem_third_person");
			context.runOnClient(client -> client.options.setCameraType(CameraType.FIRST_PERSON));
			context.waitTicks(5);
			shot("ironclad_cooldown_hud");
		});

		scene("wolfpack", () -> {
			onServer(world, player -> {
				equip(player, ModItems.WOLFPACK_CHARM);
				var zombies = player.level().getEntitiesOfClass(LivingEntity.class, player.getBoundingBox().inflate(20), e -> e != player
						&& e.getType() == EntityTypes.ZOMBIE);
				DefenderPower.hurt(player, 20.0F, zombies.isEmpty() ? null : zombies.getFirst());
			});
			context.runOnClient(client -> client.options.setCameraType(CameraType.THIRD_PERSON_BACK));
			context.waitTicks(20);
			shot("wolfpack_ten_wolves_third_person");
			context.runOnClient(client -> client.options.setCameraType(CameraType.FIRST_PERSON));
		});

		scene("zoom", () -> {
			onServer(world, player -> equip(player, ModItems.ZOOM_CHARM));
			context.waitTicks(5);
			shot("zoom_off");
			context.getInput().holdKey(InputConstants.KEY_X);
			context.waitTicks(15);
			shot("zoom_on");
			context.getInput().releaseKey(InputConstants.KEY_X);
		});

		scene("night eye", () -> {
			world.getServer().runCommand("time set midnight");
			onServer(world, player -> equip(player, ModItems.NIGHT_EYE_CHARM));
			context.waitTicks(20);
			shot("night_eye_at_midnight");
			onServer(world, player -> equip(player));
			context.waitTicks(20);
			shot("midnight_without_night_eye");
			world.getServer().runCommand("time set noon");
		});

		scene("enderman cooldown hud", () -> {
			onServer(world, player -> equip(player, ModItems.ENDERMAN_CHARM));
			context.getInput().lookAt(0.0F, 4.0F);
			context.waitTicks(5);
			shot("enderman_ready_hud");
			context.getInput().pressKey(InputConstants.KEY_V);
			context.waitTicks(3);
			shot("enderman_cooldown_hud");
		});

		scene("tide and gill underwater", () -> {
			onServer(world, player -> {
				equip(player, ModItems.TIDE_CHARM);
				player.teleportTo(300.5, -62, 340.5);
			});
			world.getServer().runCommand("fill 296 -62 336 304 -56 344 minecraft:water");
			world.getServer().runCommand("tp @a 300.5 -60 340.5");
			context.waitTicks(30);
			shot("tide_underwater");
		});
	}

	/** Charms worn together: each scene wears a pair (or a full loadout) that fits, and looks at the result. */
	private static void comboScenes(TestSingleplayerContext world) {
		onServer(world, player -> {
			equip(player);
			player.teleportTo(300.5, -60, 300.5);
			player.getInventory().clearContent();
		});
		context.getInput().lookAt(0.0F, 0.0F);
		context.waitTicks(30);

		scene("combo: hat and invisibility", () -> {
			onServer(world, player -> equip(player, ModItems.HAT_CHARM, ModItems.INVISIBILITY_CHARM));
			context.runOnClient(client -> client.options.setCameraType(CameraType.THIRD_PERSON_FRONT));
			context.waitTicks(15);
			shot("combo_hat_and_invisibility_front");
			context.runOnClient(client -> client.options.setCameraType(CameraType.FIRST_PERSON));
		});

		scene("combo: prop and invisibility", () -> {
			onServer(world, player -> {
				equip(player, ModItems.PROP_CHARM, ModItems.INVISIBILITY_CHARM);
				player.setAttached(org.roview.randywinterclassic26.power.Cooldowns.MORPH, 0L);
				player.level().setBlockAndUpdate(player.blockPosition().offset(0, 0, 3), Blocks.CRAFTING_TABLE.defaultBlockState());
			});
			context.waitTicks(10);
			context.getInput().lookAt(0.0F, 22.0F);
			context.waitTicks(5);
			context.getInput().pressKey(InputConstants.KEY_H);
			context.runOnClient(client -> client.options.setCameraType(CameraType.THIRD_PERSON_BACK));
			context.waitTicks(20);
			shot("combo_prop_and_invisibility_third_person");
			context.runOnClient(client -> client.options.setCameraType(CameraType.FIRST_PERSON));
			context.waitTicks(5);
			shot("combo_prop_and_invisibility_first_person");
			onServer(world, player -> MorphPower.clear(player));
			context.getInput().lookAt(0.0F, 0.0F);
		});

		scene("combo: two epic charms on the chest", () -> {
			onServer(world, player -> {
				equip(player, ModItems.SUPER_MINING_CHARM, ModItems.SUPER_LUCK_CHARM);
				player.setItemSlot(EquipmentSlot.CHEST, ItemStack.EMPTY);
			});
			context.runOnClient(client -> client.options.setCameraType(CameraType.THIRD_PERSON_FRONT));
			context.waitTicks(15);
			shot("combo_two_epics_chest_front");
			context.runOnClient(client -> client.options.setCameraType(CameraType.FIRST_PERSON));
		});

		scene("combo: giant and reach", () -> {
			onServer(world, player -> equip(player, ModItems.GIANT_CHARM, ModItems.REACH_CHARM));
			context.waitTicks(30);
			context.runOnClient(client -> client.options.setCameraType(CameraType.THIRD_PERSON_BACK));
			context.waitTicks(10);
			shot("combo_giant_and_reach_third_person");
			context.runOnClient(client -> client.options.setCameraType(CameraType.FIRST_PERSON));
		});

		scene("combo: tiny and hat", () -> {
			onServer(world, player -> equip(player, ModItems.TINY_CHARM, ModItems.HAT_CHARM));
			context.waitTicks(20);
			context.runOnClient(client -> client.options.setCameraType(CameraType.THIRD_PERSON_FRONT));
			context.waitTicks(10);
			shot("combo_tiny_and_hat_front");
			context.runOnClient(client -> client.options.setCameraType(CameraType.FIRST_PERSON));
		});

		scene("combo: necromancer and a zombie", () -> {
			world.getServer().runCommand("summon minecraft:zombie 300.5 -60 303.5");
			world.getServer().runCommand("summon minecraft:skeleton 297.5 -60 303.5");
			onServer(world, player -> equip(player, ModItems.NECROMANCER_CHARM));
			context.runOnClient(client -> client.options.setCameraType(CameraType.THIRD_PERSON_BACK));
			context.waitTicks(60);
			onServer(world, player -> {
				var mobs = player.level().getEntitiesOfClass(net.minecraft.world.entity.Mob.class, player.getBoundingBox().inflate(10),
						m -> m.getType() == EntityTypes.ZOMBIE || m.getType() == EntityTypes.SKELETON);
				for (var mob : mobs) {
					if (mob.getTarget() == player) {
						System.err.println("UI-SCENE-FAILED necromancer: " + mob.getType() + " is targeting the wearer");
					}
				}
			});
			shot("combo_necromancer_zombie_and_skeleton");
			context.runOnClient(client -> client.options.setCameraType(CameraType.FIRST_PERSON));
			world.getServer().runCommand("kill @e[type=minecraft:zombie]");
			world.getServer().runCommand("kill @e[type=minecraft:skeleton]");
		});

		scene("combo: satiety and infinity hud", () -> {
			onServer(world, player -> {
				equip(player, ModItems.SATIETY_CHARM, ModItems.HEARTH_CHARM, ModItems.INFINITY_CHARM);
			});
			context.waitTicks(10);
			shot("combo_satiety_and_infinity_hud");
		});

		scene("combo: nine common charms in the menu", () -> {
			onServer(world, player -> equip(player, ModItems.GROWTH_CHARM, ModItems.QUIVER_CHARM, ModItems.MAGNET_CHARM,
					ModItems.NIGHT_EYE_CHARM, ModItems.FEATHER_CHARM, ModItems.GILL_CHARM, ModItems.LANTERN_CHARM,
					ModItems.WISDOM_CHARM, ModItems.ANGLER_CHARM));
			context.waitTicks(5);
			openMenu();
			shot("combo_nine_commons_menu");
			closeMenu();
			shot("combo_nine_commons_hud");
		});

		scene("combo: homing and explosive arrow charms in the menu", () -> {
			onServer(world, player -> equip(player, ModItems.HOMING_CHARM, ModItems.EXPLOSIVE_ARROW_CHARM, ModItems.QUIVER_CHARM));
			context.waitTicks(5);
			openMenu();
			shot("combo_archer_menu");
			closeMenu();
		});

		scene("inventory charms button", () -> {
			onServer(world, player -> equip(player, ModItems.ENDER_CHEST_CHARM));
			context.waitTicks(5);
			context.getInput().pressKey(options -> options.keyInventory);
			context.waitTicks(10);
			shot("inventory_with_charms_and_ender_chest_buttons");
			double[] at = context.computeOnClient(client -> {
				var screen = (org.roview.randywinterclassic26.client.mixin.AbstractContainerScreenAccessor) client.gui.screen();
				double scale = client.getWindow().getGuiScale();
				return new double[] {(screen.randywinterclassic26$getLeftPos() + org.roview.randywinterclassic26.client.InventoryExtras.CHARMS_BUTTON_X + 9) * scale,
						(screen.randywinterclassic26$getTopPos() + org.roview.randywinterclassic26.client.InventoryExtras.BUTTON_Y + 9) * scale};
			});
			context.getInput().setCursorPos(at[0], at[1]);
			context.waitTicks(30);
			shot("inventory_charms_button_hover");
			context.getInput().pressMouse(InputConstants.MOUSE_BUTTON_LEFT);
			context.waitForScreen(CharmScreen.class);
			context.waitTicks(3);
			shot("charms_menu_from_the_inventory_button");
			closeMenu();
		});

		onServer(world, player -> equip(player));
	}

	// ---- Helpers ------------------------------------------------------------------------------------------------------

	/** Runs a scene; a failure is printed and the survey carries on. */
	private static void scene(String name, Runnable body) {
		try {
			body.run();
		} catch (Throwable t) {
			System.err.println("UI-SCENE-FAILED " + name + ": " + t);
			try {
				context.runOnClient(client -> {
					client.options.setCameraType(CameraType.FIRST_PERSON);
				});
			} catch (Throwable ignored) {
				// Nothing more to do.
			}
		}
	}

	private static void shot(String name) {
		context.runOnClient(client -> client.gui.toastManager().clear());
		context.waitTick();
		context.takeScreenshot(name);
	}

	private static void openMenu() {
		context.getInput().pressKey(InputConstants.KEY_K);
		context.waitForScreen(CharmScreen.class);
		context.waitTicks(2);
	}

	private static void closeMenu() {
		context.runOnClient(client -> client.player.closeContainer());
		context.waitTicks(3);
	}

	private static void hover(double[] at) {
		context.getInput().setCursorPos(at[0], at[1]);
		context.waitTicks(2);
	}

	private static double[] slot(Item charm) {
		return window(screen -> screen.centreOf(charm));
	}

	private static double[] pip(int index) {
		return window(screen -> screen.pipCentre(index));
	}

	private static double[] costIcon() {
		return window(CharmScreen::costIconCentre);
	}

	private static double[] window(java.util.function.Function<CharmScreen, double[]> where) {
		return context.computeOnClient(client -> {
			double scale = client.getWindow().getGuiScale();
			double[] centre = where.apply((CharmScreen) client.gui.screen());
			return new double[] {centre[0] * scale, centre[1] * scale};
		});
	}

	private static void onServer(TestSingleplayerContext world, Consumer<ServerPlayer> action) {
		world.getServer().runOnServer(server -> action.accept(server.getPlayerList().getPlayers().getFirst()));
	}

	private static void equip(ServerPlayer player, Item... charms) {
		player.setAttached(Charm.UNLOCKED_NOTCHES, Charm.NOTCHES);
		for (Item charm : List.copyOf(Charm.equipped(player))) {
			Charm.unequip(player, charm);
		}
		for (Item charm : charms) {
			Charm.learn(player, charm);
			Charm.equip(player, charm);
		}
	}
}
