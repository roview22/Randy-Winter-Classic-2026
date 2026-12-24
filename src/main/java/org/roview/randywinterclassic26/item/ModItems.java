package org.roview.randywinterclassic26.item;

import static net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation.ADD_MULTIPLIED_BASE;
import static net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL;
import static net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation.ADD_VALUE;

import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Stream;
import net.minecraft.world.item.Items;

import net.fabricmc.fabric.api.creativetab.v1.CreativeModeTabEvents;
import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.EquipmentSlotGroup;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.component.ItemAttributeModifiers;

import org.roview.randywinterclassic26.RandyWinterClassic26;
import org.roview.randywinterclassic26.charm.CharmItem;
import org.roview.randywinterclassic26.charm.CharmRarity;

public final class ModItems {
	/**
	 * Mythic charm. Equipped, it turns the player into a Viltrumite: the stats below,
	 * plus flight (ViltrumitePower / ViltrumiteFlight).
	 */
	public static final ResourceKey<Item> SHRIMP_CHARM_KEY = key("shrimp_charm");
	public static final Item SHRIMP_CHARM = register(SHRIMP_CHARM_KEY,
			properties -> new CharmItem(properties, CharmRarity.MYTHIC, viltrumiteAttributes(),
					List.of("tooltip.randywinterclassic26.perk.flight", "tooltip.randywinterclassic26.perk.viltrumite_might",
					"tooltip.randywinterclassic26.perk.viltrumite_tough", "tooltip.randywinterclassic26.perk.flight.hint",
					"tooltip.randywinterclassic26.perk.moves.hint")),
			new Item.Properties());

	// Families follow one naming convention: Basic X (Uncommon) -> Super X (Epic).
	// Super X needs Basic X in your collection (ModRecipeProvider).

	// Mining (MiningPower)
	/** Uncommon: mines 2.5x faster. */
	public static final Item BASIC_MINING_CHARM = charm("basic_mining_charm", CharmRarity.UNCOMMON,
			new Stats("basic_mining_charm").add(Attributes.BLOCK_BREAK_SPEED, "mining", 1.5, ADD_MULTIPLIED_BASE),
			List.of());
	/** Epic: insta-mines every block, with Silk Touch. */
	public static final Item SUPER_MINING_CHARM = charm("super_mining_charm", CharmRarity.EPIC, new Stats("super_mining_charm"),
			List.of("tooltip.randywinterclassic26.perk.insta_mine", "tooltip.randywinterclassic26.perk.silk_touch"));

	// Luck (LuckPower): Fortune on blocks, Looting on mobs, plus the Luck stat (fishing)
	public static final Item BASIC_LUCK_CHARM = charm("basic_luck_charm", CharmRarity.UNCOMMON,
			new Stats("basic_luck_charm").add(Attributes.LUCK, "luck", 1.0, ADD_VALUE),
			List.of("tooltip.randywinterclassic26.perk.basic_fortune", "tooltip.randywinterclassic26.perk.basic_looting", "tooltip.randywinterclassic26.perk.fortune.hint"));
	public static final Item SUPER_LUCK_CHARM = charm("super_luck_charm", CharmRarity.EPIC,
			new Stats("super_luck_charm").add(Attributes.LUCK, "luck", 6.0, ADD_VALUE),
			List.of("tooltip.randywinterclassic26.perk.super_fortune", "tooltip.randywinterclassic26.perk.super_looting", "tooltip.randywinterclassic26.perk.fortune.hint"));

	/** The speedster (RivalPower): gears up to 70 blocks a second and phasing. Mortal otherwise. */
	public static final Item RIVAL_CHARM = charm("rival_charm", CharmRarity.LEGENDARY,
			new Stats("rival_charm")
					.add(Attributes.MOVEMENT_SPEED, "speed", 1.0, ADD_MULTIPLIED_BASE)
					.add(Attributes.STEP_HEIGHT, "step", 0.5, ADD_VALUE)
					.add(Attributes.ATTACK_SPEED, "attack_speed", 1.0, ADD_MULTIPLIED_BASE)
					.add(Attributes.BLOCK_BREAK_SPEED, "mining", 1.0, ADD_MULTIPLIED_BASE)
					.add(Attributes.MOVEMENT_EFFICIENCY, "efficiency", 1.0, ADD_VALUE)
					.add(Attributes.FALL_DAMAGE_MULTIPLIER, "no_fall_damage", -1.0, ADD_MULTIPLIED_TOTAL),
			List.of("tooltip.randywinterclassic26.perk.rival_run", "tooltip.randywinterclassic26.perk.rival_powers",
					"tooltip.randywinterclassic26.perk.rival.hint"));

