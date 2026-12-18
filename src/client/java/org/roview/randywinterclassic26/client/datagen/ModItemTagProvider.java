package org.roview.randywinterclassic26.client.datagen;

import java.util.concurrent.CompletableFuture;

import net.fabricmc.fabric.api.datagen.v1.FabricPackOutput;
import net.fabricmc.fabric.api.datagen.v1.provider.FabricTagsProvider;
import net.minecraft.core.HolderLookup;

import org.roview.randywinterclassic26.emblem.Emblem;
import org.roview.randywinterclassic26.item.ModItems;

public class ModItemTagProvider extends FabricTagsProvider.ItemTagsProvider {
	public ModItemTagProvider(FabricPackOutput output, CompletableFuture<HolderLookup.Provider> registryLookup) {
		super(output, registryLookup);
	}

	@Override
	protected void addTags(HolderLookup.Provider registries) {
		// Items that can be worn in the emblem slot.
		this.builder(Emblem.EMBLEMS).add(ModItems.PINK_SHRIMP_KEY);
	}
}
