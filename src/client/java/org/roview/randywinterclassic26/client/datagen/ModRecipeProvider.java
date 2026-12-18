package org.roview.randywinterclassic26.client.datagen;

import java.util.concurrent.CompletableFuture;

import net.fabricmc.fabric.api.datagen.v1.FabricPackOutput;
import net.fabricmc.fabric.api.datagen.v1.provider.FabricRecipeProvider;
import net.minecraft.advancements.Advancement;
import net.minecraft.core.HolderLookup;
import net.minecraft.data.recipes.RecipeCategory;
import net.minecraft.data.recipes.RecipeProvider;
import net.minecraft.data.worldgen.BootstrapContext;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Recipe;

import org.roview.randywinterclassic26.item.ModItems;

public class ModRecipeProvider extends FabricRecipeProvider {
	public ModRecipeProvider(FabricPackOutput output, CompletableFuture<HolderLookup.Provider> registriesFuture) {
		super(output, registriesFuture);
	}

	@Override
	protected RecipeProvider createRecipeProvider(HolderLookup.Provider registries, BootstrapContext<Recipe<?>> recipes,
			BootstrapContext<Advancement> advancements) {
		return new RecipeProvider(recipes, advancements) {
			@Override
			public void buildRecipes() {
				// Growth Totem: bone meal surrounded by iron hoes.
				this.shaped(RecipeCategory.MISC, ModItems.GROWTH_TOTEM)
						.pattern("HHH")
						.pattern("HBH")
						.pattern("HHH")
						.define('H', Items.IRON_HOE)
						.define('B', Items.BONE_MEAL)
						.unlockedBy(getHasName(Items.IRON_HOE), this.has(Items.IRON_HOE))
						.save(this.output);

				// Mining Totem: iron pickaxe surrounded by diamonds.
				this.shaped(RecipeCategory.MISC, ModItems.MINING_TOTEM)
						.pattern("DDD")
						.pattern("DPD")
						.pattern("DDD")
						.define('D', Items.DIAMOND)
						.define('P', Items.IRON_PICKAXE)
						.unlockedBy(getHasName(Items.DIAMOND), this.has(Items.DIAMOND))
						.save(this.output);

				// Super Mining Totem: netherite pickaxe surrounded by blaze powder.
				this.shaped(RecipeCategory.MISC, ModItems.SUPER_MINING_TOTEM)
						.pattern("BBB")
						.pattern("BPB")
						.pattern("BBB")
						.define('B', Items.BLAZE_POWDER)
						.define('P', Items.NETHERITE_PICKAXE)
						.unlockedBy(getHasName(Items.NETHERITE_PICKAXE), this.has(Items.NETHERITE_PICKAXE))
						.save(this.output);

				// Luck Totem: warped fungus surrounded by diamonds.
				this.shaped(RecipeCategory.MISC, ModItems.LUCK_TOTEM)
						.pattern("DDD")
						.pattern("DFD")
						.pattern("DDD")
						.define('D', Items.DIAMOND)
						.define('F', Items.WARPED_FUNGUS)
						.unlockedBy(getHasName(Items.WARPED_FUNGUS), this.has(Items.WARPED_FUNGUS))
						.save(this.output);

				// Super Luck Totem: a Luck Totem surrounded by blaze powder (same pattern as the Super Mining Totem).
				this.shaped(RecipeCategory.MISC, ModItems.SUPER_LUCK_TOTEM)
						.pattern("BBB")
						.pattern("BLB")
						.pattern("BBB")
						.define('B', Items.BLAZE_POWDER)
						.define('L', ModItems.LUCK_TOTEM)
						.unlockedBy(getHasName(ModItems.LUCK_TOTEM), this.has(ModItems.LUCK_TOTEM))
						.save(this.output);
			}
		};
	}

	@Override
	public String getName() {
		return "RandyWinterClassic26 recipes";
	}
}
