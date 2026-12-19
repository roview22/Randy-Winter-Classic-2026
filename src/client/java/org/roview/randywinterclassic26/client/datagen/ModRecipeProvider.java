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
				// Families: Basic (Uncommon) = early game; normal (Rare) = Basic + mid-game items;
				// Super (Epic) = normal + boss or treasure loot. Each tier consumes the one below.
				// The Shrimp Totem (Mythic) has no recipe yet.

				// Growth Totem (Common): bone block, saplings (any kind), moss.
				this.shaped(RecipeCategory.MISC, ModItems.GROWTH_TOTEM)
						.pattern("MSM")
						.pattern("SBS")
						.pattern("MSM")
						.define('M', Items.MOSS_BLOCK)
						.define('S', ItemTags.SAPLINGS)
						.define('B', Items.BONE_BLOCK)
						.unlockedBy(getHasName(Items.BONE_BLOCK), this.has(Items.BONE_BLOCK))
						.save(this.output);

				// Basic Mining Totem: iron pickaxe, iron blocks, coal blocks.
				this.shaped(RecipeCategory.MISC, ModItems.BASIC_MINING_TOTEM)
						.pattern("CIC")
						.pattern("IPI")
						.pattern("CIC")
						.define('C', Items.COAL_BLOCK)
						.define('I', Items.IRON_BLOCK)
						.define('P', Items.IRON_PICKAXE)
						.unlockedBy(getHasName(Items.IRON_PICKAXE), this.has(Items.IRON_PICKAXE))
						.save(this.output);

				// Mining Totem: Basic Mining Totem, diamond pickaxe, gold blocks.
				this.shaped(RecipeCategory.MISC, ModItems.MINING_TOTEM)
						.pattern("GPG")
						.pattern("GTG")
						.pattern("GGG")
						.define('G', Items.GOLD_BLOCK)
						.define('P', Items.DIAMOND_PICKAXE)
						.define('T', ModItems.BASIC_MINING_TOTEM)
						.unlockedBy(getHasName(ModItems.BASIC_MINING_TOTEM), this.has(ModItems.BASIC_MINING_TOTEM))
						.save(this.output);

				// Super Mining Totem: Mining Totem, Nether Star, netherite ingots.
				this.shaped(RecipeCategory.MISC, ModItems.SUPER_MINING_TOTEM)
						.pattern("NSN")
						.pattern("NMN")
						.define('N', Items.NETHERITE_INGOT)
						.define('S', Items.NETHER_STAR)
						.define('M', ModItems.MINING_TOTEM)
						.unlockedBy(getHasName(ModItems.MINING_TOTEM), this.has(ModItems.MINING_TOTEM))
						.save(this.output);

				// Basic Luck Totem: gold block, rabbit's feet, emeralds.
				this.shaped(RecipeCategory.MISC, ModItems.BASIC_LUCK_TOTEM)
						.pattern("ERE")
						.pattern("RGR")
						.pattern("ERE")
						.define('E', Items.EMERALD)
						.define('R', Items.RABBIT_FOOT)
						.define('G', Items.GOLD_BLOCK)
						.unlockedBy(getHasName(Items.RABBIT_FOOT), this.has(Items.RABBIT_FOOT))
						.save(this.output);

				// Luck Totem: Basic Luck Totem, emerald blocks, lapis blocks (no diamonds: no Fortune feedback loop).
				this.shaped(RecipeCategory.MISC, ModItems.LUCK_TOTEM)
						.pattern("ELE")
						.pattern("LTL")
						.pattern("ELE")
						.define('E', Items.EMERALD_BLOCK)
						.define('L', Items.LAPIS_BLOCK)
						.define('T', ModItems.BASIC_LUCK_TOTEM)
						.unlockedBy(getHasName(ModItems.BASIC_LUCK_TOTEM), this.has(ModItems.BASIC_LUCK_TOTEM))
						.save(this.output);

				// Super Luck Totem: Luck Totem, Heart of the Sea, gold blocks.
				this.shaped(RecipeCategory.MISC, ModItems.SUPER_LUCK_TOTEM)
						.pattern("GHG")
						.pattern("GLG")
						.define('G', Items.GOLD_BLOCK)
						.define('H', Items.HEART_OF_THE_SEA)
						.define('L', ModItems.LUCK_TOTEM)
						.unlockedBy(getHasName(ModItems.LUCK_TOTEM), this.has(ModItems.LUCK_TOTEM))
						.save(this.output);

				// Basic Speed Totem: redstone block, sugar, feathers.
				this.shaped(RecipeCategory.MISC, ModItems.BASIC_SPEED_TOTEM)
						.pattern("SFS")
						.pattern("FRF")
						.pattern("SFS")
						.define('S', Items.SUGAR)
						.define('F', Items.FEATHER)
						.define('R', Items.REDSTONE_BLOCK)
						.unlockedBy(getHasName(Items.SUGAR), this.has(Items.SUGAR))
						.save(this.output);

				// Speed Totem: Basic Speed Totem, breeze rods, lightning rods (any oxidation).
				this.shaped(RecipeCategory.MISC, ModItems.SPEED_TOTEM)
						.pattern("LBL")
						.pattern("BTB")
						.pattern("LBL")
						.define('L', BlockItemTags.LIGHTNING_RODS.item())
						.define('B', Items.BREEZE_ROD)
						.define('T', ModItems.BASIC_SPEED_TOTEM)
						.unlockedBy(getHasName(ModItems.BASIC_SPEED_TOTEM), this.has(ModItems.BASIC_SPEED_TOTEM))
						.save(this.output);

				// Super Speed Totem: Speed Totem, Totem of Undying, glowstone blocks.
				this.shaped(RecipeCategory.MISC, ModItems.SUPER_SPEED_TOTEM)
						.pattern("GUG")
						.pattern("GTG")
						.define('G', Items.GLOWSTONE)
						.define('U', Items.TOTEM_OF_UNDYING)
						.define('T', ModItems.SPEED_TOTEM)
						.unlockedBy(getHasName(ModItems.SPEED_TOTEM), this.has(ModItems.SPEED_TOTEM))
						.save(this.output);

				// Basic Strength Totem: iron sword, iron blocks, blaze powder.
				this.shaped(RecipeCategory.MISC, ModItems.BASIC_STRENGTH_TOTEM)
						.pattern("BIB")
						.pattern("ISI")
						.pattern("BIB")
						.define('B', Items.BLAZE_POWDER)
						.define('I', Items.IRON_BLOCK)
						.define('S', Items.IRON_SWORD)
						.unlockedBy(getHasName(Items.IRON_SWORD), this.has(Items.IRON_SWORD))
						.save(this.output);

				// Strength Totem: Basic Strength Totem, diamond sword, blaze rods.
				this.shaped(RecipeCategory.MISC, ModItems.STRENGTH_TOTEM)
						.pattern("RDR")
						.pattern("RTR")
						.define('R', Items.BLAZE_ROD)
						.define('D', Items.DIAMOND_SWORD)
						.define('T', ModItems.BASIC_STRENGTH_TOTEM)
						.unlockedBy(getHasName(ModItems.BASIC_STRENGTH_TOTEM), this.has(ModItems.BASIC_STRENGTH_TOTEM))
						.save(this.output);

				// Basic Resistance Totem: iron chestplate, iron blocks, obsidian.
				this.shaped(RecipeCategory.MISC, ModItems.BASIC_RESISTANCE_TOTEM)
						.pattern("OIO")
						.pattern("ICI")
						.pattern("OIO")
						.define('O', Items.OBSIDIAN)
						.define('I', Items.IRON_BLOCK)
						.define('C', Items.IRON_CHESTPLATE)
						.unlockedBy(getHasName(Items.IRON_CHESTPLATE), this.has(Items.IRON_CHESTPLATE))
						.save(this.output);

				// Resistance Totem: Basic Resistance Totem, diamond chestplate, armadillo scutes.
				this.shaped(RecipeCategory.MISC, ModItems.RESISTANCE_TOTEM)
						.pattern("SDS")
						.pattern("STS")
						.pattern("SSS")
						.define('S', Items.ARMADILLO_SCUTE)
						.define('D', Items.DIAMOND_CHESTPLATE)
						.define('T', ModItems.BASIC_RESISTANCE_TOTEM)
						.unlockedBy(getHasName(ModItems.BASIC_RESISTANCE_TOTEM), this.has(ModItems.BASIC_RESISTANCE_TOTEM))
						.save(this.output);

				// Super Resistance Totem: Resistance Totem, Totem of Undying, shulker shells.
				this.shaped(RecipeCategory.MISC, ModItems.SUPER_RESISTANCE_TOTEM)
						.pattern("SUS")
						.pattern("STS")
						.define('S', Items.SHULKER_SHELL)
						.define('U', Items.TOTEM_OF_UNDYING)
						.define('T', ModItems.RESISTANCE_TOTEM)
						.unlockedBy(getHasName(ModItems.RESISTANCE_TOTEM), this.has(ModItems.RESISTANCE_TOTEM))
						.save(this.output);

				// Basic Health Totem: golden apple, gold ingots, glistering melon slices.
				this.shaped(RecipeCategory.MISC, ModItems.BASIC_HEALTH_TOTEM)
						.pattern("MGM")
						.pattern("GAG")
						.pattern("MGM")
						.define('M', Items.GLISTERING_MELON_SLICE)
						.define('G', Items.GOLD_INGOT)
						.define('A', Items.GOLDEN_APPLE)
						.unlockedBy(getHasName(Items.GOLDEN_APPLE), this.has(Items.GOLDEN_APPLE))
						.save(this.output);

				// Health Totem: Basic Health Totem, golden apple, ghast tears.
				this.shaped(RecipeCategory.MISC, ModItems.HEALTH_TOTEM)
						.pattern("TAT")
						.pattern("THT")
						.define('T', Items.GHAST_TEAR)
						.define('A', Items.GOLDEN_APPLE)
						.define('H', ModItems.BASIC_HEALTH_TOTEM)
						.unlockedBy(getHasName(ModItems.BASIC_HEALTH_TOTEM), this.has(ModItems.BASIC_HEALTH_TOTEM))
						.save(this.output);

				// Super Health Totem: Health Totem, Enchanted Golden Apple (treasure loot), gold blocks.
				this.shaped(RecipeCategory.MISC, ModItems.SUPER_HEALTH_TOTEM)
						.pattern("GEG")
						.pattern("GHG")
						.define('G', Items.GOLD_BLOCK)
						.define('E', Items.ENCHANTED_GOLDEN_APPLE)
						.define('H', ModItems.HEALTH_TOTEM)
						.unlockedBy(getHasName(ModItems.HEALTH_TOTEM), this.has(ModItems.HEALTH_TOTEM))
						.save(this.output);

				// Phoenix Totem (Legendary): Enchanted Golden Apple, Totems of Undying, blaze rods.
				this.shaped(RecipeCategory.MISC, ModItems.PHOENIX_TOTEM)
						.pattern("BTB")
						.pattern("TET")
						.pattern("BTB")
						.define('B', Items.BLAZE_ROD)
						.define('T', Items.TOTEM_OF_UNDYING)
						.define('E', Items.ENCHANTED_GOLDEN_APPLE)
						.unlockedBy(getHasName(Items.TOTEM_OF_UNDYING), this.has(Items.TOTEM_OF_UNDYING))
						.save(this.output);

				// Heartbeam Totem (Legendary): beacon, End Crystals, redstone blocks.
				this.shaped(RecipeCategory.MISC, ModItems.HEARTBEAM_TOTEM)
						.pattern("RCR")
						.pattern("CBC")
						.pattern("RCR")
						.define('R', Items.REDSTONE_BLOCK)
						.define('C', Items.END_CRYSTAL)
						.define('B', Items.BEACON)
						.unlockedBy(getHasName(Items.BEACON), this.has(Items.BEACON))
						.save(this.output);

				// Snowstorm Totem (Uncommon): powder snow bucket, snow blocks, packed ice.
				this.shaped(RecipeCategory.MISC, ModItems.SNOWSTORM_TOTEM)
						.pattern("ISI")
						.pattern("SPS")
						.pattern("ISI")
						.define('I', Items.PACKED_ICE)
						.define('S', Items.SNOW_BLOCK)
						.define('P', Items.POWDER_SNOW_BUCKET)
						.unlockedBy(getHasName(Items.POWDER_SNOW_BUCKET), this.has(Items.POWDER_SNOW_BUCKET))
						.save(this.output);

				// Homing Totem (Epic): lodestone, spectral arrows, eyes of ender.
				this.shaped(RecipeCategory.MISC, ModItems.HOMING_TOTEM)
						.pattern("EAE")
						.pattern("ALA")
						.pattern("EAE")
						.define('E', Items.ENDER_EYE)
						.define('A', Items.SPECTRAL_ARROW)
						.define('L', Items.LODESTONE)
						.unlockedBy(getHasName(Items.LODESTONE), this.has(Items.LODESTONE))
						.save(this.output);

				// Explosive Arrow Totem (Epic): End Crystal, TNT, fire charges.
				this.shaped(RecipeCategory.MISC, ModItems.EXPLOSIVE_ARROW_TOTEM)
						.pattern("FTF")
						.pattern("TCT")
						.pattern("FTF")
						.define('F', Items.FIRE_CHARGE)
						.define('T', Items.TNT)
						.define('C', Items.END_CRYSTAL)
						.unlockedBy(getHasName(Items.TNT), this.has(Items.TNT))
						.save(this.output);

				// Super Strength Totem: Strength Totem, Heavy Core, netherite ingots.
				this.shaped(RecipeCategory.MISC, ModItems.SUPER_STRENGTH_TOTEM)
						.pattern("NHN")
						.pattern("NTN")
						.define('N', Items.NETHERITE_INGOT)
						.define('H', Items.HEAVY_CORE)
						.define('T', ModItems.STRENGTH_TOTEM)
						.unlockedBy(getHasName(ModItems.STRENGTH_TOTEM), this.has(ModItems.STRENGTH_TOTEM))
						.save(this.output);
			}
		};
	}

	@Override
	public String getName() {
		return "RandyWinterClassic26 recipes";
	}
}
