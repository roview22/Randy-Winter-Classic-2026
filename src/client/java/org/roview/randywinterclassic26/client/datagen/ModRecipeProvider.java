package org.roview.randywinterclassic26.client.datagen;

import java.util.concurrent.CompletableFuture;

import net.fabricmc.fabric.api.datagen.v1.FabricPackOutput;
import net.fabricmc.fabric.api.datagen.v1.provider.FabricRecipeProvider;
import net.minecraft.advancements.Advancement;
import net.minecraft.core.HolderLookup;
import net.minecraft.data.recipes.RecipeProvider;
import net.minecraft.data.worldgen.BootstrapContext;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Recipe;

import org.roview.randywinterclassic26.charm.ShrimpFragments;
import org.roview.randywinterclassic26.item.ModItems;

public class ModRecipeProvider extends FabricRecipeProvider {
	public ModRecipeProvider(FabricPackOutput output, CompletableFuture<HolderLookup.Provider> registriesFuture) {
		super(output, registriesFuture);
	}

	@Override
	protected RecipeProvider createRecipeProvider(HolderLookup.Provider registries, BootstrapContext<Recipe<?>> recipes,
			BootstrapContext<Advancement> advancements) {
		return new RecipeProvider(recipes, advancements) {
			private CharmRecipeBuilder charm(Item charm) {
				return new CharmRecipeBuilder(charm, this::tag);
			}

			@Override
			public void buildRecipes() {
				// Charm recipes (CharmRecipe), crafted by clicking the charm in the Charms menu with the ingredients in
				// your inventory. Crafting adds the charm to your collection; each charm can be crafted once. The grid
				// shape is what the menu's recipe preview shows.
				// Families: Basic (Uncommon) = early game; normal (Rare) = mid-game items and the Basic charm in your
				// collection; Super (Epic) = boss or treasure loot and the normal charm. The lower tier isn't used up.
				// Shrimp Charm (Mythic): no items. All four Shrimp Fragments, and every other charm in the collection.
				CharmRecipeBuilder shrimp = this.charm(ModItems.SHRIMP_CHARM);
				ShrimpFragments.ALL.forEach(shrimp::requires);
				shrimp.requiresEveryOtherCharm();
				shrimp.save(this.output);


				// Growth Charm (Common): bone block, saplings (any kind), moss.
				this.charm(ModItems.GROWTH_CHARM)
						.pattern("MSM")
						.pattern("SBS")
						.pattern("MSM")
						.define('M', Items.MOSS_BLOCK)
						.define('S', ItemTags.SAPLINGS)
						.define('B', Items.BONE_BLOCK)
						.save(this.output);

				// Basic Mining Charm: iron pickaxe, iron blocks, coal blocks.
				this.charm(ModItems.BASIC_MINING_CHARM)
						.pattern("CIC")
						.pattern("IPI")
						.pattern("CIC")
						.define('C', Items.COAL_BLOCK)
						.define('I', Items.IRON_BLOCK)
						.define('P', Items.IRON_PICKAXE)
						.save(this.output);

				// Super Mining Charm: Basic Mining Charm, Nether Star, netherite ingots.
				this.charm(ModItems.SUPER_MINING_CHARM)
						.pattern("NSN")
						.pattern("N N")
						.define('N', Items.NETHERITE_INGOT)
						.define('S', Items.NETHER_STAR)
						.requires(ModItems.BASIC_MINING_CHARM)
						.save(this.output);

				// Lucky: gold block, two rabbit feet, emeralds.
				this.charm(ModItems.BASIC_LUCK_CHARM)
						.pattern("ERE")
						.pattern("EGE")
						.pattern("ERE")
						.define('E', Items.EMERALD)
						.define('R', Items.RABBIT_FOOT)
						.define('G', Items.GOLD_BLOCK)
						.save(this.output);

				// Dream Luck: Lucky, Heart of the Sea, deepslate emerald ore (Silk Touch), gold blocks.
				this.charm(ModItems.SUPER_LUCK_CHARM)
						.pattern("GHG")
						.pattern("GDG")
						.define('G', Items.GOLD_BLOCK)
						.define('H', Items.HEART_OF_THE_SEA)
						.define('D', Items.DEEPSLATE_EMERALD_ORE)
						.requires(ModItems.BASIC_LUCK_CHARM)
						.save(this.output);

				// The Rival (Legendary): echo shards, rabbit feet, sugar, Music Disc Pigstep and a Nether Star.
				this.charm(ModItems.RIVAL_CHARM)
						.pattern("LRE")
						.pattern("SND")
						.pattern("ERE")
						.define('D', Items.MUSIC_DISC_PIGSTEP)
						.define('E', Items.ECHO_SHARD)
						.define('R', Items.RABBIT_FOOT)
						.define('S', Items.SUGAR)
						.define('N', Items.NETHER_STAR)
						.define('L', Items.LIGHTNING_ROD.weathering().unaffected())
						.save(this.output);

				// Basic Strength Charm: iron sword, iron blocks, blaze powder.
				this.charm(ModItems.BASIC_STRENGTH_CHARM)
						.pattern("BIB")
						.pattern("ISI")
						.pattern("BIB")
						.define('B', Items.BLAZE_POWDER)
						.define('I', Items.IRON_BLOCK)
						.define('S', Items.IRON_SWORD)
						.save(this.output);

				// Basic Resistance Charm: iron chestplate, iron blocks, obsidian.
				this.charm(ModItems.BASIC_RESISTANCE_CHARM)
						.pattern("OIO")
						.pattern("ICI")
						.pattern("OIO")
						.define('O', Items.OBSIDIAN)
						.define('I', Items.IRON_BLOCK)
						.define('C', Items.IRON_CHESTPLATE)
						.save(this.output);

				// Super Resistance Charm: Basic Resistance Charm, Totem of Undying, shulker shells.
				this.charm(ModItems.SUPER_RESISTANCE_CHARM)
						.pattern("SUS")
						.pattern("S S")
						.define('S', Items.SHULKER_SHELL)
						.define('U', Items.TOTEM_OF_UNDYING)
						.requires(ModItems.BASIC_RESISTANCE_CHARM)
						.save(this.output);

				// Basic Health Charm: golden apple, gold ingots, glistering melon slices.
				this.charm(ModItems.BASIC_HEALTH_CHARM)
						.pattern("MGM")
						.pattern("GAG")
						.pattern("MGM")
						.define('M', Items.GLISTERING_MELON_SLICE)
						.define('G', Items.GOLD_INGOT)
						.define('A', Items.GOLDEN_APPLE)
						.save(this.output);

				// Super Health Charm: Basic Health Charm, Enchanted Golden Apple (treasure loot), a Wither Skeleton Skull, gold blocks.
				this.charm(ModItems.SUPER_HEALTH_CHARM)
						.pattern("GEG")
						.pattern("GSG")
						.define('S', Items.WITHER_SKELETON_SKULL)
						.define('G', Items.GOLD_BLOCK)
						.define('E', Items.ENCHANTED_GOLDEN_APPLE)
						.requires(ModItems.BASIC_HEALTH_CHARM)
						.save(this.output);

				// Phoenix Charm (Legendary): Enchanted Golden Apple, two Totems of Undying, two Dried Ghasts, blaze rods.
				this.charm(ModItems.PHOENIX_CHARM)
						.pattern("BTB")
						.pattern("GEG")
						.pattern("BTB")
						.define('B', Items.BLAZE_ROD)
						.define('T', Items.TOTEM_OF_UNDYING)
						.define('G', Items.DRIED_GHAST)
						.define('E', Items.ENCHANTED_GOLDEN_APPLE)
						.save(this.output);

				// Heartbeam Charm (Legendary): End Crystals, a Heavy Core in the middle, four redstone blocks.
				// Icarus' Charm (Legendary): feathers, an elytra, honeycomb wax, phantom membranes and a Nether Star.
				this.charm(ModItems.ICARUS_CHARM)
						.pattern("FEF")
						.pattern("PSP")
						.pattern("RHR")
						.define('R', Items.RESIN_CLUMP)
						.define('F', Items.FEATHER)
						.define('E', Items.ELYTRA)
						.define('H', Items.HONEYCOMB)
						.define('P', Items.PHANTOM_MEMBRANE)
						.define('S', Items.NETHER_STAR)
						.save(this.output);

				this.charm(ModItems.HEARTBEAM_CHARM)
						.pattern("RCR")
						.pattern("CHC")
						.pattern("RCR")
						.define('H', Items.HEAVY_CORE)
						.define('R', Items.REDSTONE_BLOCK)
						.define('C', Items.END_CRYSTAL)
						.save(this.output);

				// Basic Map Charm: empty map, compass, paper, copper.
				this.charm(ModItems.BASIC_MAP_CHARM)
						.pattern("PCP")
						.pattern("CXC")
						.pattern("PMP")
						.define('P', Items.PAPER)
						.define('C', Items.COPPER_INGOT)
						.define('X', Items.COMPASS)
						.define('M', Items.MAP)
						.save(this.output);

				// Super Map Charm: recovery compass, echo shards, gold blocks.
				this.charm(ModItems.SUPER_MAP_CHARM)
						.pattern("GEG")
						.pattern("ERE")
						.pattern("GEG")
						.define('G', Items.GOLD_BLOCK)
						.define('E', Items.ECHO_SHARD)
						.define('R', Items.RECOVERY_COMPASS)
						.requires(ModItems.BASIC_MAP_CHARM)
						.save(this.output);

				// Shroud Charm (Rare): glow ink, phantom membranes, black wool.
				this.charm(ModItems.SHROUD_CHARM)
						.pattern("WPW")
						.pattern("IWI")
						.pattern("WPW")
						.define('W', Items.WOOL.black())
						.define('P', Items.PHANTOM_MEMBRANE)
						.define('I', Items.GLOW_INK_SAC)
						.save(this.output);

				// Invisibility Charm (Epic): a Nether Star, phantom membranes, fermented spider eyes.
				this.charm(ModItems.INVISIBILITY_CHARM)
						.pattern("FPF")
						.pattern("PSP")
						.pattern("FPF")
						.define('F', Items.FERMENTED_SPIDER_EYE)
						.define('P', Items.PHANTOM_MEMBRANE)
						.define('S', Items.CREAKING_HEART)
						.save(this.output);

				// X-Ray Charm (Epic): a spyglass, echo shards, spectral arrows.
				this.charm(ModItems.XRAY_CHARM)
						.pattern("AEA")
						.pattern("ESE")
						.pattern("AEA")
						.define('A', Items.SPECTRAL_ARROW)
						.define('E', Items.ECHO_SHARD)
						.define('S', Items.SPYGLASS)
						.save(this.output);

				// Mimic Charm (Rare): ender pearls, fermented spider eyes, an eye of ender.
				this.charm(ModItems.MIMIC_CHARM)
						.pattern("PFP")
						.pattern("FEF")
						.pattern("PFP")
						.define('P', Items.ENDER_PEARL)
						.define('F', Items.FERMENTED_SPIDER_EYE)
						.define('E', Items.ENDER_EYE)
						.save(this.output);

				// Necromancer Charm (Epic): an Ominous Trial Key, phantom membranes, a Wither Rose, bone blocks.
				this.charm(ModItems.NECROMANCER_CHARM)
						.pattern("BPB")
						.pattern("PWP")
						.pattern("BKB")
						.define('B', Items.BONE_BLOCK)
						.define('P', Items.PHANTOM_MEMBRANE)
						.define('W', Items.WITHER_ROSE)
						.define('K', Items.OMINOUS_TRIAL_KEY)
						.save(this.output);

				// Prop Charm (Epic): shulker shells, obsidian, an echo shard.
				this.charm(ModItems.PROP_CHARM)
						.pattern("SOS")
						.pattern("OEO")
						.pattern("SOS")
						.define('S', Items.SHULKER_SHELL)
						.define('O', Items.OBSIDIAN)
						.define('E', Items.ECHO_SHARD)
						.save(this.output);

				// Ironclad Charm (Uncommon): iron ingots, a carved pumpkin, a village bell.
				this.charm(ModItems.IRONCLAD_CHARM)
						.pattern("IPI")
						.pattern("IBI")
						.pattern("III")
						.define('I', Items.IRON_INGOT)
						.define('P', Items.CARVED_PUMPKIN)
						.define('B', Items.BELL)
						.save(this.output);

				// Wolfpack Charm (Rare): bones, raw beef, wolf armor.
				this.charm(ModItems.WOLFPACK_CHARM)
						.pattern("BMB")
						.pattern("MSM")
						.pattern("BMB")
						.define('B', Items.BONE)
						.define('M', Items.BEEF)
						.define('S', Items.WOLF_ARMOR)
						.save(this.output);

				// Portal Charm (Epic): crying obsidian, eyes of ender, an echo shard.
				this.charm(ModItems.PORTAL_CHARM)
						.pattern("COC")
						.pattern("EDE")
						.pattern("COC")
						.define('C', Items.CRYING_OBSIDIAN)
						.define('O', Items.ENDER_PEARL)
						.define('E', Items.ENDER_EYE)
						.define('D', Items.ECHO_SHARD)
						.save(this.output);

				// Hat Charm (Common): black wool crown, red wool band, leather brim.
				this.charm(ModItems.HAT_CHARM)
						.pattern("BBB")
						.pattern("RRR")
						.pattern("LLL")
						.define('B', Items.WOOL.black())
						.define('R', Items.WOOL.red())
						.define('L', Items.LEATHER)
						.save(this.output);

				// Toothbrush Charm (Common): bone meal, string bristles, a stick.
				this.charm(ModItems.TOOTHBRUSH_CHARM)
						.pattern("MTM")
						.pattern(" S ")
						.pattern(" S ")
						.define('M', Items.BONE_MEAL)
						.define('T', Items.STRING)
						.define('S', Items.STICK)
						.save(this.output);

				// Zoom Charm (Common): glass, iron, a spyglass.
				this.charm(ModItems.ZOOM_CHARM)
						.pattern("GIG")
						.pattern("ISI")
						.pattern("GIG")
						.define('G', Items.GLASS)
						.define('I', Items.IRON_INGOT)
						.define('S', Items.SPYGLASS)
						.save(this.output);

				// Double Jump Charm (Uncommon): feathers, slime balls, an iron ingot.
				this.charm(ModItems.WINGS_CHARM)
						.pattern("FSF")
						.pattern("SIS")
						.pattern("FSF")
						.define('F', Items.FEATHER)
						.define('S', Items.SLIME_BALL)
						.define('I', Items.IRON_INGOT)
						.save(this.output);

				// Double Double Jump Charm (Rare): breeze rods, slime balls, feathers; requires Double Jump.
				this.charm(ModItems.DOUBLE_DOUBLE_JUMP_CHARM)
						.pattern("FBF")
						.pattern("SBS")
						.pattern("FBF")
						.define('F', Items.FEATHER)
						.define('B', Items.BREEZE_ROD)
						.define('S', Items.SLIME_BALL)
						.requires(ModItems.WINGS_CHARM)
						.save(this.output);

				// Keepsake Charm (Rare): an ender chest, gold and armadillo scutes.
				this.charm(ModItems.KEEPSAKE_CHARM)
						.pattern("LGL")
						.pattern("GEG")
						.pattern("LGL")
						.define('L', Items.ARMADILLO_SCUTE)
						.define('G', Items.GOLD_INGOT)
						.define('E', Items.ENDER_CHEST)
						.save(this.output);

				// Remembrance Charm (Common): a compass, bones and iron.
				this.charm(ModItems.REMEMBRANCE_CHARM)
						.pattern("IBI")
						.pattern("BCB")
						.pattern("IBI")
						.define('I', Items.IRON_INGOT)
						.define('B', Items.BONE)
						.define('C', Items.COMPASS)
						.save(this.output);

				// Enderman (Legendary): ender pearls, dragon's breath and a Nether Star.
				this.charm(ModItems.ENDERMAN_CHARM)
						.pattern("HDP")
						.pattern("DSD")
						.pattern("CDC")
						.define('C', Items.CHORUS_FRUIT)
						.define('H', Items.DRAGON_HEAD)
						.define('P', Items.ENDER_PEARL)
						.define('D', Items.DRAGON_BREATH)
						.define('S', Items.NETHER_STAR)
						.save(this.output);

				// Reach, Tiny and Giant (Rare).
				this.charm(ModItems.REACH_CHARM)
						.pattern("SES")
						.pattern("EHE")
						.pattern("SES")
						.define('S', Items.STICKY_PISTON)
						.define('E', Items.ENDER_EYE)
						.define('H', Items.HEART_OF_THE_SEA)
						.save(this.output);

				this.charm(ModItems.TINY_CHARM)
						.pattern("BHB")
						.pattern("HBH")
						.pattern("BHB")
						.define('B', Items.BROWN_MUSHROOM_BLOCK)
						.define('H', Items.RABBIT_HIDE)
						.save(this.output);

				this.charm(ModItems.GIANT_CHARM)
						.pattern("RSR")
						.pattern("SRS")
						.pattern("RSR")
						.define('R', Items.RED_MUSHROOM_BLOCK)
						.define('S', Items.SLIME_BLOCK)
						.save(this.output);

				// Satiety, Tide, Infinity, Veinminer, Ender Chest and the Satchels.
				this.charm(ModItems.SATIETY_CHARM)
						.pattern("BGB")
						.pattern("GCG")
						.pattern("BGB")
						.define('B', Items.GLOW_BERRIES)
						.define('G', Items.GOLDEN_CARROT)
						.define('C', Items.NETHERITE_HOE)
						.requires(ModItems.HEARTH_CHARM)
						.save(this.output);

				this.charm(ModItems.TIDE_CHARM)
						.pattern("PNP")
						.pattern("NHN")
						.pattern("PNP")
						.define('P', Items.SPONGE)
						.define('N', Items.NAUTILUS_SHELL)
						.define('H', Items.HEART_OF_THE_SEA)
						.save(this.output);

				this.charm(ModItems.INFINITY_CHARM)
						.pattern("BLB")
						.pattern("LSL")
						.pattern("BLB")
						.define('B', Items.EXPERIENCE_BOTTLE)
						.define('L', Items.LAPIS_BLOCK)
						.define('S', Items.NETHER_STAR)
						.save(this.output);

				this.charm(ModItems.VEINMINER_CHARM)
						.pattern("ADR")
						.pattern("IPI")
						.pattern("RDA")
						.define('A', Items.ANCIENT_DEBRIS)
						.define('R', Items.REDSTONE_BLOCK)
						.define('D', Items.DIAMOND)
						.define('I', Items.IRON_AXE)
						.define('P', Items.DIAMOND_PICKAXE)
						.save(this.output);

				this.charm(ModItems.ENDER_CHEST_CHARM)
						.pattern("OEO")
						.pattern("ECE")
						.pattern("OEO")
						.define('O', Items.OBSIDIAN)
						.define('E', Items.ENDER_PEARL)
						.define('C', Items.ENDER_CHEST)
						.save(this.output);

				this.charm(ModItems.BASIC_SATCHEL_CHARM)
						.pattern("SLS")
						.pattern("LCL")
						.pattern("LLL")
						.define('S', Items.TURTLE_SCUTE)
						.define('L', Items.LEATHER)
						.define('C', Items.CHEST)
						.save(this.output);

				this.charm(ModItems.SUPER_SATCHEL_CHARM)
						.pattern("SDS")
						.pattern("DED")
						.pattern("SDS")
						.define('S', Items.SHULKER_SHELL)
						.define('D', Items.DIAMOND_BLOCK)
						.define('E', Items.ENDER_CHEST)
						.requires(ModItems.BASIC_SATCHEL_CHARM)
						.save(this.output);

				// Snowstorm Charm (Uncommon): powder snow bucket, snow blocks, packed ice.
				this.charm(ModItems.SNOWSTORM_CHARM)
						.pattern("ISI")
						.pattern("SPS")
						.pattern("ISI")
						.define('I', Items.PACKED_ICE)
						.define('S', Items.SNOW_BLOCK)
						.define('P', Items.POWDER_SNOW_BUCKET)
						.save(this.output);

				// Homing Charm (Epic): lodestone, spectral arrows, eyes of ender.
				this.charm(ModItems.HOMING_CHARM)
						.pattern("EAE")
						.pattern("ALA")
						.pattern("EAE")
						.define('E', Items.ENDER_EYE)
						.define('A', Items.SPECTRAL_ARROW)
						.define('L', Items.LODESTONE)
						.save(this.output);

				// Explosive Arrow Charm (Epic): End Crystal, TNT, wind charges.
				this.charm(ModItems.EXPLOSIVE_ARROW_CHARM)
						.pattern("FTF")
						.pattern("TCT")
						.pattern("FTF")
						.define('F', Items.WIND_CHARGE)
						.define('T', Items.TNT)
						.define('C', Items.END_CRYSTAL)
						.save(this.output);

					// Quiver Charm (Common): a bow, two arrows, two string.
				this.charm(ModItems.QUIVER_CHARM)
						.pattern(" A ")
						.pattern("SBS")
						.pattern(" A ")
						.define('S', Items.STRING)
						.define('A', Items.ARROW)
						.define('B', Items.BOW)
						.save(this.output);

				// Magnet Charm (Common): compass, iron ingots, redstone.
				this.charm(ModItems.MAGNET_CHARM)
						.pattern("RIR")
						.pattern("ICI")
						.pattern("RIR")
						.define('R', Items.REDSTONE)
						.define('I', Items.IRON_INGOT)
						.define('C', Items.COMPASS)
						.save(this.output);

				// Night Eye Charm (Common): golden carrot, glow ink sacs, glowstone dust.
				this.charm(ModItems.NIGHT_EYE_CHARM)
						.pattern("DGD")
						.pattern("GCG")
						.pattern("DGD")
						.define('D', Items.GLOWSTONE_DUST)
						.define('G', Items.GLOW_INK_SAC)
						.define('C', Items.GOLDEN_CARROT)
						.save(this.output);

				// Feather Charm (Common): leather, feathers.
				this.charm(ModItems.FEATHER_CHARM)
						.pattern("FFF")
						.pattern("FLF")
						.pattern("FFF")
						.define('F', Items.FEATHER)
						.define('L', Items.LEATHER)
						.save(this.output);

				// Gill Charm (Common): pufferfish, kelp, prismarine shards.
				this.charm(ModItems.GILL_CHARM)
						.pattern("SKS")
						.pattern("KPK")
						.pattern("SKS")
						.define('S', Items.PRISMARINE_SHARD)
						.define('K', Items.KELP)
						.define('P', Items.PUFFERFISH)
						.save(this.output);

				// Hearth Charm (Common): campfire, bread, hay bales.
				this.charm(ModItems.HEARTH_CHARM)
						.pattern("HBH")
						.pattern("BCB")
						.pattern("HBH")
						.define('H', Items.HAY_BLOCK)
						.define('B', Items.BREAD)
						.define('C', Items.CAMPFIRE)
						.save(this.output);

				// Lantern Charm (Common): lantern, torches, glowstone dust.
				this.charm(ModItems.LANTERN_CHARM)
						.pattern("DTD")
						.pattern("TLT")
						.pattern("DTD")
						.define('D', Items.GLOWSTONE_DUST)
						.define('T', Items.TORCH)
						.define('L', Items.LANTERN)
						.save(this.output);

				// Wisdom Charm (Common): book, lapis, amethyst shards.
				this.charm(ModItems.WISDOM_CHARM)
						.pattern("LXL")
						.pattern("XBX")
						.pattern("LXL")
						.define('L', Items.LAPIS_LAZULI)
						.define('X', Items.AMETHYST_SHARD)
						.define('B', Items.BOOK)
						.save(this.output);

				// Angler Charm (Common): fishing rod, cod, string.
				this.charm(ModItems.ANGLER_CHARM)
						.pattern("SCS")
						.pattern("CRC")
						.pattern("SCS")
						.define('S', Items.STRING)
						.define('C', Items.COD)
						.define('R', Items.FISHING_ROD)
						.save(this.output);


				// Sprinter Charm (Common): leather boots, sugar.
				this.charm(ModItems.SPRINTER_CHARM)
						.pattern("SSS")
						.pattern("SBS")
						.pattern("SSS")
						.define('S', Items.SUGAR)
						.define('B', Items.LEATHER_BOOTS)
						.save(this.output);

				// Super Strength Charm: Basic Strength Charm, an Ominous Trial Key, netherite ingots.
				this.charm(ModItems.SUPER_STRENGTH_CHARM)
						.pattern("NHN")
						.pattern("N N")
						.define('N', Items.NETHERITE_INGOT)
						.define('H', Items.OMINOUS_TRIAL_KEY)
						.requires(ModItems.BASIC_STRENGTH_CHARM)
						.save(this.output);

				// Pure recipes: the same charm made Pure (0 notches, worn in a pure slot). Eight Dragon's Breath around
				// one flower, a different flower for each charm (ModItems.PURE_FLOWERS). The charm must be owned.
				ModItems.PURE_FLOWERS.forEach((charm, flower) -> this.charm(charm)
						.pure()
						.pattern("DDD")
						.pattern("DFD")
						.pattern("DDD")
						.define('D', Items.DRAGON_BREATH)
						.define('F', flower)
						.save(this.output));
			}
		};
	}

	@Override
	public String getName() {
		return "RandyWinterClassic26 recipes";
	}
}
