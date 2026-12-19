package org.roview.randywinterclassic26.item;

import java.util.List;
import java.util.function.Function;

import net.fabricmc.fabric.api.creativetab.v1.CreativeModeTabEvents;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.EquipmentSlotGroup;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.component.ItemAttributeModifiers;

import org.roview.randywinterclassic26.RandyWinterClassic26;
import org.roview.randywinterclassic26.emblem.EmblemItem;
import org.roview.randywinterclassic26.emblem.EmblemRarity;

public final class ModItems {
	/**
	 * Mythic emblem. Worn in the emblem slot, it turns the player into a Viltrumite: the stats below,
	 * plus flight (ViltrumitePower / ViltrumiteFlight).
	 */
	public static final ResourceKey<Item> SHRIMP_TOTEM_KEY = key("shrimp_totem");
	public static final Item SHRIMP_TOTEM = register(SHRIMP_TOTEM_KEY,
			properties -> new EmblemItem(properties, EmblemRarity.MYTHIC, viltrumiteAttributes(),
					List.of("tooltip.randywinterclassic26.perk.flight", "tooltip.randywinterclassic26.perk.flight.hint")),
			new Item.Properties());

	/** Epic emblem: fast mining of any block, with Silk Touch (MiningPower). */
	public static final ResourceKey<Item> MINING_TOTEM_KEY = key("mining_totem");
	public static final Item MINING_TOTEM = register(MINING_TOTEM_KEY,
			properties -> new EmblemItem(properties, EmblemRarity.EPIC, ItemAttributeModifiers.EMPTY,
					List.of("tooltip.randywinterclassic26.perk.mining", "tooltip.randywinterclassic26.perk.silk_touch")),
			new Item.Properties());

	/** Legendary emblem: insta-mines every block, with Silk Touch (MiningPower). */
	public static final ResourceKey<Item> SUPER_MINING_TOTEM_KEY = key("super_mining_totem");
	public static final Item SUPER_MINING_TOTEM = register(SUPER_MINING_TOTEM_KEY,
			properties -> new EmblemItem(properties, EmblemRarity.LEGENDARY, ItemAttributeModifiers.EMPTY,
					List.of("tooltip.randywinterclassic26.perk.insta_mine", "tooltip.randywinterclassic26.perk.silk_touch")),
			new Item.Properties());

	/** Uncommon emblem: right-click with an empty hand for infinite bone meal (GrowthPower). */
	public static final ResourceKey<Item> GROWTH_TOTEM_KEY = key("growth_totem");
	public static final Item GROWTH_TOTEM = register(GROWTH_TOTEM_KEY,
			properties -> new EmblemItem(properties, EmblemRarity.UNCOMMON, ItemAttributeModifiers.EMPTY,
					List.of("tooltip.randywinterclassic26.perk.growth", "tooltip.randywinterclassic26.perk.growth.hint")),
			new Item.Properties());

	/** Epic emblem: Fortune X on blocks, Looting X on mobs, plus luck (LuckPower). */
	public static final ResourceKey<Item> LUCK_TOTEM_KEY = key("luck_totem");
	public static final Item LUCK_TOTEM = register(LUCK_TOTEM_KEY,
			properties -> new EmblemItem(properties, EmblemRarity.EPIC,
					ItemAttributeModifiers.builder()
							.add(Attributes.LUCK, new AttributeModifier(RandyWinterClassic26.id("luck_totem_luck"), 3.0, AttributeModifier.Operation.ADD_VALUE),
									EquipmentSlotGroup.ANY)
							.build(),
					List.of("tooltip.randywinterclassic26.perk.fortune", "tooltip.randywinterclassic26.perk.looting", "tooltip.randywinterclassic26.perk.fortune.hint")),
			new Item.Properties());

	/** Legendary emblem: Fortune XX on blocks, Looting XX on mobs, plus more luck (LuckPower). */
	public static final ResourceKey<Item> SUPER_LUCK_TOTEM_KEY = key("super_luck_totem");
	public static final Item SUPER_LUCK_TOTEM = register(SUPER_LUCK_TOTEM_KEY,
			properties -> new EmblemItem(properties, EmblemRarity.LEGENDARY,
					ItemAttributeModifiers.builder()
							.add(Attributes.LUCK, new AttributeModifier(RandyWinterClassic26.id("super_luck_totem_luck"), 6.0, AttributeModifier.Operation.ADD_VALUE),
									EquipmentSlotGroup.ANY)
							.build(),
					List.of("tooltip.randywinterclassic26.perk.super_fortune", "tooltip.randywinterclassic26.perk.super_looting", "tooltip.randywinterclassic26.perk.fortune.hint")),
			new Item.Properties());

	// Speedster charms: one per rarity, each crafted from the one before.
	public static final Item SWIFT_CHARM = charm("swift_charm", EmblemRarity.COMMON, 0.2, 0.0, 0.0, 0.0, 0.0,
			List.of());
	public static final Item FLEETFOOT_CHARM = charm("fleetfoot_charm", EmblemRarity.UNCOMMON, 0.4, 0.5, 0.0, 0.0, 2.0,
			List.of());
	public static final Item TEMPEST_CHARM = charm("tempest_charm", EmblemRarity.RARE, 0.7, 0.5, 0.25, 0.0, 3.0,
			List.of("tooltip.randywinterclassic26.perk.water_run", "tooltip.randywinterclassic26.perk.trail", "tooltip.randywinterclassic26.perk.fluid_run.hint"));
	public static final Item THUNDERSTRIDE_CHARM = charm("thunderstride_charm", EmblemRarity.EPIC, 1.0, 1.0, 0.5, 1.0, 5.0,
			List.of("tooltip.randywinterclassic26.perk.water_run", "tooltip.randywinterclassic26.perk.trail", "tooltip.randywinterclassic26.perk.fluid_run.hint"));
	public static final Item LIGHTSPEED_CHARM = charm("lightspeed_charm", EmblemRarity.LEGENDARY, 1.6, 1.0, 1.0, 1.0, 8.0,
			List.of("tooltip.randywinterclassic26.perk.lava_run", "tooltip.randywinterclassic26.perk.trail", "tooltip.randywinterclassic26.perk.fluid_run.hint"));

