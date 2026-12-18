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
		});
	}
}