	// Strength: pure combat stats
	public static final Item BASIC_STRENGTH_CHARM = charm("basic_strength_charm", CharmRarity.UNCOMMON,
			new Stats("basic_strength_charm")
					.add(Attributes.ATTACK_DAMAGE, "damage", 2.0, ADD_VALUE)
					.add(Attributes.ATTACK_KNOCKBACK, "knockback", 0.5, ADD_VALUE),
			List.of());
	public static final Item SUPER_STRENGTH_CHARM = charm("super_strength_charm", CharmRarity.EPIC,
			new Stats("super_strength_charm")
					.add(Attributes.ATTACK_DAMAGE, "damage", 7.0, ADD_VALUE)
					.add(Attributes.ATTACK_KNOCKBACK, "knockback", 2.0, ADD_VALUE)
					.add(Attributes.KNOCKBACK_RESISTANCE, "knockback_resistance", 0.5, ADD_VALUE)
					.add(Attributes.SWEEPING_DAMAGE_RATIO, "sweeping", 0.5, ADD_VALUE),
			List.of());

	// Resistance (ResistancePower): less damage taken, extra hearts; Super is fireproof
	public static final Item BASIC_RESISTANCE_CHARM = charm("basic_resistance_charm", CharmRarity.UNCOMMON, new Stats("basic_resistance_charm"),
			List.of("tooltip.randywinterclassic26.perk.basic_resistance"));
	public static final Item SUPER_RESISTANCE_CHARM = charm("super_resistance_charm", CharmRarity.EPIC,
			new Stats("super_resistance_charm").add(Attributes.MAX_HEALTH, "health", 8.0, ADD_VALUE),
			List.of("tooltip.randywinterclassic26.perk.super_resistance", "tooltip.randywinterclassic26.perk.fireproof"));

	// Health (HealthPower): extra hearts; Super also regenerates
	public static final Item BASIC_HEALTH_CHARM = charm("basic_health_charm", CharmRarity.UNCOMMON,
			new Stats("basic_health_charm").add(Attributes.MAX_HEALTH, "health", 8.0, ADD_VALUE),
			List.of());
	public static final Item SUPER_HEALTH_CHARM = charm("super_health_charm", CharmRarity.EPIC,
			new Stats("super_health_charm").add(Attributes.MAX_HEALTH, "health", 24.0, ADD_VALUE),
			List.of("tooltip.randywinterclassic26.perk.super_regen"));

	// Common charms (1 notch): small conveniences that never decide a fight (CommonPowers).
	public static final Item QUIVER_CHARM = charm("quiver_charm", CharmRarity.COMMON, new Stats("quiver_charm"),
			List.of("tooltip.randywinterclassic26.perk.quiver"));
	public static final Item MAGNET_CHARM = charm("magnet_charm", CharmRarity.COMMON, new Stats("magnet_charm"),
			List.of("tooltip.randywinterclassic26.perk.magnet"));
	public static final Item NIGHT_EYE_CHARM = charm("night_eye_charm", CharmRarity.COMMON, new Stats("night_eye_charm"),
			List.of("tooltip.randywinterclassic26.perk.night_eye"));
	public static final Item FEATHER_CHARM = charm("feather_charm", CharmRarity.COMMON,
			new Stats("feather_charm").add(Attributes.FALL_DAMAGE_MULTIPLIER, "fall", -0.5, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL),
			List.of());
	public static final Item GILL_CHARM = charm("gill_charm", CharmRarity.COMMON,
			new Stats("gill_charm")
					.add(Attributes.OXYGEN_BONUS, "oxygen", 2.0, ADD_VALUE)
					.add(Attributes.SUBMERGED_MINING_SPEED, "submerged_mining", 0.8, ADD_VALUE),
			List.of());
	public static final Item HEARTH_CHARM = charm("hearth_charm", CharmRarity.COMMON, new Stats("hearth_charm"),
			List.of("tooltip.randywinterclassic26.perk.hearth"));
	public static final Item LANTERN_CHARM = charm("lantern_charm", CharmRarity.COMMON, new Stats("lantern_charm"),
			List.of("tooltip.randywinterclassic26.perk.lantern"));
	public static final Item WISDOM_CHARM = charm("wisdom_charm", CharmRarity.COMMON, new Stats("wisdom_charm"),
			List.of("tooltip.randywinterclassic26.perk.wisdom"));
	public static final Item ANGLER_CHARM = charm("angler_charm", CharmRarity.COMMON,
			new Stats("angler_charm").add(Attributes.LUCK, "luck", 1.0, ADD_VALUE),
			List.of("tooltip.randywinterclassic26.perk.angler"));
	public static final Item SPRINTER_CHARM = charm("sprinter_charm", CharmRarity.COMMON, new Stats("sprinter_charm"),
			List.of("tooltip.randywinterclassic26.perk.sprinter"));