	private ModItems() {
	}

	private static ItemAttributeModifiers viltrumiteAttributes() {
		// The slot group is ignored: emblem bonuses only apply while worn in the emblem slot.
		EquipmentSlotGroup slot = EquipmentSlotGroup.ANY;
		return ItemAttributeModifiers.builder()
				// Super strength
				.add(Attributes.ATTACK_DAMAGE, modifier("strength", 8.0, AttributeModifier.Operation.ADD_VALUE), slot)
				.add(Attributes.ATTACK_KNOCKBACK, modifier("knockback", 2.0, AttributeModifier.Operation.ADD_VALUE), slot)
				.add(Attributes.BLOCK_BREAK_SPEED, modifier("mining", 1.0, AttributeModifier.Operation.ADD_MULTIPLIED_BASE), slot)
				// Near-invulnerable body
				.add(Attributes.MAX_HEALTH, modifier("health", 20.0, AttributeModifier.Operation.ADD_VALUE), slot)
				.add(Attributes.ARMOR, modifier("armor", 10.0, AttributeModifier.Operation.ADD_VALUE), slot)
				.add(Attributes.ARMOR_TOUGHNESS, modifier("toughness", 6.0, AttributeModifier.Operation.ADD_VALUE), slot)
				.add(Attributes.KNOCKBACK_RESISTANCE, modifier("knockback_resistance", 0.8, AttributeModifier.Operation.ADD_VALUE), slot)
				.add(Attributes.FALL_DAMAGE_MULTIPLIER, modifier("no_fall_damage", -1.0, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL), slot)
				// Super speed
				.add(Attributes.MOVEMENT_SPEED, modifier("speed", 0.5, AttributeModifier.Operation.ADD_MULTIPLIED_BASE), slot)
				.add(Attributes.STEP_HEIGHT, modifier("step", 0.5, AttributeModifier.Operation.ADD_VALUE), slot)
				.add(Attributes.OXYGEN_BONUS, modifier("lungs", 3.0, AttributeModifier.Operation.ADD_VALUE), slot)
				.build();
	}

	/**
	 * A speedster charm. speed and attackSpeed are fractions of the base value; efficiency 1 ignores soul sand and
	 * other slowing blocks; safeFall is extra blocks you can fall without damage.
	 */
	private static Item charm(String name, EmblemRarity rarity, double speed, double step, double attackSpeed,
			double efficiency, double safeFall, List<String> perks) {
		EquipmentSlotGroup slot = EquipmentSlotGroup.ANY;
		ItemAttributeModifiers.Builder attributes = ItemAttributeModifiers.builder()
				.add(Attributes.MOVEMENT_SPEED, new AttributeModifier(RandyWinterClassic26.id(name + "_speed"), speed, AttributeModifier.Operation.ADD_MULTIPLIED_BASE), slot);
		if (step > 0) {
			attributes.add(Attributes.STEP_HEIGHT, new AttributeModifier(RandyWinterClassic26.id(name + "_step"), step, AttributeModifier.Operation.ADD_VALUE), slot);
		}
		if (attackSpeed > 0) {
			attributes.add(Attributes.ATTACK_SPEED, new AttributeModifier(RandyWinterClassic26.id(name + "_attack_speed"), attackSpeed, AttributeModifier.Operation.ADD_MULTIPLIED_BASE), slot);
		}
		if (efficiency > 0) {
			attributes.add(Attributes.MOVEMENT_EFFICIENCY, new AttributeModifier(RandyWinterClassic26.id(name + "_efficiency"), efficiency, AttributeModifier.Operation.ADD_VALUE), slot);
		}
		if (safeFall > 0) {
			attributes.add(Attributes.SAFE_FALL_DISTANCE, new AttributeModifier(RandyWinterClassic26.id(name + "_safe_fall"), safeFall, AttributeModifier.Operation.ADD_VALUE), slot);
		}
		ItemAttributeModifiers built = attributes.build();
		return register(key(name), properties -> new EmblemItem(properties, rarity, built, perks), new Item.Properties());
	}

	private static AttributeModifier modifier(String name, double amount, AttributeModifier.Operation operation) {
		return new AttributeModifier(RandyWinterClassic26.id("shrimp_totem_" + name), amount, operation);
	}

	private static ResourceKey<Item> key(String name) {
		return ResourceKey.create(Registries.ITEM, RandyWinterClassic26.id(name));
	}

	private static Item register(ResourceKey<Item> key, Function<Item.Properties, Item> factory, Item.Properties properties) {
		return Registry.register(BuiltInRegistries.ITEM, key, factory.apply(properties.setId(key)));
	}

	public static void init() {
		CreativeModeTabEvents.modifyOutputEvent(CreativeModeTabs.COMBAT).register(output -> {
			output.accept(SHRIMP_TOTEM);
			output.accept(MINING_TOTEM);
			output.accept(SUPER_MINING_TOTEM);
			output.accept(GROWTH_TOTEM);
			output.accept(LUCK_TOTEM);
			output.accept(SUPER_LUCK_TOTEM);
			output.accept(SWIFT_CHARM);
			output.accept(FLEETFOOT_CHARM);
			output.accept(TEMPEST_CHARM);
			output.accept(THUNDERSTRIDE_CHARM);
			output.accept(LIGHTSPEED_CHARM);
		});
	}
}
