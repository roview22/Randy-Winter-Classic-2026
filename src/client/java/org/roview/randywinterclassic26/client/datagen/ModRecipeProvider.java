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
				// The Shrimp Charm (Mythic) has no recipe yet.

				// Growth Charm (Common): bone block, saplings (any kind), moss.
				this.shaped(RecipeCategory.MISC, ModItems.GROWTH_CHARM)
						.pattern("MSM")
						.pattern("SBS")
						.pattern("MSM")
						.define('M', Items.MOSS_BLOCK)
						.define('S', ItemTags.SAPLINGS)
						.define('B', Items.BONE_BLOCK)
						.unlockedBy(getHasName(Items.BONE_BLOCK), this.has(Items.BONE_BLOCK))
						.save(this.output);

				// Basic Mining Charm: iron pickaxe, iron blocks, coal blocks.
				this.shaped(RecipeCategory.MISC, ModItems.BASIC_MINING_CHARM)
						.pattern("CIC")
						.pattern("IPI")
						.pattern("CIC")
						.define('C', Items.COAL_BLOCK)
						.define('I', Items.IRON_BLOCK)
						.define('P', Items.IRON_PICKAXE)
						.unlockedBy(getHasName(Items.IRON_PICKAXE), this.has(Items.IRON_PICKAXE))
						.save(this.output);

				// Mining Charm: Basic Mining Charm, diamond pickaxe, gold blocks.
				this.shaped(RecipeCategory.MISC, ModItems.MINING_CHARM)
						.pattern("GPG")
						.pattern("GTG")
						.pattern("GGG")
						.define('G', Items.GOLD_BLOCK)
						.define('P', Items.DIAMOND_PICKAXE)
						.define('T', ModItems.BASIC_MINING_CHARM)
						.unlockedBy(getHasName(ModItems.BASIC_MINING_CHARM), this.has(ModItems.BASIC_MINING_CHARM))
						.save(this.output);

				// Super Mining Charm: Mining Charm, Nether Star, netherite ingots.
				this.shaped(RecipeCategory.MISC, ModItems.SUPER_MINING_CHARM)
						.pattern("NSN")
						.pattern("NMN")
						.define('N', Items.NETHERITE_INGOT)
						.define('S', Items.NETHER_STAR)
						.define('M', ModItems.MINING_CHARM)
						.unlockedBy(getHasName(ModItems.MINING_CHARM), this.has(ModItems.MINING_CHARM))
						.save(this.output);

				// Basic Luck Charm: gold block, rabbit's feet, emeralds.
				this.shaped(RecipeCategory.MISC, ModItems.BASIC_LUCK_CHARM)
						.pattern("ERE")
						.pattern("RGR")
						.pattern("ERE")
						.define('E', Items.EMERALD)
						.define('R', Items.RABBIT_FOOT)
						.define('G', Items.GOLD_BLOCK)
						.unlockedBy(getHasName(Items.RABBIT_FOOT), this.has(Items.RABBIT_FOOT))
						.save(this.output);

				// Luck Charm: Basic Luck Charm, emerald blocks, lapis blocks (no diamonds: no Fortune feedback loop).
				this.shaped(RecipeCategory.MISC, ModItems.LUCK_CHARM)
						.pattern("ELE")
						.pattern("LTL")
						.pattern("ELE")
						.define('E', Items.EMERALD_BLOCK)
						.define('L', Items.LAPIS_BLOCK)
						.define('T', ModItems.BASIC_LUCK_CHARM)
						.unlockedBy(getHasName(ModItems.BASIC_LUCK_CHARM), this.has(ModItems.BASIC_LUCK_CHARM))
						.save(this.output);

				// Super Luck Charm: Luck Charm, Heart of the Sea, gold blocks.
				this.shaped(RecipeCategory.MISC, ModItems.SUPER_LUCK_CHARM)
						.pattern("GHG")
						.pattern("GLG")
						.define('G', Items.GOLD_BLOCK)
						.define('H', Items.HEART_OF_THE_SEA)
						.define('L', ModItems.LUCK_CHARM)
						.unlockedBy(getHasName(ModItems.LUCK_CHARM), this.has(ModItems.LUCK_CHARM))
						.save(this.output);

				// Basic Speed Charm: redstone block, sugar, feathers.
				this.shaped(RecipeCategory.MISC, ModItems.BASIC_SPEED_CHARM)
						.pattern("SFS")
						.pattern("FRF")
						.pattern("SFS")
						.define('S', Items.SUGAR)
						.define('F', Items.FEATHER)
						.define('R', Items.REDSTONE_BLOCK)
						.unlockedBy(getHasName(Items.SUGAR), this.has(Items.SUGAR))
						.save(this.output);

				// Speed Charm: Basic Speed Charm, breeze rods, lightning rods (any oxidation).
				this.shaped(RecipeCategory.MISC, ModItems.SPEED_CHARM)
						.pattern("LBL")
						.pattern("BTB")
						.pattern("LBL")
						.define('L', BlockItemTags.LIGHTNING_RODS.item())
						.define('B', Items.BREEZE_ROD)
						.define('T', ModItems.BASIC_SPEED_CHARM)
						.unlockedBy(getHasName(ModItems.BASIC_SPEED_CHARM), this.has(ModItems.BASIC_SPEED_CHARM))
						.save(this.output);

				// Super Speed Charm: Speed Charm, Totem of Undying, glowstone blocks.
				this.shaped(RecipeCategory.MISC, ModItems.SUPER_SPEED_CHARM)
						.pattern("GUG")
						.pattern("GTG")
						.define('G', Items.GLOWSTONE)
						.define('U', Items.TOTEM_OF_UNDYING)
						.define('T', ModItems.SPEED_CHARM)
						.unlockedBy(getHasName(ModItems.SPEED_CHARM), this.has(ModItems.SPEED_CHARM))
						.save(this.output);

				// Basic Strength Charm: iron sword, iron blocks, blaze powder.
				this.shaped(RecipeCategory.MISC, ModItems.BASIC_STRENGTH_CHARM)
						.pattern("BIB")
						.pattern("ISI")
						.pattern("BIB")
						.define('B', Items.BLAZE_POWDER)
						.define('I', Items.IRON_BLOCK)
						.define('S', Items.IRON_SWORD)
						.unlockedBy(getHasName(Items.IRON_SWORD), this.has(Items.IRON_SWORD))
						.save(this.output);

				// Strength Charm: Basic Strength Charm, diamond sword, blaze rods.
				this.shaped(RecipeCategory.MISC, ModItems.STRENGTH_CHARM)
						.pattern("RDR")
						.pattern("RTR")
						.define('R', Items.BLAZE_ROD)
						.define('D', Items.DIAMOND_SWORD)
						.define('T', ModItems.BASIC_STRENGTH_CHARM)
						.unlockedBy(getHasName(ModItems.BASIC_STRENGTH_CHARM), this.has(ModItems.BASIC_STRENGTH_CHARM))
						.save(this.output);

				// Basic Resistance Charm: iron chestplate, iron blocks, obsidian.
				this.shaped(RecipeCategory.MISC, ModItems.BASIC_RESISTANCE_CHARM)
						.pattern("OIO")
						.pattern("ICI")
						.pattern("OIO")
						.define('O', Items.OBSIDIAN)
						.define('I', Items.IRON_BLOCK)
						.define('C', Items.IRON_CHESTPLATE)
						.unlockedBy(getHasName(Items.IRON_CHESTPLATE), this.has(Items.IRON_CHESTPLATE))
						.save(this.output);

				// Resistance Charm: Basic Resistance Charm, diamond chestplate, armadillo scutes.
				this.shaped(RecipeCategory.MISC, ModItems.RESISTANCE_CHARM)
						.pattern("SDS")
						.pattern("STS")
						.pattern("SSS")
						.define('S', Items.ARMADILLO_SCUTE)
						.define('D', Items.DIAMOND_CHESTPLATE)
						.define('T', ModItems.BASIC_RESISTANCE_CHARM)
						.unlockedBy(getHasName(ModItems.BASIC_RESISTANCE_CHARM), this.has(ModItems.BASIC_RESISTANCE_CHARM))
						.save(this.output);

				// Super Resistance Charm: Resistance Charm, Totem of Undying, shulker shells.
				this.shaped(RecipeCategory.MISC, ModItems.SUPER_RESISTANCE_CHARM)
						.pattern("SUS")
						.pattern("STS")
						.define('S', Items.SHULKER_SHELL)
						.define('U', Items.TOTEM_OF_UNDYING)
						.define('T', ModItems.RESISTANCE_CHARM)
						.unlockedBy(getHasName(ModItems.RESISTANCE_CHARM), this.has(ModItems.RESISTANCE_CHARM))
						.save(this.output);

				// Basic Health Charm: golden apple, gold ingots, glistering melon slices.
				this.shaped(RecipeCategory.MISC, ModItems.BASIC_HEALTH_CHARM)
						.pattern("MGM")
						.pattern("GAG")
						.pattern("MGM")
						.define('M', Items.GLISTERING_MELON_SLICE)
						.define('G', Items.GOLD_INGOT)
						.define('A', Items.GOLDEN_APPLE)
						.unlockedBy(getHasName(Items.GOLDEN_APPLE), this.has(Items.GOLDEN_APPLE))
						.save(this.output);

				// Health Charm: Basic Health Charm, golden apple, ghast tears.
				this.shaped(RecipeCategory.MISC, ModItems.HEALTH_CHARM)
						.pattern("TAT")
						.pattern("THT")
						.define('T', Items.GHAST_TEAR)
						.define('A', Items.GOLDEN_APPLE)
						.define('H', ModItems.BASIC_HEALTH_CHARM)
						.unlockedBy(getHasName(ModItems.BASIC_HEALTH_CHARM), this.has(ModItems.BASIC_HEALTH_CHARM))
						.save(this.output);

				// Super Health Charm: Health Charm, Enchanted Golden Apple (treasure loot), gold blocks.
				this.shaped(RecipeCategory.MISC, ModItems.SUPER_HEALTH_CHARM)
						.pattern("GEG")
						.pattern("GHG")
						.define('G', Items.GOLD_BLOCK)
						.define('E', Items.ENCHANTED_GOLDEN_APPLE)
						.define('H', ModItems.HEALTH_CHARM)
						.unlockedBy(getHasName(ModItems.HEALTH_CHARM), this.has(ModItems.HEALTH_CHARM))
						.save(this.output);

				// Phoenix Charm (Legendary): Enchanted Golden Apple, Totems of Undying, blaze rods.
				this.shaped(RecipeCategory.MISC, ModItems.PHOENIX_CHARM)
						.pattern("BTB")
						.pattern("TET")
						.pattern("BTB")
						.define('B', Items.BLAZE_ROD)
						.define('T', Items.TOTEM_OF_UNDYING)
						.define('E', Items.ENCHANTED_GOLDEN_APPLE)
						.unlockedBy(getHasName(Items.TOTEM_OF_UNDYING), this.has(Items.TOTEM_OF_UNDYING))
						.save(this.output);

				// Heartbeam Charm (Legendary): beacon, End Crystals, redstone blocks.
				this.shaped(RecipeCategory.MISC, ModItems.HEARTBEAM_CHARM)
						.pattern("RCR")
						.pattern("CBC")
						.pattern("RCR")
						.define('R', Items.REDSTONE_BLOCK)
						.define('C', Items.END_CRYSTAL)
						.define('B', Items.BEACON)
						.unlockedBy(getHasName(Items.BEACON), this.has(Items.BEACON))
						.save(this.output);

				// Snowstorm Charm (Uncommon): powder snow bucket, snow blocks, packed ice.
				this.shaped(RecipeCategory.MISC, ModItems.SNOWSTORM_CHARM)
						.pattern("ISI")
						.pattern("SPS")
						.pattern("ISI")
						.define('I', Items.PACKED_ICE)
						.define('S', Items.SNOW_BLOCK)
						.define('P', Items.POWDER_SNOW_BUCKET)
						.unlockedBy(getHasName(Items.POWDER_SNOW_BUCKET), this.has(Items.POWDER_SNOW_BUCKET))
						.save(this.output);

				// Homing Charm (Epic): lodestone, spectral arrows, eyes of ender.
				this.shaped(RecipeCategory.MISC, ModItems.HOMING_CHARM)
						.pattern("EAE")
						.pattern("ALA")
						.pattern("EAE")
						.define('E', Items.ENDER_EYE)
						.define('A', Items.SPECTRAL_ARROW)
						.define('L', Items.LODESTONE)
						.unlockedBy(getHasName(Items.LODESTONE), this.has(Items.LODESTONE))
						.save(this.output);

				// Explosive Arrow Charm (Epic): End Crystal, TNT, fire charges.
				this.shaped(RecipeCategory.MISC, ModItems.EXPLOSIVE_ARROW_CHARM)
						.pattern("FTF")
						.pattern("TCT")
						.pattern("FTF")
						.define('F', Items.FIRE_CHARGE)
						.define('T', Items.TNT)
						.define('C', Items.END_CRYSTAL)
						.unlockedBy(getHasName(Items.TNT), this.has(Items.TNT))
						.save(this.output);

				// Quiver Charm (Common): bow, arrows, string.
				this.shaped(RecipeCategory.MISC, ModItems.QUIVER_CHARM)
						.pattern("SAS")
						.pattern("ABA")
						.pattern("SAS")
						.define('S', Items.STRING)
						.define('A', Items.ARROW)
						.define('B', Items.BOW)
						.unlockedBy(getHasName(Items.BOW), this.has(Items.BOW))
						.save(this.output);

				// Magnet Charm (Common): compass, iron ingots, redstone.
				this.shaped(RecipeCategory.MISC, ModItems.MAGNET_CHARM)
						.pattern("RIR")
						.pattern("ICI")
						.pattern("RIR")
						.define('R', Items.REDSTONE)
						.define('I', Items.IRON_INGOT)
						.define('C', Items.COMPASS)
						.unlockedBy(getHasName(Items.COMPASS), this.has(Items.COMPASS))
						.save(this.output);

				// Night Eye Charm (Common): golden carrot, glow ink sacs, glowstone dust.
				this.shaped(RecipeCategory.MISC, ModItems.NIGHT_EYE_CHARM)
						.pattern("DGD")
						.pattern("GCG")
						.pattern("DGD")
						.define('D', Items.GLOWSTONE_DUST)
						.define('G', Items.GLOW_INK_SAC)
						.define('C', Items.GOLDEN_CARROT)
						.unlockedBy(getHasName(Items.GOLDEN_CARROT), this.has(Items.GOLDEN_CARROT))
						.save(this.output);

				// Feather Charm (Common): leather, feathers.
				this.shaped(RecipeCategory.MISC, ModItems.FEATHER_CHARM)
						.pattern("FFF")
						.pattern("FLF")
						.pattern("FFF")
						.define('F', Items.FEATHER)
						.define('L', Items.LEATHER)
						.unlockedBy(getHasName(Items.FEATHER), this.has(Items.FEATHER))
						.save(this.output);

				// Gill Charm (Common): pufferfish, kelp, prismarine shards.
				this.shaped(RecipeCategory.MISC, ModItems.GILL_CHARM)
						.pattern("SKS")
						.pattern("KPK")
						.pattern("SKS")
						.define('S', Items.PRISMARINE_SHARD)
						.define('K', Items.KELP)
						.define('P', Items.PUFFERFISH)
						.unlockedBy(getHasName(Items.PUFFERFISH), this.has(Items.PUFFERFISH))
						.save(this.output);

				// Hearth Charm (Common): campfire, bread, hay bales.
				this.shaped(RecipeCategory.MISC, ModItems.HEARTH_CHARM)
						.pattern("HBH")
						.pattern("BCB")
						.pattern("HBH")
						.define('H', Items.HAY_BLOCK)
						.define('B', Items.BREAD)
						.define('C', Items.CAMPFIRE)
						.unlockedBy(getHasName(Items.CAMPFIRE), this.has(Items.CAMPFIRE))
						.save(this.output);

				// Lantern Charm (Common): lantern, torches, glowstone dust.
				this.shaped(RecipeCategory.MISC, ModItems.LANTERN_CHARM)
						.pattern("DTD")
						.pattern("TLT")
						.pattern("DTD")
						.define('D', Items.GLOWSTONE_DUST)
						.define('T', Items.TORCH)
						.define('L', Items.LANTERN)
						.unlockedBy(getHasName(Items.LANTERN), this.has(Items.LANTERN))
						.save(this.output);

				// Wisdom Charm (Common): book, lapis, bottles o' enchanting.
				this.shaped(RecipeCategory.MISC, ModItems.WISDOM_CHARM)
						.pattern("LXL")
						.pattern("XBX")
						.pattern("LXL")
						.define('L', Items.LAPIS_LAZULI)
						.define('X', Items.EXPERIENCE_BOTTLE)
						.define('B', Items.BOOK)
						.unlockedBy(getHasName(Items.EXPERIENCE_BOTTLE), this.has(Items.EXPERIENCE_BOTTLE))
						.save(this.output);

				// Angler Charm (Common): fishing rod, cod, string.
				this.shaped(RecipeCategory.MISC, ModItems.ANGLER_CHARM)
						.pattern("SCS")
						.pattern("CRC")
						.pattern("SCS")
						.define('S', Items.STRING)
						.define('C', Items.COD)
						.define('R', Items.FISHING_ROD)
						.unlockedBy(getHasName(Items.FISHING_ROD), this.has(Items.FISHING_ROD))
						.save(this.output);

				// Homeward Charm (Common): a bed (any colour) over a compass.
				this.shaped(RecipeCategory.MISC, ModItems.HOMEWARD_CHARM)
						.pattern("B")
						.pattern("C")
						.define('B', ItemTags.BEDS)
						.define('C', Items.COMPASS)
						.unlockedBy(getHasName(Items.COMPASS), this.has(Items.COMPASS))
						.save(this.output);

				// Trader Charm (Common): bell, emeralds, gold ingots.
				this.shaped(RecipeCategory.MISC, ModItems.TRADER_CHARM)
						.pattern("EGE")
						.pattern("GBG")
						.pattern("EGE")
						.define('E', Items.EMERALD)
						.define('G', Items.GOLD_INGOT)
						.define('B', Items.BELL)
						.unlockedBy(getHasName(Items.BELL), this.has(Items.BELL))
						.save(this.output);

				// Sprinter Charm (Common): leather boots, sugar.
				this.shaped(RecipeCategory.MISC, ModItems.SPRINTER_CHARM)
						.pattern("SSS")
						.pattern("SBS")
						.pattern("SSS")
						.define('S', Items.SUGAR)
						.define('B', Items.LEATHER_BOOTS)
						.unlockedBy(getHasName(Items.LEATHER_BOOTS), this.has(Items.LEATHER_BOOTS))
						.save(this.output);

				// Super Strength Charm: Strength Charm, Heavy Core, netherite ingots.
				this.shaped(RecipeCategory.MISC, ModItems.SUPER_STRENGTH_CHARM)
						.pattern("NHN")
						.pattern("NTN")
						.define('N', Items.NETHERITE_INGOT)
						.define('H', Items.HEAVY_CORE)
						.define('T', ModItems.STRENGTH_CHARM)
						.unlockedBy(getHasName(ModItems.STRENGTH_CHARM), this.has(ModItems.STRENGTH_CHARM))
						.save(this.output);
			}
		};
	}

	@Override
	public String getName() {
		return "RandyWinterClassic26 recipes";
	}
}
