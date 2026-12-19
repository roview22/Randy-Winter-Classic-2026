package org.roview.randywinterclassic26.client.datagen;

import java.util.concurrent.CompletableFuture;

import net.fabricmc.fabric.api.datagen.v1.FabricPackOutput;
import net.fabricmc.fabric.api.datagen.v1.provider.FabricRecipeProvider;
import net.minecraft.advancements.Advancement;
import net.minecraft.core.HolderLookup;
import net.minecraft.data.recipes.RecipeCategory;
import net.minecraft.data.recipes.RecipeProvider;
import net.minecraft.data.worldgen.BootstrapContext;
import net.minecraft.tags.BlockItemTags;
import net.minecraft.tags.ItemTags;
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
				// Cost follows rarity: Uncommon = early game, Epic = a Totem of Undying,
				// Legendary = the Epic totem plus boss/treasure loot. The Shrimp Totem (Mythic) has no recipe yet.

				// Growth Totem (Uncommon): bone block, saplings (any kind), moss.
				this.shaped(RecipeCategory.MISC, ModItems.GROWTH_TOTEM)
						.pattern("MSM")
						.pattern("SBS")
						.pattern("MSM")
						.define('M', Items.MOSS_BLOCK)
						.define('S', ItemTags.SAPLINGS)
						.define('B', Items.BONE_BLOCK)
						.unlockedBy(getHasName(Items.BONE_BLOCK), this.has(Items.BONE_BLOCK))
						.save(this.output);

				// Mining Totem (Epic): Totem of Undying, diamond pickaxe, gold blocks.
				this.shaped(RecipeCategory.MISC, ModItems.MINING_TOTEM)
						.pattern("GPG")
						.pattern("GTG")
						.pattern("GGG")
						.define('G', Items.GOLD_BLOCK)
						.define('P', Items.DIAMOND_PICKAXE)
						.define('T', Items.TOTEM_OF_UNDYING)
						.unlockedBy(getHasName(Items.TOTEM_OF_UNDYING), this.has(Items.TOTEM_OF_UNDYING))
						.save(this.output);

				// Luck Totem (Epic): Totem of Undying, rabbit's feet, emeralds. No diamonds, so it can't feed its own Fortune loop.
				this.shaped(RecipeCategory.MISC, ModItems.LUCK_TOTEM)
						.pattern("ERE")
						.pattern("RTR")
						.pattern("ERE")
						.define('E', Items.EMERALD)
						.define('R', Items.RABBIT_FOOT)
						.define('T', Items.TOTEM_OF_UNDYING)
						.unlockedBy(getHasName(Items.TOTEM_OF_UNDYING), this.has(Items.TOTEM_OF_UNDYING))
						.save(this.output);

				// Super Mining Totem (Legendary): Mining Totem, Nether Star, netherite ingots.
				this.shaped(RecipeCategory.MISC, ModItems.SUPER_MINING_TOTEM)
						.pattern("NSN")
						.pattern("NMN")
						.define('N', Items.NETHERITE_INGOT)
						.define('S', Items.NETHER_STAR)
						.define('M', ModItems.MINING_TOTEM)
						.unlockedBy(getHasName(ModItems.MINING_TOTEM), this.has(ModItems.MINING_TOTEM))
						.save(this.output);

				// Super Luck Totem (Legendary): Luck Totem, Heart of the Sea, gold blocks.
				this.shaped(RecipeCategory.MISC, ModItems.SUPER_LUCK_TOTEM)
						.pattern("GHG")
						.pattern("GLG")
						.define('G', Items.GOLD_BLOCK)
						.define('H', Items.HEART_OF_THE_SEA)
						.define('L', ModItems.LUCK_TOTEM)
						.unlockedBy(getHasName(ModItems.LUCK_TOTEM), this.has(ModItems.LUCK_TOTEM))
						.save(this.output);

				// Speedster charms: each one upgrades the previous charm.
				// Swift Charm (Common): gold ingot, sugar, feathers.
				this.shaped(RecipeCategory.MISC, ModItems.SWIFT_CHARM)
						.pattern("SFS")
						.pattern("FGF")
						.pattern("SFS")
						.define('S', Items.SUGAR)
						.define('F', Items.FEATHER)
						.define('G', Items.GOLD_INGOT)
						.unlockedBy(getHasName(Items.SUGAR), this.has(Items.SUGAR))
						.save(this.output);

				// Fleetfoot Charm (Uncommon): Swift Charm, sugar, redstone blocks.
				this.shaped(RecipeCategory.MISC, ModItems.FLEETFOOT_CHARM)
						.pattern("RSR")
						.pattern("SCS")
						.pattern("RSR")
						.define('R', Items.REDSTONE_BLOCK)
						.define('S', Items.SUGAR)
						.define('C', ModItems.SWIFT_CHARM)
						.unlockedBy(getHasName(ModItems.SWIFT_CHARM), this.has(ModItems.SWIFT_CHARM))
						.save(this.output);

				// Tempest Charm (Rare): Fleetfoot Charm, breeze rods, lightning rods (any oxidation).
				this.shaped(RecipeCategory.MISC, ModItems.TEMPEST_CHARM)
						.pattern("LBL")
						.pattern("BCB")
						.pattern("LBL")
						.define('L', BlockItemTags.LIGHTNING_RODS.item())
						.define('B', Items.BREEZE_ROD)
						.define('C', ModItems.FLEETFOOT_CHARM)
						.unlockedBy(getHasName(ModItems.FLEETFOOT_CHARM), this.has(ModItems.FLEETFOOT_CHARM))
						.save(this.output);

				// Thunderstride Charm (Epic): Tempest Charm, Totem of Undying, glowstone blocks.
				this.shaped(RecipeCategory.MISC, ModItems.THUNDERSTRIDE_CHARM)
						.pattern("GTG")
						.pattern("GCG")
						.define('G', Items.GLOWSTONE)
						.define('T', Items.TOTEM_OF_UNDYING)
						.define('C', ModItems.TEMPEST_CHARM)
						.unlockedBy(getHasName(ModItems.TEMPEST_CHARM), this.has(ModItems.TEMPEST_CHARM))
						.save(this.output);

				// Lightspeed Charm (Legendary): Thunderstride Charm, Nether Star, gold blocks.
				this.shaped(RecipeCategory.MISC, ModItems.LIGHTSPEED_CHARM)
						.pattern("GSG")
						.pattern("GCG")
						.define('G', Items.GOLD_BLOCK)
						.define('S', Items.NETHER_STAR)
						.define('C', ModItems.THUNDERSTRIDE_CHARM)
						.unlockedBy(getHasName(ModItems.THUNDERSTRIDE_CHARM), this.has(ModItems.THUNDERSTRIDE_CHARM))
						.save(this.output);
			}
		};
	}

	@Override
	public String getName() {
		return "RandyWinterClassic26 recipes";
	}
}
