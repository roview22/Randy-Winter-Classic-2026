package org.roview.randywinterclassic26.client.datagen;

import java.util.concurrent.CompletableFuture;

import net.fabricmc.fabric.api.datagen.v1.FabricPackOutput;
import net.fabricmc.fabric.api.datagen.v1.provider.FabricTagsProvider;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.Registries;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageType;

import org.roview.randywinterclassic26.power.HeartbeamPower;

/** One Shot ignores armor, shields and protection. Totems (and the Phoenix Charm) still work. */
public class ModDamageTagProvider extends FabricTagsProvider<DamageType> {
	public ModDamageTagProvider(FabricPackOutput output, CompletableFuture<HolderLookup.Provider> registries) {
		super(output, Registries.DAMAGE_TYPE, registries);
	}

	@Override
	protected void addTags(HolderLookup.Provider registries) {
		for (var tag : java.util.List.of(DamageTypeTags.BYPASSES_ARMOR, DamageTypeTags.BYPASSES_SHIELD,
				DamageTypeTags.BYPASSES_ENCHANTMENTS)) {
			this.builder(tag).add(HeartbeamPower.DAMAGE_TYPE);
		}
	}
}