	/** Common charm (1 notch): hold the zoom key to look further (ZoomClient). */
	public static final Item ZOOM_CHARM = charm("zoom_charm", CharmRarity.COMMON, new Stats("zoom_charm"),
			List.of("tooltip.randywinterclassic26.perk.zoom"));

	/** Common charm (1 notch): right-click with an empty hand for infinite bone meal (GrowthPower). */
	public static final Item GROWTH_CHARM = charm("growth_charm", CharmRarity.COMMON, new Stats("growth_charm"),
			List.of("tooltip.randywinterclassic26.perk.growth", "tooltip.randywinterclassic26.perk.growth.hint"));

	/** Uncommon: one extra jump in mid-air, which restarts the fall (DoubleJumpPower). */
	public static final Item WINGS_CHARM = charm("wings_charm", CharmRarity.UNCOMMON, new Stats("wings_charm"),
			List.of("tooltip.randywinterclassic26.perk.double_jump", "tooltip.randywinterclassic26.perk.double_jump.hint"));

	/** Rare: three mid-air jumps. Upgrades the Double Jump Charm (wings_charm), and only one of the two is worn. */
	public static final Item DOUBLE_DOUBLE_JUMP_CHARM = charm("double_double_jump_charm", CharmRarity.RARE,
			new Stats("double_double_jump_charm"),
			List.of("tooltip.randywinterclassic26.perk.double_double_jump", "tooltip.randywinterclassic26.perk.double_double_jump.hint"));

	/** Rare: dying keeps your inventory and experience (KeepsakeMixin, KeepsakeRespawnMixin). */
	public static final Item KEEPSAKE_CHARM = charm("keepsake_charm", CharmRarity.RARE, new Stats("keepsake_charm"),
			List.of("tooltip.randywinterclassic26.perk.keepsake"));

	/** Common: a trail to where you last died (DeathGuidePower). */
	public static final Item REMEMBRANCE_CHARM = charm("remembrance_charm", CharmRarity.COMMON, new Stats("remembrance_charm"),
			List.of("tooltip.randywinterclassic26.perk.remembrance"));
	/** Legendary: teleport to the block you look at (EndermanPower). */
	public static final Item ENDERMAN_CHARM = charm("enderman_charm", CharmRarity.LEGENDARY, new Stats("enderman_charm"),
			List.of("tooltip.randywinterclassic26.perk.enderman", "tooltip.randywinterclassic26.perk.enderman.hint",
					"tooltip.randywinterclassic26.perk.enderman.waypoints.hint"));

