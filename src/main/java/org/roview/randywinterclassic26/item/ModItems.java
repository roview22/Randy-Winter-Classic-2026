package org.roview.randywinterclassic26.item;

import java.util.List;
import java.util.function.Function;

import net.fabricmc.fabric.api.creativetab.v1.CreativeModeTabEvents;
import net.minecraft.ChatFormatting;
import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.EquipmentSlotGroup;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.component.ItemAttributeModifiers;
import net.minecraft.world.item.component.ItemLore;

import org.roview.randywinterclassic26.RandyWinterClassic26;

public final class ModItems {
	/**
	 * Holding this in either hand turns the player into a Viltrumite.
	 * Passive stats come from the attribute modifiers below (HAND slot group = main or off hand);
	 * flight is handled by {@link org.roview.randywinterclassic26.power.ViltrumitePower}.
	 */
	public static final ResourceKey<Item> PINK_SHRIMP_KEY = key("pink_shrimp");
	public static final Item PINK_SHRIMP = register(PINK_SHRIMP_KEY, Item::new, new Item.Properties()
			.stacksTo(1)
			.rarity(Rarity.EPIC)
			.fireResistant()
			.attributes(viltrumiteAttributes())
			.component(DataComponents.LORE, new ItemLore(List.of(
					Component.translatable("item.randywinterclassic26.pink_shrimp.lore").withStyle(ChatFormatting.GRAY),
					Component.translatable("item.randywinterclassic26.pink_shrimp.lore_flight").withStyle(ChatFormatting.LIGHT_PURPLE),
					Component.translatable("item.randywinterclassic26.pink_shrimp.lore_controls").withStyle(ChatFormatting.DARK_GRAY)))));

	private ModItems() {
	}

	private static ItemAttributeModifiers viltrumiteAttributes() {
		EquipmentSlotGroup hand = EquipmentSlotGroup.HAND;
		return ItemAttributeModifiers.builder()
				// Super strength
				.add(Attributes.ATTACK_DAMAGE, modifier("strength", 8.0, AttributeModifier.Operation.ADD_VALUE), hand)
				.add(Attributes.ATTACK_KNOCKBACK, modifier("knockback", 2.0, AttributeModifier.Operation.ADD_VALUE), hand)
				.add(Attributes.BLOCK_BREAK_SPEED, modifier("mining", 1.0, AttributeModifier.Operation.ADD_MULTIPLIED_BASE), hand)
				// Near-invulnerable body
				.add(Attributes.MAX_HEALTH, modifier("health", 20.0, AttributeModifier.Operation.ADD_VALUE), hand)
				.add(Attributes.ARMOR, modifier("armor", 10.0, AttributeModifier.Operation.ADD_VALUE), hand)
				.add(Attributes.ARMOR_TOUGHNESS, modifier("toughness", 6.0, AttributeModifier.Operation.ADD_VALUE), hand)
				.add(Attributes.KNOCKBACK_RESISTANCE, modifier("knockback_resistance", 0.8, AttributeModifier.Operation.ADD_VALUE), hand)
				.add(Attributes.FALL_DAMAGE_MULTIPLIER, modifier("no_fall_damage", -1.0, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL), hand)
				// Super speed
				.add(Attributes.MOVEMENT_SPEED, modifier("speed", 0.5, AttributeModifier.Operation.ADD_MULTIPLIED_BASE), hand)
				.add(Attributes.STEP_HEIGHT, modifier("step", 0.5, AttributeModifier.Operation.ADD_VALUE), hand)
				.add(Attributes.OXYGEN_BONUS, modifier("lungs", 3.0, AttributeModifier.Operation.ADD_VALUE), hand)
				.build();
	}

	private static AttributeModifier modifier(String name, double amount, AttributeModifier.Operation operation) {
		return new AttributeModifier(RandyWinterClassic26.id("pink_shrimp_" + name), amount, operation);
	}

	private static ResourceKey<Item> key(String name) {
		return ResourceKey.create(Registries.ITEM, RandyWinterClassic26.id(name));
	}

	private static Item register(ResourceKey<Item> key, Function<Item.Properties, Item> factory, Item.Properties properties) {
		return Registry.register(BuiltInRegistries.ITEM, key, factory.apply(properties.setId(key)));
	}

	public static void init() {
		CreativeModeTabEvents.modifyOutputEvent(CreativeModeTabs.COMBAT).register(output -> output.accept(PINK_SHRIMP));
	}
}
