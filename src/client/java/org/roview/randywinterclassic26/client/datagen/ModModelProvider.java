package org.roview.randywinterclassic26.client.datagen;

import net.fabricmc.fabric.api.client.datagen.v1.provider.FabricModelProvider;
import net.fabricmc.fabric.api.datagen.v1.FabricPackOutput;
import net.minecraft.client.data.models.BlockModelGenerators;
import net.minecraft.client.data.models.ItemModelGenerators;
import net.minecraft.client.data.models.model.ModelTemplates;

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
		// Every charm has its own 16x16 art: textures/item/<id>.png.
		itemModelGenerators.generateFlatItem(ModItems.MIMIC_CHARM, ModelTemplates.FLAT_ITEM);
		itemModelGenerators.generateFlatItem(ModItems.PROP_CHARM, ModelTemplates.FLAT_ITEM);
		itemModelGenerators.generateFlatItem(ModItems.NECROMANCER_CHARM, ModelTemplates.FLAT_ITEM);
		itemModelGenerators.generateFlatItem(ModItems.PORTAL_CHARM, ModelTemplates.FLAT_ITEM);
		itemModelGenerators.generateFlatItem(ModItems.HAT_CHARM, ModelTemplates.FLAT_ITEM);
		itemModelGenerators.generateFlatItem(ModItems.TOOTHBRUSH_CHARM, ModelTemplates.FLAT_ITEM);
		itemModelGenerators.generateFlatItem(ModItems.IRONCLAD_CHARM, ModelTemplates.FLAT_ITEM);
		itemModelGenerators.generateFlatItem(ModItems.WOLFPACK_CHARM, ModelTemplates.FLAT_ITEM);
		itemModelGenerators.generateFlatItem(ModItems.INVISIBILITY_CHARM, ModelTemplates.FLAT_ITEM);
		itemModelGenerators.generateFlatItem(ModItems.XRAY_CHARM, ModelTemplates.FLAT_ITEM);
		itemModelGenerators.generateFlatItem(ModItems.SHRIMP_CHARM, ModelTemplates.FLAT_ITEM);
		itemModelGenerators.generateFlatItem(ModItems.ICARUS_CHARM, ModelTemplates.FLAT_ITEM);
		itemModelGenerators.generateFlatItem(ModItems.PHOENIX_CHARM, ModelTemplates.FLAT_ITEM);
		itemModelGenerators.generateFlatItem(ModItems.HEARTBEAM_CHARM, ModelTemplates.FLAT_ITEM);
		itemModelGenerators.generateFlatItem(ModItems.BASIC_MAP_CHARM, ModelTemplates.FLAT_ITEM);
		itemModelGenerators.generateFlatItem(ModItems.SUPER_MAP_CHARM, ModelTemplates.FLAT_ITEM);
		itemModelGenerators.generateFlatItem(ModItems.SHROUD_CHARM, ModelTemplates.FLAT_ITEM);
		itemModelGenerators.generateFlatItem(ModItems.WINGS_CHARM, ModelTemplates.FLAT_ITEM);
		itemModelGenerators.generateFlatItem(ModItems.REMEMBRANCE_CHARM, ModelTemplates.FLAT_ITEM);
		itemModelGenerators.generateFlatItem(ModItems.ENDERMAN_CHARM, ModelTemplates.FLAT_ITEM);
		itemModelGenerators.generateFlatItem(ModItems.REACH_CHARM, ModelTemplates.FLAT_ITEM);
		itemModelGenerators.generateFlatItem(ModItems.TINY_CHARM, ModelTemplates.FLAT_ITEM);
		itemModelGenerators.generateFlatItem(ModItems.GIANT_CHARM, ModelTemplates.FLAT_ITEM);
		itemModelGenerators.generateFlatItem(ModItems.SATIETY_CHARM, ModelTemplates.FLAT_ITEM);
		itemModelGenerators.generateFlatItem(ModItems.TIDE_CHARM, ModelTemplates.FLAT_ITEM);
		itemModelGenerators.generateFlatItem(ModItems.INFINITY_CHARM, ModelTemplates.FLAT_ITEM);
		itemModelGenerators.generateFlatItem(ModItems.VEINMINER_CHARM, ModelTemplates.FLAT_ITEM);
		itemModelGenerators.generateFlatItem(ModItems.ENDER_CHEST_CHARM, ModelTemplates.FLAT_ITEM);
		itemModelGenerators.generateFlatItem(ModItems.BASIC_SATCHEL_CHARM, ModelTemplates.FLAT_ITEM);
		itemModelGenerators.generateFlatItem(ModItems.SUPER_SATCHEL_CHARM, ModelTemplates.FLAT_ITEM);
		itemModelGenerators.generateFlatItem(ModItems.KEEPSAKE_CHARM, ModelTemplates.FLAT_ITEM);
		itemModelGenerators.generateFlatItem(ModItems.DOUBLE_DOUBLE_JUMP_CHARM, ModelTemplates.FLAT_ITEM);
		itemModelGenerators.generateFlatItem(ModItems.SNOWSTORM_CHARM, ModelTemplates.FLAT_ITEM);
		itemModelGenerators.generateFlatItem(ModItems.HOMING_CHARM, ModelTemplates.FLAT_ITEM);
		itemModelGenerators.generateFlatItem(ModItems.EXPLOSIVE_ARROW_CHARM, ModelTemplates.FLAT_ITEM);
		itemModelGenerators.generateFlatItem(ModItems.QUIVER_CHARM, ModelTemplates.FLAT_ITEM);
		itemModelGenerators.generateFlatItem(ModItems.MAGNET_CHARM, ModelTemplates.FLAT_ITEM);
		itemModelGenerators.generateFlatItem(ModItems.NIGHT_EYE_CHARM, ModelTemplates.FLAT_ITEM);
		itemModelGenerators.generateFlatItem(ModItems.ZOOM_CHARM, ModelTemplates.FLAT_ITEM);
		itemModelGenerators.generateFlatItem(ModItems.FEATHER_CHARM, ModelTemplates.FLAT_ITEM);
		itemModelGenerators.generateFlatItem(ModItems.GILL_CHARM, ModelTemplates.FLAT_ITEM);
		itemModelGenerators.generateFlatItem(ModItems.HEARTH_CHARM, ModelTemplates.FLAT_ITEM);
		itemModelGenerators.generateFlatItem(ModItems.LANTERN_CHARM, ModelTemplates.FLAT_ITEM);
		itemModelGenerators.generateFlatItem(ModItems.WISDOM_CHARM, ModelTemplates.FLAT_ITEM);
		itemModelGenerators.generateFlatItem(ModItems.ANGLER_CHARM, ModelTemplates.FLAT_ITEM);
		itemModelGenerators.generateFlatItem(ModItems.SPRINTER_CHARM, ModelTemplates.FLAT_ITEM);
		// Fragments: the Shrimp Charm art cut into four pieces (textures/item/shrimp_fragment_*.png).
		itemModelGenerators.generateFlatItem(ModItems.SHRIMP_FRAGMENT_HEAD, ModelTemplates.FLAT_ITEM);
		itemModelGenerators.generateFlatItem(ModItems.SHRIMP_FRAGMENT_SHELL, ModelTemplates.FLAT_ITEM);
		itemModelGenerators.generateFlatItem(ModItems.SHRIMP_FRAGMENT_LEGS, ModelTemplates.FLAT_ITEM);
		itemModelGenerators.generateFlatItem(ModItems.SHRIMP_FRAGMENT_TAIL, ModelTemplates.FLAT_ITEM);
		itemModelGenerators.generateFlatItem(ModItems.ASHEN_SHRIMP_CHARM, ModelTemplates.FLAT_ITEM);
		itemModelGenerators.generateFlatItem(ModItems.ASHEN_SHRIMP_FRAGMENT_HEAD, ModelTemplates.FLAT_ITEM);
		itemModelGenerators.generateFlatItem(ModItems.ASHEN_SHRIMP_FRAGMENT_SHELL, ModelTemplates.FLAT_ITEM);
		itemModelGenerators.generateFlatItem(ModItems.ASHEN_SHRIMP_FRAGMENT_LEGS, ModelTemplates.FLAT_ITEM);
		itemModelGenerators.generateFlatItem(ModItems.ASHEN_SHRIMP_FRAGMENT_TAIL, ModelTemplates.FLAT_ITEM);
		itemModelGenerators.generateFlatItem(ModItems.BASIC_MINING_CHARM, ModelTemplates.FLAT_ITEM);
		itemModelGenerators.generateFlatItem(ModItems.SUPER_MINING_CHARM, ModelTemplates.FLAT_ITEM);
		itemModelGenerators.generateFlatItem(ModItems.BASIC_LUCK_CHARM, ModelTemplates.FLAT_ITEM);
		itemModelGenerators.generateFlatItem(ModItems.SUPER_LUCK_CHARM, ModelTemplates.FLAT_ITEM);
		itemModelGenerators.generateFlatItem(ModItems.RIVAL_CHARM, ModelTemplates.FLAT_ITEM);
		itemModelGenerators.generateFlatItem(ModItems.BASIC_STRENGTH_CHARM, ModelTemplates.FLAT_ITEM);
		itemModelGenerators.generateFlatItem(ModItems.SUPER_STRENGTH_CHARM, ModelTemplates.FLAT_ITEM);
		itemModelGenerators.generateFlatItem(ModItems.BASIC_RESISTANCE_CHARM, ModelTemplates.FLAT_ITEM);
		itemModelGenerators.generateFlatItem(ModItems.SUPER_RESISTANCE_CHARM, ModelTemplates.FLAT_ITEM);
		itemModelGenerators.generateFlatItem(ModItems.BASIC_HEALTH_CHARM, ModelTemplates.FLAT_ITEM);
		itemModelGenerators.generateFlatItem(ModItems.SUPER_HEALTH_CHARM, ModelTemplates.FLAT_ITEM);
		itemModelGenerators.generateFlatItem(ModItems.GROWTH_CHARM, ModelTemplates.FLAT_ITEM);
	}
}