	/** Epic: triple reach, for blocks and attacks. */
	public static final Item REACH_CHARM = charm("reach_charm", CharmRarity.EPIC,
			new Stats("reach_charm").add(Attributes.BLOCK_INTERACTION_RANGE, "blocks", 2.0, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL)
					.add(Attributes.ENTITY_INTERACTION_RANGE, "entities", 2.0, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL),
			List.of());
	/** Rare: an eighth of the size (SizePower). Quick, but fragile and weak. */
	public static final Item TINY_CHARM = charm("tiny_charm", CharmRarity.RARE,
			new Stats("tiny_charm").add(Attributes.MOVEMENT_SPEED, "speed", 0.3, AttributeModifier.Operation.ADD_MULTIPLIED_BASE)
					.add(Attributes.MAX_HEALTH, "health", -10.0, AttributeModifier.Operation.ADD_VALUE)
					.add(Attributes.ATTACK_DAMAGE, "damage", -0.5, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL),
			List.of("tooltip.randywinterclassic26.perk.tiny"));
	/** Rare: as big as the Giant mob (SizePower). Tough and hard-hitting. */
	public static final Item GIANT_CHARM = charm("giant_charm", CharmRarity.RARE,
			new Stats("giant_charm").add(Attributes.MAX_HEALTH, "health", 20.0, AttributeModifier.Operation.ADD_VALUE)
					.add(Attributes.ATTACK_DAMAGE, "damage", 6.0, AttributeModifier.Operation.ADD_VALUE)
					.add(Attributes.STEP_HEIGHT, "step", 2.4, AttributeModifier.Operation.ADD_VALUE)
					.add(Attributes.JUMP_STRENGTH, "jump", 0.2, AttributeModifier.Operation.ADD_VALUE)
					.add(Attributes.SAFE_FALL_DISTANCE, "fall", 10.0, AttributeModifier.Operation.ADD_VALUE),
			List.of("tooltip.randywinterclassic26.perk.giant", "tooltip.randywinterclassic26.perk.giant_stats"));

	/** Rare: never hungry (SatietyPower). Upgrades the Hearth Charm, and only one of the two is worn. */
	public static final Item SATIETY_CHARM = charm("satiety_charm", CharmRarity.RARE, new Stats("satiety_charm"),
			List.of("tooltip.randywinterclassic26.perk.satiety"));
	/** Epic: at home in water (TidePower). */
	public static final Item TIDE_CHARM = charm("tide_charm", CharmRarity.EPIC, new Stats("tide_charm")
					.add(Attributes.WATER_MOVEMENT_EFFICIENCY, "wading", 1.0, AttributeModifier.Operation.ADD_VALUE)
					.add(Attributes.SUBMERGED_MINING_SPEED, "mining", 0.8, AttributeModifier.Operation.ADD_VALUE),
			List.of("tooltip.randywinterclassic26.perk.tide", "tooltip.randywinterclassic26.perk.tide_power"));
	/** Epic: endless experience (InfinityPower). */
	public static final Item INFINITY_CHARM = charm("infinity_charm", CharmRarity.EPIC, new Stats("infinity_charm"),
			List.of("tooltip.randywinterclassic26.perk.infinity", "tooltip.randywinterclassic26.perk.infinity.hint"));
	/** Rare: whole veins and trees (VeinminerPower). */
	public static final Item VEINMINER_CHARM = charm("veinminer_charm", CharmRarity.RARE, new Stats("veinminer_charm"),
			List.of("tooltip.randywinterclassic26.perk.veinminer", "tooltip.randywinterclassic26.perk.veinminer.hint"));
	/** Uncommon: the ender chest from your inventory (EnderChestPower). */
	public static final Item ENDER_CHEST_CHARM = charm("ender_chest_charm", CharmRarity.UNCOMMON, new Stats("ender_chest_charm"),
			List.of("tooltip.randywinterclassic26.perk.ender_chest"));
	/** Uncommon: 18 more slots (SatchelPower). */
	public static final Item BASIC_SATCHEL_CHARM = charm("basic_satchel_charm", CharmRarity.UNCOMMON, new Stats("basic_satchel_charm"),
			List.of("tooltip.randywinterclassic26.perk.basic_satchel", "tooltip.randywinterclassic26.perk.satchel.hint"));
	/** Epic: 54 more slots. */
	public static final Item SUPER_SATCHEL_CHARM = charm("super_satchel_charm", CharmRarity.EPIC, new Stats("super_satchel_charm"),
			List.of("tooltip.randywinterclassic26.perk.super_satchel", "tooltip.randywinterclassic26.perk.satchel.hint"));

