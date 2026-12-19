package org.roview.randywinterclassic26.client;

import net.fabricmc.fabric.api.datagen.v1.DataGeneratorEntrypoint;
import net.fabricmc.fabric.api.datagen.v1.FabricDataGenerator;

import org.roview.randywinterclassic26.client.datagen.ModEnglishLangProvider;
import org.roview.randywinterclassic26.client.datagen.ModModelProvider;
import org.roview.randywinterclassic26.client.datagen.ModBlockLootProvider;
import org.roview.randywinterclassic26.client.datagen.ModBlockTagProvider;
import org.roview.randywinterclassic26.client.datagen.ModRecipeProvider;

public class RandyWinterClassic26DataGenerator implements DataGeneratorEntrypoint {
	@Override
	public void onInitializeDataGenerator(FabricDataGenerator fabricDataGenerator) {
		FabricDataGenerator.Pack pack = fabricDataGenerator.createPack();
		pack.addProvider(ModModelProvider::new);
		pack.addProvider(ModEnglishLangProvider::new);
		pack.addProvider(ModRecipeProvider::new);
		pack.addProvider(ModBlockLootProvider::new);
		pack.addProvider(ModBlockTagProvider::new);
	}
}
