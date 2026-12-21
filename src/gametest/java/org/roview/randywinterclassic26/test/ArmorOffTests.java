package org.roview.randywinterclassic26.test;

import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.zombie.Zombie;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantments;

import org.roview.randywinterclassic26.charm.Charm;
import org.roview.randywinterclassic26.item.ModItems;

/** The Shrimp Charm switches a wearer's armor off: still worn, but no stats, no protection and no wear. */
public class ArmorOffTests {
	private static void dress(ServerPlayer player) {
		player.setItemSlot(EquipmentSlot.HEAD, new ItemStack(Items.NETHERITE_HELMET));
		player.setItemSlot(EquipmentSlot.CHEST, new ItemStack(Items.NETHERITE_CHESTPLATE));
		player.setItemSlot(EquipmentSlot.LEGS, new ItemStack(Items.NETHERITE_LEGGINGS));
		player.setItemSlot(EquipmentSlot.FEET, new ItemStack(Items.NETHERITE_BOOTS));
	}

	/** The test players aren't ticked by the server, so run the tick that notices changed equipment by hand. */
	private static void settle(ServerPlayer... players) {
		for (ServerPlayer player : players) {
			player.doTick();
			player.doTick();
		}
	}

	@GameTest(maxTicks = 80)
	public void armorStatsAreOffWhileTheShrimpCharmIsWornAndBackAfterwards(GameTestHelper helper) {
		ServerPlayer plain = TestSupport.survivalPlayer(helper);
		ServerPlayer naked = TestSupport.survivalPlayer(helper);
		ServerPlayer shrimp = TestSupport.survivalPlayer(helper);
		TestSupport.equip(naked, ModItems.SHRIMP_CHARM);
		TestSupport.equip(shrimp, ModItems.SHRIMP_CHARM);
		dress(plain);
		dress(shrimp);
		helper.runAfterDelay(10, () -> {
			settle(plain, naked, shrimp);
			double plainArmor = plain.getAttributeValue(Attributes.ARMOR);
			helper.assertTrue(plainArmor >= 20.0, "armor works without the charm (control): " + plainArmor);
			helper.assertValueEqual(shrimp.getAttributeValue(Attributes.ARMOR), naked.getAttributeValue(Attributes.ARMOR), "a dressed Viltrumite has a naked one's armor");
			helper.assertValueEqual(shrimp.getAttributeValue(Attributes.ARMOR_TOUGHNESS), naked.getAttributeValue(Attributes.ARMOR_TOUGHNESS), "and toughness");
			helper.assertTrue(shrimp.getItemBySlot(EquipmentSlot.CHEST).is(Items.NETHERITE_CHESTPLATE), "the armor is still worn");
			// Armor put on while the charm is worn does nothing either.
			shrimp.setItemSlot(EquipmentSlot.CHEST, new ItemStack(Items.DIAMOND_CHESTPLATE));
			helper.runAfterDelay(5, () -> {
				settle(shrimp, naked);
				helper.assertValueEqual(shrimp.getAttributeValue(Attributes.ARMOR), naked.getAttributeValue(Attributes.ARMOR), "new armor does nothing");
				Charm.unequip(shrimp, ModItems.SHRIMP_CHARM);
				helper.runAfterDelay(25, () -> {
					settle(shrimp);
					helper.assertTrue(shrimp.getAttributeValue(Attributes.ARMOR) >= 18.0, "armor works again once the charm is off: " + shrimp.getAttributeValue(Attributes.ARMOR));
					Charm.equip(shrimp, ModItems.SHRIMP_CHARM);
					helper.runAfterDelay(25, () -> {
						settle(shrimp);
						helper.assertValueEqual(shrimp.getAttributeValue(Attributes.ARMOR), naked.getAttributeValue(Attributes.ARMOR), "off again");
						TestSupport.remove(plain);
						TestSupport.remove(naked);
						TestSupport.remove(shrimp);
						helper.succeed();
					});
				});
			});
		});
	}

	@GameTest(maxTicks = 60)
	public void armorStaysOffAfterARelog(GameTestHelper helper) {
		ServerPlayer shrimp = TestSupport.survivalPlayer(helper);
		ServerPlayer naked = TestSupport.survivalPlayer(helper);
		TestSupport.equip(naked, ModItems.SHRIMP_CHARM);
		TestSupport.equip(shrimp, ModItems.SHRIMP_CHARM);
		dress(shrimp);
		helper.runAfterDelay(10, () -> {
			ServerPlayer again = TestSupport.rejoin(helper, shrimp);
			helper.runAfterDelay(15, () -> {
				settle(again, naked);
				helper.assertTrue(again.getItemBySlot(EquipmentSlot.HEAD).is(Items.NETHERITE_HELMET), "still dressed");
				helper.assertValueEqual(again.getAttributeValue(Attributes.ARMOR), naked.getAttributeValue(Attributes.ARMOR), "armor off after a relog");
				TestSupport.remove(again);
				TestSupport.remove(naked);
				helper.succeed();
			});
		});
	}

	@GameTest
	public void armorEnchantmentsDoNothingForAViltrumite(GameTestHelper helper) {
		ServerPlayer plain = TestSupport.survivalPlayer(helper);
		ServerPlayer shrimp = TestSupport.survivalPlayer(helper);
		TestSupport.equip(shrimp, ModItems.SHRIMP_CHARM);
		var protection = helper.getLevel().registryAccess().lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(Enchantments.PROTECTION);
		for (ServerPlayer player : new ServerPlayer[] {plain, shrimp}) {
			ItemStack helmet = new ItemStack(Items.IRON_HELMET);
			helmet.enchant(protection, 4);
			player.setItemSlot(EquipmentSlot.HEAD, helmet);
		}
		var source = helper.getLevel().damageSources().generic();
		float control = net.minecraft.world.item.enchantment.EnchantmentHelper.getDamageProtection(helper.getLevel(), plain, source);
		helper.assertTrue(control > 0.0F, "Protection works without the charm (control): " + control);
		helper.assertValueEqual(net.minecraft.world.item.enchantment.EnchantmentHelper.getDamageProtection(helper.getLevel(), shrimp, source), 0.0F,
				"Protection does nothing for a Viltrumite");
		TestSupport.remove(plain);
		TestSupport.remove(shrimp);
		helper.succeed();
	}

	@GameTest(maxTicks = 100)
	public void armorTakesNoWearForAViltrumite(GameTestHelper helper) {
		ServerPlayer plain = TestSupport.survivalPlayer(helper);
		ServerPlayer shrimp = TestSupport.survivalPlayer(helper);
		TestSupport.equip(shrimp, ModItems.SHRIMP_CHARM);
		dress(plain);
		dress(shrimp);
		Zombie zombie = helper.spawn(EntityTypes.ZOMBIE, 1, 1, 1);
		zombie.setNoAi(true);
		for (ServerPlayer player : new ServerPlayer[] {plain, shrimp}) {
			((net.minecraft.world.entity.LivingEntity) player).hurtArmor(helper.getLevel().damageSources().mobAttack(zombie), 20.0F);
		}
		int plainWear = plain.getItemBySlot(EquipmentSlot.CHEST).getDamageValue();
		helper.assertTrue(plainWear > 0, "armor wears down without the charm (control): " + plainWear);
		helper.assertValueEqual(shrimp.getItemBySlot(EquipmentSlot.CHEST).getDamageValue(), 0, "no wear for a Viltrumite");
		zombie.discard();
		TestSupport.remove(plain);
		TestSupport.remove(shrimp);
		helper.succeed();
	}
}