	/** One less than Epic, so the Super Map Charm fits next to the Enderman Charm (6): 9 notches (WaypointTeleportPower). */
	public static final int SUPER_MAP_NOTCHES = 3;
	// Maps (MapPower): Xaero's minimap; Super adds its world map, waypoints, radar and cave maps
	public static final Item BASIC_MAP_CHARM = charm("basic_map_charm", CharmRarity.UNCOMMON, new Stats("basic_map_charm"),
			List.of("tooltip.randywinterclassic26.perk.minimap"));
	public static final Item SUPER_MAP_CHARM = ((CharmItem) charm("super_map_charm", CharmRarity.EPIC, new Stats("super_map_charm"),
			List.of("tooltip.randywinterclassic26.perk.minimap", "tooltip.randywinterclassic26.perk.world_map",
					"tooltip.randywinterclassic26.perk.waypoints", "tooltip.randywinterclassic26.perk.radar"))).withNotches(SUPER_MAP_NOTCHES);
	/** Rare: other players can't see you on their map radar or locator bar. */
	public static final Item SHROUD_CHARM = charm("shroud_charm", CharmRarity.RARE,
			new Stats("shroud_charm").add(Attributes.WAYPOINT_TRANSMIT_RANGE, "hidden", -1.0, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL),
			List.of("tooltip.randywinterclassic26.perk.shroud", "tooltip.randywinterclassic26.perk.shroud.hint"));

	/** Epic: unseen until you fight (InvisibilityPower); also off the locator bar. */
	public static final Item INVISIBILITY_CHARM = charm("invisibility_charm", CharmRarity.EPIC,
			new Stats("invisibility_charm").add(Attributes.WAYPOINT_TRANSMIT_RANGE, "hidden", -1.0, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL),
			List.of("tooltip.randywinterclassic26.perk.invisibility", "tooltip.randywinterclassic26.perk.invisibility.hint"));
	/** Epic: outlines nearby players and mobs through walls (XrayPower). */
	public static final Item XRAY_CHARM = charm("xray_charm", CharmRarity.EPIC, new Stats("xray_charm"),
			List.of("tooltip.randywinterclassic26.perk.xray", "tooltip.randywinterclassic26.perk.xray.hint"));

	/** Rare: look like the player you're looking at (MorphPower). For hiding, not fighting. */
	public static final Item MIMIC_CHARM = charm("mimic_charm", CharmRarity.RARE, new Stats("mimic_charm"),
			List.of("tooltip.randywinterclassic26.perk.mimic", "tooltip.randywinterclassic26.perk.mimic.hint"));
	/** Epic: look like the block you're looking at, Prop Hunt style (MorphPower). */
	public static final Item PROP_CHARM = charm("prop_charm", CharmRarity.EPIC, new Stats("prop_charm"),
			List.of("tooltip.randywinterclassic26.perk.prop", "tooltip.randywinterclassic26.perk.prop.hint"));
	/** Epic: undead mobs leave you alone and fight for you (NecromancerPower). */
	public static final Item NECROMANCER_CHARM = charm("necromancer_charm", CharmRarity.EPIC, new Stats("necromancer_charm"),
			List.of("tooltip.randywinterclassic26.perk.necromancer", "tooltip.randywinterclassic26.perk.necromancer.hint"));
	/** Epic: a blue and an orange portal, like a portal gun (PortalPower). */
	public static final Item PORTAL_CHARM = charm("portal_charm", CharmRarity.EPIC, new Stats("portal_charm"),
			List.of("tooltip.randywinterclassic26.perk.portal", "tooltip.randywinterclassic26.perk.portal.hint"));

	/** Uncommon: an iron golem comes when you're hurt, every 5 minutes (DefenderPower). */
	public static final Item IRONCLAD_CHARM = charm("ironclad_charm", CharmRarity.UNCOMMON, new Stats("ironclad_charm"),
			List.of("tooltip.randywinterclassic26.perk.ironclad"));
	/** Rare: a tamed wolf for each heart you lose, up to 30 (DefenderPower). */
	public static final Item WOLFPACK_CHARM = charm("wolfpack_charm", CharmRarity.RARE, new Stats("wolfpack_charm"),
			List.of("tooltip.randywinterclassic26.perk.wolfpack"));

