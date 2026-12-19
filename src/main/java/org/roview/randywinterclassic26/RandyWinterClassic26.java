package org.roview.randywinterclassic26;

import net.fabricmc.api.ModInitializer;

import net.minecraft.resources.Identifier;

import org.roview.randywinterclassic26.charm.Charm;
import org.roview.randywinterclassic26.item.ModItems;
import org.roview.randywinterclassic26.block.ModBlocks;
import org.roview.randywinterclassic26.charm.CharmWorkstationMenu;
import org.roview.randywinterclassic26.recipe.CharmRecipe;
import org.roview.randywinterclassic26.power.GrowthPower;
import org.roview.randywinterclassic26.power.CommonPowers;
import org.roview.randywinterclassic26.power.HealthPower;
import org.roview.randywinterclassic26.power.HeartbeamPower;
import org.roview.randywinterclassic26.power.PhoenixPower;
import org.roview.randywinterclassic26.power.ProjectilePowers;
import org.roview.randywinterclassic26.power.SpeedsterPower;
import org.roview.randywinterclassic26.power.ViltrumiteCombat;
import org.roview.randywinterclassic26.power.ViltrumitePower;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class RandyWinterClassic26 implements ModInitializer {
	public static final String MOD_ID = "randywinterclassic26";

	// This logger is used to write text to the console and the log file.
	// It is considered best practice to use your mod id as the logger's name.
	// That way, it's clear which mod wrote info, warnings, and errors.
	public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

	@Override
	public void onInitialize() {
		ModBlocks.init();
		ModItems.init();
		CharmRecipe.init();
		CharmWorkstationMenu.init();
		Charm.init();
		ViltrumitePower.init();
		GrowthPower.init();
		ViltrumiteCombat.init();
		SpeedsterPower.init();
		HealthPower.init();
		PhoenixPower.init();
		HeartbeamPower.init();
		ProjectilePowers.init();
		CommonPowers.init();
	}

	public static Identifier id(String path) {
		return Identifier.fromNamespaceAndPath(MOD_ID, path);
	}
}
