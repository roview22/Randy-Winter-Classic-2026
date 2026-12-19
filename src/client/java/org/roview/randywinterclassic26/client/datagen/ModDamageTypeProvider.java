package org.roview.randywinterclassic26.client.datagen;

import java.util.concurrent.CompletableFuture;

import net.fabricmc.fabric.api.datagen.v1.FabricPackOutput;
import net.fabricmc.fabric.api.datagen.v1.provider.FabricDynamicRegistryProvider;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.Registries;
import net.minecraft.data.worldgen.BootstrapContext;
import net.minecraft.world.damagesource.DamageScaling;
import net.minecraft.world.damagesource.DamageType;

import org.roview.randywinterclassic26.power.HeartbeamPower;

/** One Shot's damage type, for its own death message and armor-ignoring tags. */
public class ModDamageTypeProvider extends FabricDynamicRegistryProvider {
	public ModDamageTypeProvider(FabricPackOutput output, CompletableFuture<HolderLookup.Provider> registries) {
		super(output, registries);
	}

	public static void bootstrap(BootstrapContext<DamageType> context) {
		context.register(HeartbeamPower.DAMAGE_TYPE, new DamageType("randywinterclassic26.one_shot", DamageScaling.NEVER, 0.1F));
	}

	@Override
	protected void configure(HolderLookup.Provider registries, Entries entries) {
		entries.add(registries.lookupOrThrow(Registries.DAMAGE_TYPE), HeartbeamPower.DAMAGE_TYPE);
	}

	@Override
	public String getName() {
		return "Damage types";
	}
}