	// Silly common charms
	/** Common: a top hat for everyone to see (HatLayer, client only). */
	public static final Item HAT_CHARM = charm("hat_charm", CharmRarity.COMMON, new Stats("hat_charm"),
			List.of("tooltip.randywinterclassic26.perk.hat"));
	/** Common: hold the key to brush your teeth and clear every potion effect (BrushPower). */
	public static final Item TOOTHBRUSH_CHARM = charm("toothbrush_charm", CharmRarity.COMMON, new Stats("toothbrush_charm"),
			List.of("tooltip.randywinterclassic26.perk.toothbrush", "tooltip.randywinterclassic26.perk.toothbrush.hint"));

	// Projectile charms (ProjectilePowers)
	public static final Item SNOWSTORM_CHARM = charm("snowstorm_charm", CharmRarity.UNCOMMON, new Stats("snowstorm_charm"),
			List.of("tooltip.randywinterclassic26.perk.snowstorm"));
	public static final Item HOMING_CHARM = charm("homing_charm", CharmRarity.EPIC, new Stats("homing_charm"),
			List.of("tooltip.randywinterclassic26.perk.homing", "tooltip.randywinterclassic26.perk.homing.hint"));
	public static final Item EXPLOSIVE_ARROW_CHARM = charm("explosive_arrow_charm", CharmRarity.EPIC, new Stats("explosive_arrow_charm"),
			List.of("tooltip.randywinterclassic26.perk.explosive_arrows", "tooltip.randywinterclassic26.perk.explosive_arrows.hint"));

	// Legendary charms (standalone, one of a kind).
	/** Cheat death, recharging every 5 minutes (PhoenixPower). */
	public static final Item PHOENIX_CHARM = charm("phoenix_charm", CharmRarity.LEGENDARY, new Stats("phoenix_charm"),
			List.of("tooltip.randywinterclassic26.perk.rebirth", "tooltip.randywinterclassic26.perk.rebirth_burst", "tooltip.randywinterclassic26.perk.rebirth.hint"));

	/** Fire a red beam from your chest (HeartbeamPower). */
	public static final Item HEARTBEAM_CHARM = charm("heartbeam_charm", CharmRarity.LEGENDARY, new Stats("heartbeam_charm"),
			List.of("tooltip.randywinterclassic26.perk.heartbeam", "tooltip.randywinterclassic26.perk.heartbeam.hint"));

	/** Creative-style flight on borrowed wings: they fail just above the clouds (IcarusPower). */
	public static final Item ICARUS_CHARM = charm("icarus_charm", CharmRarity.LEGENDARY, new Stats("icarus_charm"),
			List.of("tooltip.randywinterclassic26.perk.icarus", "tooltip.randywinterclassic26.perk.icarus_fail",
					"tooltip.randywinterclassic26.perk.icarus.hint"));

	// The Shrimp Charm's four pieces. Never items in play (ShrimpFragments): these exist for names and icons.
	public static final Item SHRIMP_FRAGMENT_HEAD = fragment("shrimp_fragment_head", 1);
	public static final Item SHRIMP_FRAGMENT_SHELL = fragment("shrimp_fragment_shell", 2);
	public static final Item SHRIMP_FRAGMENT_LEGS = fragment("shrimp_fragment_legs", 3);
	public static final Item SHRIMP_FRAGMENT_TAIL = fragment("shrimp_fragment_tail", 4);
	/** Grey art for the fall of the Viltrumite (ShrimpFall): only ever seen in its display entities. */
	public static final Item ASHEN_SHRIMP_CHARM = register(key("ashen_shrimp_charm"), Item::new, new Item.Properties());
	public static final Item ASHEN_SHRIMP_FRAGMENT_HEAD = register(key("ashen_shrimp_fragment_head"), Item::new, new Item.Properties());
	public static final Item ASHEN_SHRIMP_FRAGMENT_SHELL = register(key("ashen_shrimp_fragment_shell"), Item::new, new Item.Properties());
	public static final Item ASHEN_SHRIMP_FRAGMENT_LEGS = register(key("ashen_shrimp_fragment_legs"), Item::new, new Item.Properties());
	public static final Item ASHEN_SHRIMP_FRAGMENT_TAIL = register(key("ashen_shrimp_fragment_tail"), Item::new, new Item.Properties());

