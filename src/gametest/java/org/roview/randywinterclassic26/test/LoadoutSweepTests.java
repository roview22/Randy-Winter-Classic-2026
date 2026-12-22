package org.roview.randywinterclassic26.test;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

import org.roview.randywinterclassic26.charm.Charm;
import org.roview.randywinterclassic26.item.ModItems;
import org.roview.randywinterclassic26.power.DoubleJumpPower;

/**
 * Every pair of charms that can be worn together (and many random full loadouts) is worn, exercised (damage, XP,
 * a full inventory, mining, hunger, a double jump) and taken off again. Nothing may throw, both charms must stay on,
 * the player must live, and every attribute must return to its starting value (no modifier leaks). The slices run
 * in parallel, so each gets its own player.
 */
public class LoadoutSweepTests {
	private static final int SLICES = 6;

	/** Every legal pair, in a fixed order. */
	private static List<List<Item>> legalPairs(ServerPlayer probe, boolean pure) {
		List<List<Item>> pairs = new ArrayList<>();
		List<Item> all = new ArrayList<>(ModItems.CHARMS);
		for (int i = 0; i < all.size(); i++) {
			for (int j = i + 1; j < all.size(); j++) {
				TestSupport.unequipAll(probe);
				probe.setAttached(Charm.UNLOCKED_NOTCHES, Charm.NOTCHES);
				learn(probe, all.get(i), pure);
				learn(probe, all.get(j), pure);
				if (Charm.equip(probe, all.get(i)) && Charm.equip(probe, all.get(j))) {
					pairs.add(List.of(all.get(i), all.get(j)));
				}
			}
		}
		TestSupport.unequipAll(probe);
		return pairs;
	}

	/** Learns the charm, and makes it Pure too when the sweep is the Pure one and it can be. */
	private static void learn(ServerPlayer player, Item charm, boolean pure) {
		Charm.learn(player, charm);
		if (pure && Charm.canPurify(player, charm)) {
			Charm.purify(player, charm);
		}
	}

	private static List<List<Item>> randomLoadouts(ServerPlayer probe, int count, long seed, boolean pure) {
		Random random = new Random(seed);
		List<List<Item>> loadouts = new ArrayList<>();
		for (int n = 0; n < count; n++) {
			TestSupport.unequipAll(probe);
			probe.setAttached(Charm.UNLOCKED_NOTCHES, Charm.NOTCHES);
			List<Item> order = new ArrayList<>(ModItems.CHARMS);
			java.util.Collections.shuffle(order, random);
			List<Item> worn = new ArrayList<>();
			for (Item charm : order) {
				learn(probe, charm, pure);
				if (Charm.equip(probe, charm)) {
					worn.add(charm);
				}
			}
			loadouts.add(worn);
		}
		TestSupport.unequipAll(probe);
		return loadouts;
	}

	private static Map<Holder<Attribute>, Double> baseline(ServerPlayer player) {
		Map<Holder<Attribute>, Double> values = new HashMap<>();
		BuiltInRegistries.ATTRIBUTE.listElements().forEach(holder -> {
			if (player.getAttributes().hasAttribute(holder)) {
				values.put(holder, player.getAttributeValue(holder));
			}
		});
		return values;
	}

	private static String names(List<Item> loadout) {
		return loadout.stream().map(item -> net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(item).getPath()).toList().toString();
	}

	private static void exercise(GameTestHelper helper, ServerPlayer player) {
		helper.setBlock(6, 1, 6, Blocks.IRON_ORE);
		player.hurtServer(helper.getLevel(), helper.getLevel().damageSources().generic(), 1.0F);
		player.giveExperiencePoints(7);
		player.getInventory().add(new ItemStack(Items.DIRT, 64));
		player.getInventory().add(new ItemStack(Items.COBBLESTONE, 64));
		player.causeFoodExhaustion(4.0F);
		player.gameMode.destroyBlock(helper.absolutePos(new BlockPos(6, 1, 6)));
		DoubleJumpPower.onDoubleJump(player);
	}

