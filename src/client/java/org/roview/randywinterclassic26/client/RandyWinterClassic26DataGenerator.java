package org.roview.randywinterclassic26.client;

import net.fabricmc.fabric.api.datagen.v1.DataGeneratorEntrypoint;
import net.fabricmc.fabric.api.datagen.v1.FabricDataGenerator;
import net.minecraft.core.RegistrySetBuilder;
import net.minecraft.core.registries.Registries;

import org.roview.randywinterclassic26.client.datagen.ModAdvancementProvider;
import org.roview.randywinterclassic26.client.datagen.ModDamageTagProvider;
import org.roview.randywinterclassic26.client.datagen.ModDamageTypeProvider;
import org.roview.randywinterclassic26.client.datagen.ModEnglishLangProvider;
import org.roview.randywinterclassic26.client.datagen.ModModelProvider;
import org.roview.randywinterclassic26.client.datagen.ModRecipeProvider;

public class RandyWinterClassic26DataGenerator implements DataGeneratorEntrypoint {
	@Override
	public void onInitializeDataGenerator(FabricDataGenerator fabricDataGenerator) {
		FabricDataGenerator.Pack pack = fabricDataGenerator.createPack();
		pack.addProvider(ModModelProvider::new);
		pack.addProvider(ModEnglishLangProvider::new);
		pack.addProvider(ModRecipeProvider::new);
		pack.addProvider(ModDamageTypeProvider::new);
		pack.addProvider(ModDamageTagProvider::new);
		pack.addProvider(ModAdvancementProvider::new);
	}

	@Override
	public void buildRegistry(RegistrySetBuilder registries) {
		registries.add(Registries.DAMAGE_TYPE, ModDamageTypeProvider::bootstrap);
	}
}