	/** Every charm, in the order the Charms menu lists them: by rarity, Common first, the Shrimp Charm last (the sort is stable, so charms of one rarity keep the order they are written in). */
	public static final List<CharmItem> CHARMS = Stream.of(GROWTH_CHARM, QUIVER_CHARM, MAGNET_CHARM, NIGHT_EYE_CHARM, FEATHER_CHARM,
			GILL_CHARM, HEARTH_CHARM, LANTERN_CHARM, WISDOM_CHARM, ANGLER_CHARM, SPRINTER_CHARM, ZOOM_CHARM, REMEMBRANCE_CHARM, HAT_CHARM, TOOTHBRUSH_CHARM,
			BASIC_MINING_CHARM, SUPER_MINING_CHARM, BASIC_LUCK_CHARM, SUPER_LUCK_CHARM,
			BASIC_STRENGTH_CHARM, SUPER_STRENGTH_CHARM,
			BASIC_RESISTANCE_CHARM, SUPER_RESISTANCE_CHARM, BASIC_HEALTH_CHARM, SUPER_HEALTH_CHARM,
			BASIC_MAP_CHARM, SUPER_MAP_CHARM,
			SHROUD_CHARM, INVISIBILITY_CHARM, XRAY_CHARM, MIMIC_CHARM, PROP_CHARM, NECROMANCER_CHARM, PORTAL_CHARM, KEEPSAKE_CHARM, REACH_CHARM, TINY_CHARM, GIANT_CHARM, SATIETY_CHARM, TIDE_CHARM, INFINITY_CHARM, VEINMINER_CHARM, ENDER_CHEST_CHARM,
			BASIC_SATCHEL_CHARM, SUPER_SATCHEL_CHARM, WINGS_CHARM, DOUBLE_DOUBLE_JUMP_CHARM, SNOWSTORM_CHARM, HOMING_CHARM, EXPLOSIVE_ARROW_CHARM, IRONCLAD_CHARM, WOLFPACK_CHARM, PHOENIX_CHARM, HEARTBEAM_CHARM, RIVAL_CHARM, ICARUS_CHARM, ENDERMAN_CHARM, SHRIMP_CHARM)
			.map(CharmItem.class::cast)
			.sorted(Comparator.comparing(CharmItem::rarity)).toList();

	/**
	 * The charms that can be made Pure, each with the flower in the middle of its Pure recipe (eight Dragon's Breath
	 * around it). Every flower is different.
	 */
	public static final Map<Item, Item> PURE_FLOWERS = Stream.<Map.Entry<Item, Item>>of(
			Map.entry(QUIVER_CHARM, Items.RED_TULIP), Map.entry(MAGNET_CHARM, Items.CORNFLOWER),
			Map.entry(NIGHT_EYE_CHARM, Items.CLOSED_EYEBLOSSOM), Map.entry(FEATHER_CHARM, Items.WHITE_TULIP),
			Map.entry(GILL_CHARM, Items.BLUE_ORCHID), Map.entry(HEARTH_CHARM, Items.ORANGE_TULIP),
			Map.entry(LANTERN_CHARM, Items.TORCHFLOWER), Map.entry(WISDOM_CHARM, Items.ALLIUM),
			Map.entry(ANGLER_CHARM, Items.AZURE_BLUET), Map.entry(SPRINTER_CHARM, Items.DANDELION),
			Map.entry(ZOOM_CHARM, Items.OXEYE_DAISY), Map.entry(REMEMBRANCE_CHARM, Items.LILY_OF_THE_VALLEY),
			Map.entry(HAT_CHARM, Items.PINK_TULIP), Map.entry(BASIC_MAP_CHARM, Items.POPPY),
			Map.entry(ENDER_CHEST_CHARM, Items.OPEN_EYEBLOSSOM), Map.entry(BASIC_SATCHEL_CHARM, Items.SUNFLOWER),
			Map.entry(SHROUD_CHARM, Items.WITHER_ROSE), Map.entry(KEEPSAKE_CHARM, Items.PEONY),
			Map.entry(SATIETY_CHARM, Items.ROSE_BUSH), Map.entry(SUPER_SATCHEL_CHARM, Items.LILAC),
			Map.entry(SUPER_MAP_CHARM, Items.PITCHER_PLANT))
			.collect(java.util.stream.Collectors.toUnmodifiableMap(Map.Entry::getKey, Map.Entry::getValue));

	private ModItems() {
	}

