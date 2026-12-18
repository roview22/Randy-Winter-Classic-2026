package org.roview.randywinterclassic26.client.datagen;

import java.util.concurrent.CompletableFuture;

import net.fabricmc.fabric.api.datagen.v1.FabricPackOutput;
import net.fabricmc.fabric.api.datagen.v1.provider.FabricLanguageProvider;
import net.minecraft.core.HolderLookup;

import org.roview.randywinterclassic26.item.ModItems;

public class ModEnglishLangProvider extends FabricLanguageProvider {
	public ModEnglishLangProvider(FabricPackOutput output, CompletableFuture<HolderLookup.Provider> registryLookup) {
		super(output, registryLookup);
	}

	@Override
	public void generateTranslations(HolderLookup.Provider registryLookup, TranslationBuilder builder) {
		builder.add(ModItems.PINK_SHRIMP, "Pink Shrimp");
		builder.add("item.randywinterclassic26.pink_shrimp.lore", "Hold it and become a Viltrumite.");
		builder.add("item.randywinterclassic26.pink_shrimp.lore_flight", "Grants flight while held or worn as an emblem");
		builder.add("item.randywinterclassic26.pink_shrimp.lore_controls", "Double-jump to fly. Sprint for afterburner, back to brake.");
		builder.add("slot.randywinterclassic26.emblem", "Emblem");
		builder.add("gamerule.randywinterclassic26.viltrumite_griefing", "Viltrumite terrain damage");
		builder.add("gamerule.randywinterclassic26.viltrumite_griefing.description", "Whether flying Viltrumites smash through blocks and leave craters on impact");
	}
}