	private static void sweep(GameTestHelper helper, java.util.function.Function<ServerPlayer, List<List<Item>>> source, int slice, int slices, boolean pure) {
		TestSupport.floor(helper);
		ServerPlayer player = TestSupport.player(helper, GameType.SURVIVAL, new Vec3(3.5, 1, 3.5));
		Map<Holder<Attribute>, Double> base = baseline(player);
		List<List<Item>> all = source.apply(player);
		List<List<Item>> mine = new ArrayList<>();
		for (int i = slice; i < all.size(); i += slices) {
			mine.add(all.get(i));
		}
		helper.assertTrue(!mine.isEmpty(), "no loadouts to try");
		System.out.println("LOADOUT-SWEEP slice " + slice + "/" + slices + ": " + mine.size() + " of " + all.size() + " loadouts");
		int[] state = {0, 0}; // loadout index, phase
		helper.onEachTick(() -> {
			if (state[0] >= mine.size()) {
				return;
			}
			List<Item> loadout = mine.get(state[0]);
			switch (state[1]) {
				case 0 -> {
					TestSupport.unequipAll(player);
					player.setHealth(player.getMaxHealth());
					player.setAttached(Charm.UNLOCKED_NOTCHES, Charm.NOTCHES);
					for (Item charm : loadout) {
						learn(player, charm, pure);
						helper.assertTrue(Charm.equip(player, charm), "couldn't equip " + charm + " in " + names(loadout));
					}
					exercise(helper, player);
				}
				case 1 -> {
					helper.assertTrue(player.isAlive(), "the player died wearing " + names(loadout));
					for (Item charm : loadout) {
						helper.assertTrue(Charm.isWearing(player, charm), charm + " was taken off by the server in " + names(loadout));
					}
					exercise(helper, player);
				}
				case 2 -> {
					TestSupport.unequipAll(player);
					player.getInventory().clearContent();
				}
				default -> {
					helper.getLevel().getEntitiesOfClass(ItemEntity.class, helper.getBounds()).forEach(ItemEntity::discard);
					helper.assertTrue(player.isAlive(), "the player died after " + names(loadout));
					for (var entry : base.entrySet()) {
						double now = player.getAttributeValue(entry.getKey());
						helper.assertTrue(Math.abs(now - entry.getValue()) < 1.0E-6, "attribute " + entry.getKey().getRegisteredName()
								+ " is " + now + ", not " + entry.getValue() + ", after wearing " + names(loadout));
					}
					state[0]++;
					state[1] = -1;
					if (state[0] >= mine.size()) {
						System.out.println("LOADOUT-SWEEP slice " + slice + " finished " + mine.size());
						TestSupport.remove(player);
						helper.succeed();
					}
				}
			}
			state[1]++;
		});
	}

	private static final java.util.function.Function<ServerPlayer, List<List<Item>>> PAIRS = probe -> legalPairs(probe, false);
	private static final java.util.function.Function<ServerPlayer, List<List<Item>>> PURE_PAIRS = probe -> legalPairs(probe, true);

	@GameTest(maxTicks = 1500) public void pairsSlice0(GameTestHelper helper) { sweep(helper, PAIRS, 0, SLICES, false); }
	@GameTest(maxTicks = 1500) public void pairsSlice1(GameTestHelper helper) { sweep(helper, PAIRS, 1, SLICES, false); }
	@GameTest(maxTicks = 1500) public void pairsSlice2(GameTestHelper helper) { sweep(helper, PAIRS, 2, SLICES, false); }
	@GameTest(maxTicks = 1500) public void pairsSlice3(GameTestHelper helper) { sweep(helper, PAIRS, 3, SLICES, false); }
	@GameTest(maxTicks = 1500) public void pairsSlice4(GameTestHelper helper) { sweep(helper, PAIRS, 4, SLICES, false); }
	@GameTest(maxTicks = 1500) public void pairsSlice5(GameTestHelper helper) { sweep(helper, PAIRS, 5, SLICES, false); }

	@GameTest(maxTicks = 1500)
	public void randomFullLoadouts(GameTestHelper helper) {
		sweep(helper, probe -> randomLoadouts(probe, 200, 20261221L, false), 0, 1, false);
	}

	// The same again with every qualifying charm Pure: more charms fit at once (five extra slots, no notches).
	@GameTest(maxTicks = 2500) public void purePairsSlice0(GameTestHelper helper) { sweep(helper, PURE_PAIRS, 0, 4, true); }
	@GameTest(maxTicks = 2500) public void purePairsSlice1(GameTestHelper helper) { sweep(helper, PURE_PAIRS, 1, 4, true); }
	@GameTest(maxTicks = 2500) public void purePairsSlice2(GameTestHelper helper) { sweep(helper, PURE_PAIRS, 2, 4, true); }
	@GameTest(maxTicks = 2500) public void purePairsSlice3(GameTestHelper helper) { sweep(helper, PURE_PAIRS, 3, 4, true); }

	@GameTest(maxTicks = 1500)
	public void randomFullLoadoutsWithPureCharms(GameTestHelper helper) {
		sweep(helper, probe -> randomLoadouts(probe, 200, 20261222L, true), 0, 1, true);
	}
}
