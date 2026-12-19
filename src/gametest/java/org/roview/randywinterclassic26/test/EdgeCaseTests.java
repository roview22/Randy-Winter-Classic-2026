package org.roview.randywinterclassic26.test;

import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.entity.projectile.arrow.Arrow;
import net.minecraft.world.item.BowItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.trading.ItemCost;
import net.minecraft.world.item.trading.MerchantOffer;
import net.minecraft.world.item.trading.MerchantOffers;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LightBlock;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.Vec3;

import org.roview.randywinterclassic26.emblem.Emblem;
import org.roview.randywinterclassic26.item.ModItems;

/** Edge cases: interactions with vanilla rules, blocks and items. */
public class EdgeCaseTests {
	private static final String KEEP_INVENTORY = "randywinterclassic26-test:keep_inventory";
	private static final String ARROW_GRIEFING = "randywinterclassic26-test:arrow_griefing";

	// ---- Death

	@GameTest(environment = KEEP_INVENTORY, maxTicks = 40)
	public void keepInventoryKeepsTotemsOn(GameTestHelper helper) {
		ServerPlayer player = TestSupport.survivalPlayer(helper);
		TestSupport.equip(player, ModItems.STRENGTH_TOTEM);
		player.hurtServer(helper.getLevel(), player.damageSources().genericKill(), Float.MAX_VALUE);
		helper.runAfterDelay(2, () -> {
			helper.assertTrue(Emblem.isWearing(player, ModItems.STRENGTH_TOTEM), "keepInventory: totem still equipped");
			helper.assertTrue(helper.getEntities(EntityTypes.ITEM).isEmpty(), "keepInventory: nothing dropped");
			TestSupport.remove(player);
			helper.succeed();
		});
	}

