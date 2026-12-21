package org.roview.randywinterclassic26;

import net.fabricmc.api.ModInitializer;

import net.minecraft.resources.Identifier;

import org.roview.randywinterclassic26.charm.Charm;
import org.roview.randywinterclassic26.command.CharmsCommand;
import org.roview.randywinterclassic26.item.ModItems;
import org.roview.randywinterclassic26.recipe.CharmRecipe;
import org.roview.randywinterclassic26.power.GrowthPower;
import org.roview.randywinterclassic26.power.CommonPowers;
import org.roview.randywinterclassic26.power.Cooldowns;
import org.roview.randywinterclassic26.power.DoubleJumpPower;
import org.roview.randywinterclassic26.power.HealthPower;
import org.roview.randywinterclassic26.power.HeartbeamPower;
import org.roview.randywinterclassic26.power.IcarusPower;
import org.roview.randywinterclassic26.power.InvisibilityPower;
import org.roview.randywinterclassic26.power.MapPower;
import org.roview.randywinterclassic26.power.ProjectilePowers;
import org.roview.randywinterclassic26.power.RivalPower;
import org.roview.randywinterclassic26.power.ViltrumiteCombat;
import org.roview.randywinterclassic26.power.ViltrumiteMoves;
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
		org.roview.randywinterclassic26.item.ModSounds.init();
		ModItems.init();
		CharmRecipe.init();
		Charm.init();
		ViltrumitePower.init();
		GrowthPower.init();
		ViltrumiteCombat.init();
		ViltrumiteMoves.init();
		CharmsCommand.init();
		RivalPower.init();
		HealthPower.init();
		Cooldowns.init();
		HeartbeamPower.init();
		ProjectilePowers.init();
		CommonPowers.init();
		DoubleJumpPower.init();
		IcarusPower.init();
		org.roview.randywinterclassic26.power.SatietyPower.init();
		org.roview.randywinterclassic26.power.TidePower.init();
		org.roview.randywinterclassic26.power.InfinityPower.init();
		org.roview.randywinterclassic26.power.VeinminerPower.init();
		org.roview.randywinterclassic26.power.EnderChestPower.init();
		org.roview.randywinterclassic26.power.SatchelPower.init();
		org.roview.randywinterclassic26.power.SizePower.init();
		org.roview.randywinterclassic26.power.EndermanPower.init();
		MapPower.init();
		InvisibilityPower.init();
		org.roview.randywinterclassic26.power.MorphPower.init();
		org.roview.randywinterclassic26.power.WaypointTeleportPower.init();
		org.roview.randywinterclassic26.power.PortalPower.init();
		org.roview.randywinterclassic26.power.DefenderPower.init();
		org.roview.randywinterclassic26.power.NecromancerPower.init();
		org.roview.randywinterclassic26.power.BrushPower.init();
		org.roview.randywinterclassic26.power.CombatLock.init();
	}

	public static Identifier id(String path) {
		return Identifier.fromNamespaceAndPath(MOD_ID, path);
	}
}
