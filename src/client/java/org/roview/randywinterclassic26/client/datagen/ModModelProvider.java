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
		// Uses the vanilla iron pickaxe texture.
		itemModelGenerators.generateFlatItem(ModItems.MINING_TOTEM, Items.IRON_PICKAXE, ModelTemplates.FLAT_ITEM);
		// Uses the vanilla netherite pickaxe texture.
		itemModelGenerators.generateFlatItem(ModItems.SUPER_MINING_TOTEM, Items.NETHERITE_PICKAXE, ModelTemplates.FLAT_ITEM);
		// Uses the vanilla bone meal texture.
		itemModelGenerators.generateFlatItem(ModItems.GROWTH_TOTEM, Items.BONE_MEAL, ModelTemplates.FLAT_ITEM);
		// Lily of the valley: a traditional good-luck charm. Its vanilla texture lives under block/.
		itemModelGenerators.generateFlatItem(ModItems.LUCK_TOTEM, Identifier.withDefaultNamespace("block/lily_of_the_valley"), ModelTemplates.FLAT_ITEM);
		// Speedster charms: lightning bolts in their rarity color (textures/item/*_charm.png).
		itemModelGenerators.generateFlatItem(ModItems.SWIFT_CHARM, ModelTemplates.FLAT_ITEM);
		itemModelGenerators.generateFlatItem(ModItems.FLEETFOOT_CHARM, ModelTemplates.FLAT_ITEM);
		itemModelGenerators.generateFlatItem(ModItems.TEMPEST_CHARM, ModelTemplates.FLAT_ITEM);
		itemModelGenerators.generateFlatItem(ModItems.THUNDERSTRIDE_CHARM, ModelTemplates.FLAT_ITEM);
		itemModelGenerators.generateFlatItem(ModItems.LIGHTSPEED_CHARM, ModelTemplates.FLAT_ITEM);
		// Sunflower: a symbol of good fortune. Its vanilla item texture is block/sunflower_front.
		itemModelGenerators.generateFlatItem(ModItems.SUPER_LUCK_TOTEM, Identifier.withDefaultNamespace("block/sunflower_front"), ModelTemplates.FLAT_ITEM);
	}
}
