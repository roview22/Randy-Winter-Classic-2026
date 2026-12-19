package org.roview.randywinterclassic26.client.datagen;

import net.fabricmc.fabric.api.client.datagen.v1.provider.FabricModelProvider;
import net.fabricmc.fabric.api.datagen.v1.FabricPackOutput;
import net.minecraft.client.data.models.BlockModelGenerators;
import net.minecraft.client.data.models.ItemModelGenerators;
import net.minecraft.client.data.models.model.ModelTemplates;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.Items;

import org.roview.randywinterclassic26.item.ModItems;

public class ModModelProvider extends FabricModelProvider {
	public ModModelProvider(FabricPackOutput output) {
		super(output);
	}

	@Override
	public void generateBlockStateModels(BlockModelGenerators blockModelGenerators) {
	}

	@Override
	public void generateItemModels(ItemModelGenerators itemModelGenerators) {
		itemModelGenerators.generateFlatItem(ModItems.SHRIMP_TOTEM, ModelTemplates.FLAT_ITEM);
		// Phoenix Totem: the vanilla fire charge texture.
		itemModelGenerators.generateFlatItem(ModItems.PHOENIX_TOTEM, Items.FIRE_CHARGE, ModelTemplates.FLAT_ITEM);
		// Heartbeam Totem: a glowing red core (textures/item/heartbeam_totem.png).
		itemModelGenerators.generateFlatItem(ModItems.HEARTBEAM_TOTEM, ModelTemplates.FLAT_ITEM);
		// Projectile totems: snowball, spectral arrow, firework rocket.
		itemModelGenerators.generateFlatItem(ModItems.SNOWSTORM_TOTEM, Items.SNOWBALL, ModelTemplates.FLAT_ITEM);
		itemModelGenerators.generateFlatItem(ModItems.HOMING_TOTEM, Items.SPECTRAL_ARROW, ModelTemplates.FLAT_ITEM);
		itemModelGenerators.generateFlatItem(ModItems.EXPLOSIVE_ARROW_TOTEM, Items.FIREWORK_ROCKET, ModelTemplates.FLAT_ITEM);
		// Common totems: vanilla textures, except the magnet (textures/item/magnet_totem.png).
		itemModelGenerators.generateFlatItem(ModItems.QUIVER_TOTEM, Items.ARROW, ModelTemplates.FLAT_ITEM);
		itemModelGenerators.generateFlatItem(ModItems.MAGNET_TOTEM, ModelTemplates.FLAT_ITEM);
		itemModelGenerators.generateFlatItem(ModItems.NIGHT_EYE_TOTEM, Items.GOLDEN_CARROT, ModelTemplates.FLAT_ITEM);
		itemModelGenerators.generateFlatItem(ModItems.FEATHER_TOTEM, Items.FEATHER, ModelTemplates.FLAT_ITEM);
		itemModelGenerators.generateFlatItem(ModItems.GILL_TOTEM, Items.PUFFERFISH, ModelTemplates.FLAT_ITEM);
		itemModelGenerators.generateFlatItem(ModItems.HEARTH_TOTEM, Items.BREAD, ModelTemplates.FLAT_ITEM);
		itemModelGenerators.generateFlatItem(ModItems.LANTERN_TOTEM, Items.LANTERN, ModelTemplates.FLAT_ITEM);
		itemModelGenerators.generateFlatItem(ModItems.WISDOM_TOTEM, Items.EXPERIENCE_BOTTLE, ModelTemplates.FLAT_ITEM);
		itemModelGenerators.generateFlatItem(ModItems.ANGLER_TOTEM, Items.FISHING_ROD, ModelTemplates.FLAT_ITEM);
		itemModelGenerators.generateFlatItem(ModItems.HOMEWARD_TOTEM, Identifier.withDefaultNamespace("item/compass_16"), ModelTemplates.FLAT_ITEM);
		itemModelGenerators.generateFlatItem(ModItems.TRADER_TOTEM, Items.EMERALD, ModelTemplates.FLAT_ITEM);
		itemModelGenerators.generateFlatItem(ModItems.SPRINTER_TOTEM, Items.SUGAR, ModelTemplates.FLAT_ITEM);
		// Fragments: the Shrimp Totem art cut into four pieces (textures/item/shrimp_fragment_*.png).
		itemModelGenerators.generateFlatItem(ModItems.SHRIMP_FRAGMENT_HEAD, ModelTemplates.FLAT_ITEM);
		itemModelGenerators.generateFlatItem(ModItems.SHRIMP_FRAGMENT_SHELL, ModelTemplates.FLAT_ITEM);
		itemModelGenerators.generateFlatItem(ModItems.SHRIMP_FRAGMENT_LEGS, ModelTemplates.FLAT_ITEM);
		itemModelGenerators.generateFlatItem(ModItems.SHRIMP_FRAGMENT_TAIL, ModelTemplates.FLAT_ITEM);
		// Mining: stone, iron, netherite pickaxe.
		itemModelGenerators.generateFlatItem(ModItems.BASIC_MINING_TOTEM, Items.STONE_PICKAXE, ModelTemplates.FLAT_ITEM);
		itemModelGenerators.generateFlatItem(ModItems.MINING_TOTEM, Items.IRON_PICKAXE, ModelTemplates.FLAT_ITEM);
		itemModelGenerators.generateFlatItem(ModItems.SUPER_MINING_TOTEM, Items.NETHERITE_PICKAXE, ModelTemplates.FLAT_ITEM);
		// Luck: dandelion (wishes), lily of the valley, sunflower. Flower textures live under block/.
		itemModelGenerators.generateFlatItem(ModItems.BASIC_LUCK_TOTEM, Identifier.withDefaultNamespace("block/dandelion"), ModelTemplates.FLAT_ITEM);
		itemModelGenerators.generateFlatItem(ModItems.LUCK_TOTEM, Identifier.withDefaultNamespace("block/lily_of_the_valley"), ModelTemplates.FLAT_ITEM);
		itemModelGenerators.generateFlatItem(ModItems.SUPER_LUCK_TOTEM, Identifier.withDefaultNamespace("block/sunflower_front"), ModelTemplates.FLAT_ITEM);
		// Speed: lightning bolts in their rarity color (textures/item/*_speed_totem.png).
		itemModelGenerators.generateFlatItem(ModItems.BASIC_SPEED_TOTEM, ModelTemplates.FLAT_ITEM);
		itemModelGenerators.generateFlatItem(ModItems.SPEED_TOTEM, ModelTemplates.FLAT_ITEM);
		itemModelGenerators.generateFlatItem(ModItems.SUPER_SPEED_TOTEM, ModelTemplates.FLAT_ITEM);
		// Strength: iron, diamond, netherite sword.
		itemModelGenerators.generateFlatItem(ModItems.BASIC_STRENGTH_TOTEM, Items.IRON_SWORD, ModelTemplates.FLAT_ITEM);
		itemModelGenerators.generateFlatItem(ModItems.STRENGTH_TOTEM, Items.DIAMOND_SWORD, ModelTemplates.FLAT_ITEM);
		itemModelGenerators.generateFlatItem(ModItems.SUPER_STRENGTH_TOTEM, Items.NETHERITE_SWORD, ModelTemplates.FLAT_ITEM);
		// Resistance: iron, diamond, netherite chestplate.
		itemModelGenerators.generateFlatItem(ModItems.BASIC_RESISTANCE_TOTEM, Items.IRON_CHESTPLATE, ModelTemplates.FLAT_ITEM);
		itemModelGenerators.generateFlatItem(ModItems.RESISTANCE_TOTEM, Items.DIAMOND_CHESTPLATE, ModelTemplates.FLAT_ITEM);
		itemModelGenerators.generateFlatItem(ModItems.SUPER_RESISTANCE_TOTEM, Items.NETHERITE_CHESTPLATE, ModelTemplates.FLAT_ITEM);
		// Health: hearts (textures/item/*_health_totem.png).
		itemModelGenerators.generateFlatItem(ModItems.BASIC_HEALTH_TOTEM, ModelTemplates.FLAT_ITEM);
		itemModelGenerators.generateFlatItem(ModItems.HEALTH_TOTEM, ModelTemplates.FLAT_ITEM);
		itemModelGenerators.generateFlatItem(ModItems.SUPER_HEALTH_TOTEM, ModelTemplates.FLAT_ITEM);
		itemModelGenerators.generateFlatItem(ModItems.GROWTH_TOTEM, Items.BONE_MEAL, ModelTemplates.FLAT_ITEM);
	}
}
