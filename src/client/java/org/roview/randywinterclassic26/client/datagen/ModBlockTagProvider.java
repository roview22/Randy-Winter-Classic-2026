package org.roview.randywinterclassic26.client.datagen;

import java.util.concurrent.CompletableFuture;

import net.fabricmc.fabric.api.datagen.v1.FabricPackOutput;
import net.fabricmc.fabric.api.datagen.v1.provider.FabricTagsProvider;
import net.minecraft.core.HolderLookup;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.block.Blocks;

import org.roview.randywinterclassic26.power.ViltrumiteFlight;

/** What a Viltrumite can smash: natural terrain. Player building blocks and obsidian are deliberately left out. */
public class ModBlockTagProvider extends FabricTagsProvider.BlockTagsProvider {
	public ModBlockTagProvider(FabricPackOutput output, CompletableFuture<HolderLookup.Provider> registries) {
		super(output, registries);
	}

	@Override
	protected void addTags(HolderLookup.Provider registries) {
		var tag = this.builder(ViltrumiteFlight.SMASHABLE);
		for (var natural : java.util.List.of(BlockTags.BASE_STONE_OVERWORLD, BlockTags.BASE_STONE_NETHER, BlockTags.DIRT,
				BlockTags.GRASS_BLOCKS, BlockTags.MUD, BlockTags.MOSS_BLOCKS, BlockTags.SAND, BlockTags.SNOW, BlockTags.ICE,
				BlockTags.ORES, BlockTags.BADLANDS_TERRACOTTA, BlockTags.OVERWORLD_NATURAL_LOGS, BlockTags.LEAVES,
				BlockTags.NYLIUM, BlockTags.WART_BLOCKS, BlockTags.CORAL_BLOCKS)) {
			// Vanilla's tags aren't loaded during datagen, so don't ask for them to be checked.
			tag.forceAddTag(natural);
		}
		for (var block : java.util.List.of(Blocks.GRAVEL, Blocks.CLAY, Blocks.SANDSTONE, Blocks.RED_SANDSTONE, Blocks.CALCITE,
				Blocks.DRIPSTONE_BLOCK, Blocks.SMOOTH_BASALT, Blocks.BASALT, Blocks.BLACKSTONE, Blocks.SOUL_SAND, Blocks.SOUL_SOIL,
				Blocks.MAGMA_BLOCK, Blocks.GLOWSTONE, Blocks.SHROOMLIGHT, Blocks.END_STONE, Blocks.CRIMSON_STEM, Blocks.WARPED_STEM,
				Blocks.BROWN_MUSHROOM_BLOCK, Blocks.RED_MUSHROOM_BLOCK, Blocks.MUSHROOM_STEM, Blocks.SULFUR, Blocks.CINNABAR)) {
			tag.add(block.builtInRegistryHolder().key());
		}
	}
}
