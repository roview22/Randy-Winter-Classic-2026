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
		itemModelGenerators.generateFlatItem(ModItems.SHRIMP_CHARM, ModelTemplates.FLAT_ITEM);
		itemModelGenerators.generateFlatItem(ModItems.ICARUS_CHARM, ModelTemplates.FLAT_ITEM);
		// Phoenix Charm: the vanilla fire charge texture.
		itemModelGenerators.generateFlatItem(ModItems.PHOENIX_CHARM, Items.FIRE_CHARGE, ModelTemplates.FLAT_ITEM);
		// Heartbeam Charm: a glowing red core (textures/item/heartbeam_charm.png).
		itemModelGenerators.generateFlatItem(ModItems.HEARTBEAM_CHARM, ModelTemplates.FLAT_ITEM);
		// Projectile charms: snowball, spectral arrow, firework rocket.
		itemModelGenerators.generateFlatItem(ModItems.BASIC_MAP_CHARM, Items.MAP, ModelTemplates.FLAT_ITEM);
		itemModelGenerators.generateFlatItem(ModItems.MAP_CHARM, Items.FILLED_MAP, ModelTemplates.FLAT_ITEM);
		itemModelGenerators.generateFlatItem(ModItems.SUPER_MAP_CHARM, Items.SPYGLASS, ModelTemplates.FLAT_ITEM);
		itemModelGenerators.generateFlatItem(ModItems.SHROUD_CHARM, Items.INK_SAC, ModelTemplates.FLAT_ITEM);
		itemModelGenerators.generateFlatItem(ModItems.WINGS_CHARM, Items.PHANTOM_MEMBRANE, ModelTemplates.FLAT_ITEM);
		itemModelGenerators.generateFlatItem(ModItems.REMEMBRANCE_CHARM, Items.BONE, ModelTemplates.FLAT_ITEM);
		itemModelGenerators.generateFlatItem(ModItems.ENDERMAN_CHARM, Items.ENDER_PEARL, ModelTemplates.FLAT_ITEM);
		itemModelGenerators.generateFlatItem(ModItems.REACH_CHARM, Items.STICK, ModelTemplates.FLAT_ITEM);
		itemModelGenerators.generateFlatItem(ModItems.TINY_CHARM, Items.RABBIT_HIDE, ModelTemplates.FLAT_ITEM);
		itemModelGenerators.generateFlatItem(ModItems.GIANT_CHARM, Items.SLIME_BALL, ModelTemplates.FLAT_ITEM);
		itemModelGenerators.generateFlatItem(ModItems.SATIETY_CHARM, Items.BREAD, ModelTemplates.FLAT_ITEM);
		itemModelGenerators.generateFlatItem(ModItems.TIDE_CHARM, Items.PRISMARINE_CRYSTALS, ModelTemplates.FLAT_ITEM);
		itemModelGenerators.generateFlatItem(ModItems.INFINITY_CHARM, Items.ENCHANTED_BOOK, ModelTemplates.FLAT_ITEM);
		itemModelGenerators.generateFlatItem(ModItems.VEINMINER_CHARM, Items.IRON_AXE, ModelTemplates.FLAT_ITEM);
		itemModelGenerators.generateFlatItem(ModItems.ENDER_CHEST_CHARM, Items.CHORUS_FRUIT, ModelTemplates.FLAT_ITEM);
		itemModelGenerators.generateFlatItem(ModItems.BASIC_SATCHEL_CHARM, Items.LEATHER, ModelTemplates.FLAT_ITEM);
		itemModelGenerators.generateFlatItem(ModItems.SATCHEL_CHARM, Items.SADDLE, ModelTemplates.FLAT_ITEM);
		itemModelGenerators.generateFlatItem(ModItems.SUPER_SATCHEL_CHARM, Items.SHULKER_SHELL, ModelTemplates.FLAT_ITEM);
		itemModelGenerators.generateFlatItem(ModItems.KEEPSAKE_CHARM, Items.BUNDLE, ModelTemplates.FLAT_ITEM);
		itemModelGenerators.generateFlatItem(ModItems.DOUBLE_DOUBLE_JUMP_CHARM, Items.WIND_CHARGE, ModelTemplates.FLAT_ITEM);
		itemModelGenerators.generateFlatItem(ModItems.SNOWSTORM_CHARM, Items.SNOWBALL, ModelTemplates.FLAT_ITEM);
		itemModelGenerators.generateFlatItem(ModItems.HOMING_CHARM, Items.SPECTRAL_ARROW, ModelTemplates.FLAT_ITEM);
		itemModelGenerators.generateFlatItem(ModItems.EXPLOSIVE_ARROW_CHARM, Items.FIREWORK_ROCKET, ModelTemplates.FLAT_ITEM);
		// Common charms: vanilla textures, except the magnet (textures/item/magnet_charm.png).
		itemModelGenerators.generateFlatItem(ModItems.QUIVER_CHARM, Items.ARROW, ModelTemplates.FLAT_ITEM);
		itemModelGenerators.generateFlatItem(ModItems.MAGNET_CHARM, ModelTemplates.FLAT_ITEM);
		itemModelGenerators.generateFlatItem(ModItems.NIGHT_EYE_CHARM, Items.GOLDEN_CARROT, ModelTemplates.FLAT_ITEM);
		itemModelGenerators.generateFlatItem(ModItems.ZOOM_CHARM, Items.ENDER_EYE, ModelTemplates.FLAT_ITEM);
		itemModelGenerators.generateFlatItem(ModItems.FEATHER_CHARM, Items.FEATHER, ModelTemplates.FLAT_ITEM);
		itemModelGenerators.generateFlatItem(ModItems.GILL_CHARM, Items.PUFFERFISH, ModelTemplates.FLAT_ITEM);
		itemModelGenerators.generateFlatItem(ModItems.HEARTH_CHARM, Items.BREAD, ModelTemplates.FLAT_ITEM);
		itemModelGenerators.generateFlatItem(ModItems.LANTERN_CHARM, Items.LANTERN, ModelTemplates.FLAT_ITEM);
		itemModelGenerators.generateFlatItem(ModItems.WISDOM_CHARM, Items.EXPERIENCE_BOTTLE, ModelTemplates.FLAT_ITEM);
		itemModelGenerators.generateFlatItem(ModItems.ANGLER_CHARM, Items.FISHING_ROD, ModelTemplates.FLAT_ITEM);
		itemModelGenerators.generateFlatItem(ModItems.SPRINTER_CHARM, Items.SUGAR, ModelTemplates.FLAT_ITEM);
		// Fragments: the Shrimp Charm art cut into four pieces (textures/item/shrimp_fragment_*.png).
		itemModelGenerators.generateFlatItem(ModItems.SHRIMP_FRAGMENT_HEAD, ModelTemplates.FLAT_ITEM);
		itemModelGenerators.generateFlatItem(ModItems.SHRIMP_FRAGMENT_SHELL, ModelTemplates.FLAT_ITEM);
		itemModelGenerators.generateFlatItem(ModItems.SHRIMP_FRAGMENT_LEGS, ModelTemplates.FLAT_ITEM);
		itemModelGenerators.generateFlatItem(ModItems.SHRIMP_FRAGMENT_TAIL, ModelTemplates.FLAT_ITEM);
		// Mining: stone, iron, netherite pickaxe.
		itemModelGenerators.generateFlatItem(ModItems.BASIC_MINING_CHARM, Items.STONE_PICKAXE, ModelTemplates.FLAT_ITEM);
		itemModelGenerators.generateFlatItem(ModItems.MINING_CHARM, Items.IRON_PICKAXE, ModelTemplates.FLAT_ITEM);
		itemModelGenerators.generateFlatItem(ModItems.SUPER_MINING_CHARM, Items.NETHERITE_PICKAXE, ModelTemplates.FLAT_ITEM);
		// Luck: dandelion (wishes), lily of the valley, sunflower. Flower textures live under block/.
		itemModelGenerators.generateFlatItem(ModItems.BASIC_LUCK_CHARM, Identifier.withDefaultNamespace("block/dandelion"), ModelTemplates.FLAT_ITEM);
		itemModelGenerators.generateFlatItem(ModItems.LUCK_CHARM, Identifier.withDefaultNamespace("block/lily_of_the_valley"), ModelTemplates.FLAT_ITEM);
		itemModelGenerators.generateFlatItem(ModItems.SUPER_LUCK_CHARM, Identifier.withDefaultNamespace("block/sunflower_front"), ModelTemplates.FLAT_ITEM);
		itemModelGenerators.generateFlatItem(ModItems.RIVAL_CHARM, ModelTemplates.FLAT_ITEM);
		// Strength: iron, diamond, netherite sword.
		itemModelGenerators.generateFlatItem(ModItems.BASIC_STRENGTH_CHARM, Items.IRON_SWORD, ModelTemplates.FLAT_ITEM);
		itemModelGenerators.generateFlatItem(ModItems.STRENGTH_CHARM, Items.DIAMOND_SWORD, ModelTemplates.FLAT_ITEM);
		itemModelGenerators.generateFlatItem(ModItems.SUPER_STRENGTH_CHARM, Items.NETHERITE_SWORD, ModelTemplates.FLAT_ITEM);
		// Resistance: iron, diamond, netherite chestplate.
		itemModelGenerators.generateFlatItem(ModItems.BASIC_RESISTANCE_CHARM, Items.IRON_CHESTPLATE, ModelTemplates.FLAT_ITEM);
		itemModelGenerators.generateFlatItem(ModItems.RESISTANCE_CHARM, Items.DIAMOND_CHESTPLATE, ModelTemplates.FLAT_ITEM);
		itemModelGenerators.generateFlatItem(ModItems.SUPER_RESISTANCE_CHARM, Items.NETHERITE_CHESTPLATE, ModelTemplates.FLAT_ITEM);
		// Health: hearts (textures/item/*_health_charm.png).
		itemModelGenerators.generateFlatItem(ModItems.BASIC_HEALTH_CHARM, ModelTemplates.FLAT_ITEM);
		itemModelGenerators.generateFlatItem(ModItems.HEALTH_CHARM, ModelTemplates.FLAT_ITEM);
		itemModelGenerators.generateFlatItem(ModItems.SUPER_HEALTH_CHARM, ModelTemplates.FLAT_ITEM);
		itemModelGenerators.generateFlatItem(ModItems.GROWTH_CHARM, Items.BONE_MEAL, ModelTemplates.FLAT_ITEM);
	}
}