	private static ItemAttributeModifiers viltrumiteAttributes() {
		// The slot group is ignored: charm bonuses only apply while equipped (Charm.tick applies them).
		EquipmentSlotGroup slot = EquipmentSlotGroup.ANY;
		return ItemAttributeModifiers.builder()
				// Strength: a punch is 40 damage, which kills anyone without armor
				.add(Attributes.ATTACK_DAMAGE, modifier("strength", 39.0, AttributeModifier.Operation.ADD_VALUE), slot)
				.add(Attributes.ATTACK_KNOCKBACK, modifier("knockback", 5.0, AttributeModifier.Operation.ADD_VALUE), slot)
				.add(Attributes.BLOCK_BREAK_SPEED, modifier("mining", 6.0, AttributeModifier.Operation.ADD_MULTIPLIED_BASE), slot)
				// Body: 100 hearts (ViltrumitePower also cuts damage and heals)
				.add(Attributes.MAX_HEALTH, modifier("health", 180.0, AttributeModifier.Operation.ADD_VALUE), slot)
				.add(Attributes.ARMOR, modifier("armor", 10.0, AttributeModifier.Operation.ADD_VALUE), slot)
				.add(Attributes.ARMOR_TOUGHNESS, modifier("toughness", 8.0, AttributeModifier.Operation.ADD_VALUE), slot)
				.add(Attributes.KNOCKBACK_RESISTANCE, modifier("knockback_resistance", 1.0, AttributeModifier.Operation.ADD_VALUE), slot)
				.add(Attributes.FALL_DAMAGE_MULTIPLIER, modifier("no_fall_damage", -1.0, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL), slot)
				// Speed
				.add(Attributes.MOVEMENT_SPEED, modifier("speed", 1.0, AttributeModifier.Operation.ADD_MULTIPLIED_BASE), slot)
				.add(Attributes.STEP_HEIGHT, modifier("step", 0.5, AttributeModifier.Operation.ADD_VALUE), slot)
				.add(Attributes.JUMP_STRENGTH, modifier("jump", 0.3, AttributeModifier.Operation.ADD_VALUE), slot)
				.add(Attributes.OXYGEN_BONUS, modifier("lungs", 30.0, AttributeModifier.Operation.ADD_VALUE), slot)
				.build();
	}

	private static Item fragment(String name, int number) {
		return register(key(name), properties -> new ShrimpFragmentItem(properties, number), new Item.Properties());
	}

	private static Item charm(String name, CharmRarity rarity, Stats stats, List<String> perks) {
		ItemAttributeModifiers attributes = stats.build();
		return register(key(name), properties -> new CharmItem(properties, rarity, attributes, perks), new Item.Properties());
	}

	/** Charm attribute bonuses; modifier ids are "<charm>_<name>". */
	private static final class Stats {
		private final String prefix;
		private final ItemAttributeModifiers.Builder builder = ItemAttributeModifiers.builder();

		Stats(String prefix) {
			this.prefix = prefix;
		}

		Stats add(Holder<Attribute> attribute, String name, double amount, AttributeModifier.Operation operation) {
			// The slot group is ignored: charm bonuses only apply while equipped (Charm.tick applies them).
			this.builder.add(attribute, new AttributeModifier(RandyWinterClassic26.id(this.prefix + "_" + name), amount, operation), EquipmentSlotGroup.ANY);
			return this;
		}

		ItemAttributeModifiers build() {
			return this.builder.build();
		}
	}

	private static AttributeModifier modifier(String name, double amount, AttributeModifier.Operation operation) {
		return new AttributeModifier(RandyWinterClassic26.id("shrimp_charm_" + name), amount, operation);
	}

	private static ResourceKey<Item> key(String name) {
		return ResourceKey.create(Registries.ITEM, RandyWinterClassic26.id(name));
	}

	private static Item register(ResourceKey<Item> key, Function<Item.Properties, Item> factory, Item.Properties properties) {
		return Registry.register(BuiltInRegistries.ITEM, key, factory.apply(properties.setId(key)));
	}

	public static void init() {
		// Charms are never items in survival; in creative, right-clicking one adds it to your collection.
		CreativeModeTabEvents.modifyOutputEvent(CreativeModeTabs.COMBAT).register(output -> {
			for (Item item : CHARMS) {
				output.accept(item);
			}
		});
	}
}