	@GameTest(maxTicks = 60)
	public void phoenixGoesBeforeAHeldTotemOfUndying(GameTestHelper helper) {
		ServerPlayer player = TestSupport.survivalPlayer(helper);
		TestSupport.equip(player, ModItems.PHOENIX_TOTEM);
		player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.TOTEM_OF_UNDYING));
		helper.runAfterDelay(2, () -> {
			player.hurtServer(helper.getLevel(), player.damageSources().generic(), 1000.0F);
			helper.assertTrue(player.isAlive(), "survived the first fatal hit");
			helper.assertTrue(player.getMainHandItem().is(Items.TOTEM_OF_UNDYING), "the Phoenix saved them, not the held Totem of Undying");
			helper.runAfterDelay(25, () -> {
				player.hurtServer(helper.getLevel(), player.damageSources().generic(), 1000.0F);
				helper.assertTrue(player.isAlive(), "the Totem of Undying saves them while the Phoenix recharges");
				helper.assertTrue(player.getMainHandItem().isEmpty(), "the Totem of Undying was used up");
				TestSupport.remove(player);
				helper.succeed();
			});
		});
	}

	// ---- Dropped treasure

	@GameTest(maxTicks = 60)
	public void totemsAreRescuedFromTheVoid(GameTestHelper helper) {
		var level = helper.getLevel();
		Vec3 above = helper.absoluteVec(new Vec3(3.5, 2, 3.5));
		ItemEntity totem = new ItemEntity(level, above.x, level.getMinY() - 70, above.z, new ItemStack(ModItems.PHOENIX_TOTEM));
		ItemEntity dirt = new ItemEntity(level, above.x, level.getMinY() - 70, above.z, new ItemStack(Items.DIRT));
		level.addFreshEntity(totem);
		level.addFreshEntity(dirt);
		helper.succeedWhen(() -> {
			helper.assertTrue(totem.isAlive() && totem.getY() > level.getMinY(), "totem not rescued (y " + totem.getY() + ")");
			helper.assertTrue(dirt.isRemoved(), "ordinary items still fall out of the world");
		});
	}

	// ---- Quiver

	/** Fire {@code shots} fully drawn bow shots straight up; return arrows used. */
	private static int arrowsUsed(GameTestHelper helper, boolean quiver, int shots) {
		ServerPlayer player = TestSupport.survivalPlayer(helper);
		if (quiver) {
			TestSupport.equip(player, ModItems.QUIVER_TOTEM);
		}
		player.snapTo(player.getX(), player.getY(), player.getZ(), 0.0F, -90.0F);
		ItemStack bow = new ItemStack(Items.BOW);
		player.setItemInHand(InteractionHand.MAIN_HAND, bow);
		for (int i = 0; i < 4; i++) {
			player.getInventory().add(new ItemStack(Items.ARROW, 64));
		}
		int before = player.getInventory().countItem(Items.ARROW);
		BowItem item = (BowItem) Items.BOW;
		for (int i = 0; i < shots; i++) {
			item.releaseUsing(bow, helper.getLevel(), player, item.getUseDuration(bow, player) - 20);
		}
		int used = before - player.getInventory().countItem(Items.ARROW);
		// Only this player's arrows: other tests nearby have arrows of their own in flight.
		for (Arrow arrow : helper.getLevel().getEntitiesOfClass(Arrow.class, helper.getBounds().inflate(64), a -> a.getOwner() == player)) {
			arrow.discard();
		}
		TestSupport.remove(player);
		return used;
	}

	@GameTest(maxTicks = 20)
	public void quiverSavesAboutAQuarterOfArrows(GameTestHelper helper) {
		helper.assertValueEqual(arrowsUsed(helper, false, 200), 200, "arrows used by 200 shots without a Quiver Totem");
		int used = arrowsUsed(helper, true, 200);
		// Expect 150; 120..175 is over four standard deviations either way.
		helper.assertTrue(used >= 120 && used <= 175, "arrows used by 200 shots with a Quiver Totem: " + used);
		helper.succeed();
	}

	// ---- Trader

	@GameTest(maxTicks = 20)
	public void traderCutsVillagerPrices(GameTestHelper helper) {
		TestSupport.floor(helper);
		Villager villager = helper.spawn(EntityTypes.VILLAGER, new Vec3(4.5, 1, 4.5));
		villager.setNoAi(true);
		MerchantOffers offers = new MerchantOffers();
		offers.add(new MerchantOffer(new ItemCost(Items.EMERALD, 20), new ItemStack(Items.DIAMOND), 12, 1, 0.05F));
		offers.add(new MerchantOffer(new ItemCost(Items.EMERALD, 1), new ItemStack(Items.BREAD), 12, 1, 0.05F));
		villager.setOffers(offers);

		ServerPlayer plain = TestSupport.survivalPlayer(helper);
		villager.mobInteract(plain, InteractionHand.MAIN_HAND);
		int plainPrice = villager.getOffers().get(0).getCostA().getCount();
		villager.setTradingPlayer(null);
		villager.getOffers().forEach(MerchantOffer::resetSpecialPriceDiff);
		TestSupport.remove(plain);

		ServerPlayer trader = TestSupport.survivalPlayer(helper);
		TestSupport.equip(trader, ModItems.TRADER_TOTEM);
		villager.mobInteract(trader, InteractionHand.MAIN_HAND);
		helper.assertValueEqual(plainPrice, 20, "diamond price without the totem");
		helper.assertValueEqual(villager.getOffers().get(0).getCostA().getCount(), 18, "diamond price with the Trader Totem");
		helper.assertValueEqual(villager.getOffers().get(1).getCostA().getCount(), 1, "1-emerald trades can't go below 1");
		TestSupport.remove(trader);
		helper.succeed();
	}

	// ---- Lantern

	@GameTest(maxTicks = 40)
	public void lanternNeverReplacesBlocks(GameTestHelper helper) {
		TestSupport.floor(helper);
		helper.setBlock(1, 1, 1, Blocks.COBWEB);
		helper.setBlock(1, 2, 1, Blocks.COBWEB);
		ServerPlayer player = TestSupport.survivalPlayer(helper);
		TestSupport.equip(player, ModItems.LANTERN_TOTEM);
		helper.runAfterDelay(3, () -> {
			helper.assertBlockPresent(Blocks.COBWEB, new BlockPos(1, 1, 1));
			helper.assertBlockPresent(Blocks.COBWEB, new BlockPos(1, 2, 1));
			TestSupport.remove(player);
			helper.succeed();
		});
	}

	@GameTest(maxTicks = 40)
	public void lanternUnderwaterLeavesTheWater(GameTestHelper helper) {
		TestSupport.floor(helper);
		for (int y = 1; y <= 3; y++) {
			helper.setBlock(1, y, 1, Fluids.WATER.getSource().createLegacyBlock());
		}
		ServerPlayer player = TestSupport.survivalPlayer(helper);
		TestSupport.equip(player, ModItems.LANTERN_TOTEM);
		helper.runAfterDelay(3, () -> {
			var state = helper.getBlockState(new BlockPos(1, 2, 1));
			helper.assertTrue(state.is(Blocks.LIGHT) && state.getValue(LightBlock.WATERLOGGED), "waterlogged light at head height, was " + state);
			TestSupport.unequipAll(player);
			helper.runAfterDelay(3, () -> {
				helper.assertBlockPresent(Blocks.WATER, new BlockPos(1, 2, 1));
				TestSupport.remove(player);
				helper.succeed();
			});
		});
	}

	// ---- Explosive arrows with griefing on

	@GameTest(environment = ARROW_GRIEFING, maxTicks = 60)
	public void griefingRuleLetsExplosiveArrowsBreakBlocks(GameTestHelper helper) {
		TestSupport.floor(helper);
		ServerPlayer player = TestSupport.survivalPlayer(helper);
		TestSupport.equip(player, ModItems.EXPLOSIVE_ARROW_TOTEM);
		Arrow arrow = new Arrow(helper.getLevel(), player, new ItemStack(Items.ARROW), new ItemStack(Items.CROSSBOW));
		Vec3 pos = helper.absoluteVec(new Vec3(5.5, 4.5, 5.5));
		arrow.setPos(pos.x, pos.y, pos.z);
		arrow.shoot(0, -1, 0, 1.5F, 0.0F);
		helper.getLevel().addFreshEntity(arrow);
		helper.succeedWhen(() -> {
			helper.assertTrue(helper.getBlockState(new BlockPos(5, 0, 5)).isAir(), "floor under the blast still there");
			TestSupport.remove(player);
		});
	}
}
