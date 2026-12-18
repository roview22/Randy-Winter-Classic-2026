package org.roview.randywinterclassic26.client.datagen;

import net.fabricmc.fabric.api.client.datagen.v1.provider.FabricModelProvider;
import net.fabricmc.fabric.api.datagen.v1.FabricPackOutput;
import net.minecraft.client.data.models.BlockModelGenerators;
import net.minecraft.client.data.models.ItemModelGenerators;
import net.minecraft.client.data.models.model.ModelTemplates;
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
		// Uses the vanilla stone pickaxe texture.
		itemModelGenerators.generateFlatItem(ModItems.MINING_TOTEM, Items.STONE_PICKAXE, ModelTemplates.FLAT_ITEM);
		// Uses the vanilla bone meal texture.
		itemModelGenerators.generateFlatItem(ModItems.GROWTH_TOTEM, Items.BONE_MEAL, ModelTemplates.FLAT_ITEM);
	}
}
