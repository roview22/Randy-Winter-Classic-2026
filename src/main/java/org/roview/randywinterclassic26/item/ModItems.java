package org.roview.randywinterclassic26.item;

import static net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation.ADD_MULTIPLIED_BASE;
import static net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation.ADD_VALUE;

import java.util.List;
import java.util.function.Function;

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
import org.roview.randywinterclassic26.emblem.EmblemItem;
import org.roview.randywinterclassic26.emblem.EmblemRarity;

public final class ModItems {
	/**
	 * Mythic emblem. Worn in the emblem slot, it turns the player into a Viltrumite: the stats below,
	 * plus flight (ViltrumitePower / ViltrumiteFlight).
	 */
	public static final ResourceKey<Item> SHRIMP_TOTEM_KEY = key("shrimp_totem");
	public static final Item SHRIMP_TOTEM = register(SHRIMP_TOTEM_KEY,
			properties -> new EmblemItem(properties, EmblemRarity.MYTHIC, viltrumiteAttributes(),
					List.of("tooltip.randywinterclassic26.perk.flight", "tooltip.randywinterclassic26.perk.flight.hint")),
			new Item.Properties());

	// Families follow one naming convention: Basic X (Uncommon) -> X (Rare) -> Super X (Epic).
	// Each recipe consumes the tier below (ModRecipeProvider).

	// Mining (MiningPower)
	/** Uncommon: mines 2.5x faster. */
	public static final Item BASIC_MINING_TOTEM = emblem("basic_mining_totem", EmblemRarity.UNCOMMON,
			new Stats("basic_mining_totem").add(Attributes.BLOCK_BREAK_SPEED, "mining", 1.5, ADD_MULTIPLIED_BASE),
			List.of());
	/** Rare: fast mining of any block, with Silk Touch. */
	public static final Item MINING_TOTEM = emblem("mining_totem", EmblemRarity.RARE, new Stats("mining_totem"),
			List.of("tooltip.randywinterclassic26.perk.mining", "tooltip.randywinterclassic26.perk.silk_touch"));
	/** Epic: insta-mines every block, with Silk Touch. */
	public static final Item SUPER_MINING_TOTEM = emblem("super_mining_totem", EmblemRarity.EPIC, new Stats("super_mining_totem"),
			List.of("tooltip.randywinterclassic26.perk.insta_mine", "tooltip.randywinterclassic26.perk.silk_touch"));

	// Luck (LuckPower): Fortune on blocks, Looting on mobs, plus the Luck stat (fishing)
	public static final Item BASIC_LUCK_TOTEM = emblem("basic_luck_totem", EmblemRarity.UNCOMMON,
			new Stats("basic_luck_totem").add(Attributes.LUCK, "luck", 1.0, ADD_VALUE),
			List.of("tooltip.randywinterclassic26.perk.basic_fortune", "tooltip.randywinterclassic26.perk.basic_looting", "tooltip.randywinterclassic26.perk.fortune.hint"));
	public static final Item LUCK_TOTEM = emblem("luck_totem", EmblemRarity.RARE,
			new Stats("luck_totem").add(Attributes.LUCK, "luck", 3.0, ADD_VALUE),
			List.of("tooltip.randywinterclassic26.perk.fortune", "tooltip.randywinterclassic26.perk.looting", "tooltip.randywinterclassic26.perk.fortune.hint"));
	public static final Item SUPER_LUCK_TOTEM = emblem("super_luck_totem", EmblemRarity.EPIC,
			new Stats("super_luck_totem").add(Attributes.LUCK, "luck", 6.0, ADD_VALUE),
			List.of("tooltip.randywinterclassic26.perk.super_fortune", "tooltip.randywinterclassic26.perk.super_looting", "tooltip.randywinterclassic26.perk.fortune.hint"));

	// Speed (SpeedsterPower): water running, lava running and the lightning trail
	public static final Item BASIC_SPEED_TOTEM = emblem("basic_speed_totem", EmblemRarity.UNCOMMON,
			new Stats("basic_speed_totem")
					.add(Attributes.MOVEMENT_SPEED, "speed", 0.4, ADD_MULTIPLIED_BASE)
					.add(Attributes.STEP_HEIGHT, "step", 0.5, ADD_VALUE)
					.add(Attributes.SAFE_FALL_DISTANCE, "safe_fall", 2.0, ADD_VALUE),
			List.of());
	public static final Item SPEED_TOTEM = emblem("speed_totem", EmblemRarity.RARE,
			new Stats("speed_totem")
					.add(Attributes.MOVEMENT_SPEED, "speed", 0.7, ADD_MULTIPLIED_BASE)
					.add(Attributes.STEP_HEIGHT, "step", 0.5, ADD_VALUE)
					.add(Attributes.ATTACK_SPEED, "attack_speed", 0.25, ADD_MULTIPLIED_BASE)
					.add(Attributes.SAFE_FALL_DISTANCE, "safe_fall", 3.0, ADD_VALUE),
			List.of("tooltip.randywinterclassic26.perk.water_run", "tooltip.randywinterclassic26.perk.trail", "tooltip.randywinterclassic26.perk.fluid_run.hint"));
	public static final Item SUPER_SPEED_TOTEM = emblem("super_speed_totem", EmblemRarity.EPIC,
			new Stats("super_speed_totem")
					.add(Attributes.MOVEMENT_SPEED, "speed", 1.2, ADD_MULTIPLIED_BASE)
					.add(Attributes.STEP_HEIGHT, "step", 1.0, ADD_VALUE)
					.add(Attributes.ATTACK_SPEED, "attack_speed", 0.5, ADD_MULTIPLIED_BASE)
					.add(Attributes.MOVEMENT_EFFICIENCY, "efficiency", 1.0, ADD_VALUE)
					.add(Attributes.SAFE_FALL_DISTANCE, "safe_fall", 6.0, ADD_VALUE),
			List.of("tooltip.randywinterclassic26.perk.lava_run", "tooltip.randywinterclassic26.perk.trail", "tooltip.randywinterclassic26.perk.fluid_run.hint"));

	// Strength: pure combat stats
	public static final Item BASIC_STRENGTH_TOTEM = emblem("basic_strength_totem", EmblemRarity.UNCOMMON,
			new Stats("basic_strength_totem")
					.add(Attributes.ATTACK_DAMAGE, "damage", 2.0, ADD_VALUE)
					.add(Attributes.ATTACK_KNOCKBACK, "knockback", 0.5, ADD_VALUE),
			List.of());
	public static final Item STRENGTH_TOTEM = emblem("strength_totem", EmblemRarity.RARE,
			new Stats("strength_totem")
					.add(Attributes.ATTACK_DAMAGE, "damage", 4.0, ADD_VALUE)
					.add(Attributes.ATTACK_KNOCKBACK, "knockback", 1.0, ADD_VALUE)
					.add(Attributes.KNOCKBACK_RESISTANCE, "knockback_resistance", 0.25, ADD_VALUE),
			List.of());
	public static final Item SUPER_STRENGTH_TOTEM = emblem("super_strength_totem", EmblemRarity.EPIC,
			new Stats("super_strength_totem")
					.add(Attributes.ATTACK_DAMAGE, "damage", 7.0, ADD_VALUE)
					.add(Attributes.ATTACK_KNOCKBACK, "knockback", 2.0, ADD_VALUE)
					.add(Attributes.KNOCKBACK_RESISTANCE, "knockback_resistance", 0.5, ADD_VALUE)
					.add(Attributes.SWEEPING_DAMAGE_RATIO, "sweeping", 0.5, ADD_VALUE),
			List.of());

	// Resistance (ResistancePower): less damage taken, extra hearts; Super is fireproof
	public static final Item BASIC_RESISTANCE_TOTEM = emblem("basic_resistance_totem", EmblemRarity.UNCOMMON, new Stats("basic_resistance_totem"),
			List.of("tooltip.randywinterclassic26.perk.basic_resistance"));
	public static final Item RESISTANCE_TOTEM = emblem("resistance_totem", EmblemRarity.RARE,
			new Stats("resistance_totem").add(Attributes.MAX_HEALTH, "health", 4.0, ADD_VALUE),
			List.of("tooltip.randywinterclassic26.perk.resistance"));
	public static final Item SUPER_RESISTANCE_TOTEM = emblem("super_resistance_totem", EmblemRarity.EPIC,
			new Stats("super_resistance_totem").add(Attributes.MAX_HEALTH, "health", 8.0, ADD_VALUE),
			List.of("tooltip.randywinterclassic26.perk.super_resistance", "tooltip.randywinterclassic26.perk.fireproof"));

	// Health (HealthPower): extra hearts; Rare and Epic also regenerate
	public static final Item BASIC_HEALTH_TOTEM = emblem("basic_health_totem", EmblemRarity.UNCOMMON,
			new Stats("basic_health_totem").add(Attributes.MAX_HEALTH, "health", 8.0, ADD_VALUE),
			List.of());
	public static final Item HEALTH_TOTEM = emblem("health_totem", EmblemRarity.RARE,
			new Stats("health_totem").add(Attributes.MAX_HEALTH, "health", 16.0, ADD_VALUE),
			List.of("tooltip.randywinterclassic26.perk.regen"));
	public static final Item SUPER_HEALTH_TOTEM = emblem("super_health_totem", EmblemRarity.EPIC,
			new Stats("super_health_totem").add(Attributes.MAX_HEALTH, "health", 24.0, ADD_VALUE),
			List.of("tooltip.randywinterclassic26.perk.super_regen"));

	// Common totems (1 notch): small conveniences that never decide a fight (CommonPowers).
	public static final Item QUIVER_TOTEM = emblem("quiver_totem", EmblemRarity.COMMON, new Stats("quiver_totem"),
			List.of("tooltip.randywinterclassic26.perk.quiver"));
	public static final Item MAGNET_TOTEM = emblem("magnet_totem", EmblemRarity.COMMON, new Stats("magnet_totem"),
			List.of("tooltip.randywinterclassic26.perk.magnet"));
	public static final Item NIGHT_EYE_TOTEM = emblem("night_eye_totem", EmblemRarity.COMMON, new Stats("night_eye_totem"),
			List.of("tooltip.randywinterclassic26.perk.night_eye"));
	public static final Item FEATHER_TOTEM = emblem("feather_totem", EmblemRarity.COMMON,
			new Stats("feather_totem").add(Attributes.FALL_DAMAGE_MULTIPLIER, "fall", -0.5, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL),
			List.of());
	public static final Item GILL_TOTEM = emblem("gill_totem", EmblemRarity.COMMON,
			new Stats("gill_totem")
					.add(Attributes.OXYGEN_BONUS, "oxygen", 2.0, ADD_VALUE)
					.add(Attributes.SUBMERGED_MINING_SPEED, "submerged_mining", 0.8, ADD_VALUE),
			List.of());
	public static final Item HEARTH_TOTEM = emblem("hearth_totem", EmblemRarity.COMMON, new Stats("hearth_totem"),
			List.of("tooltip.randywinterclassic26.perk.hearth"));
	public static final Item LANTERN_TOTEM = emblem("lantern_totem", EmblemRarity.COMMON, new Stats("lantern_totem"),
			List.of("tooltip.randywinterclassic26.perk.lantern"));
	public static final Item WISDOM_TOTEM = emblem("wisdom_totem", EmblemRarity.COMMON, new Stats("wisdom_totem"),
			List.of("tooltip.randywinterclassic26.perk.wisdom"));
	public static final Item ANGLER_TOTEM = emblem("angler_totem", EmblemRarity.COMMON,
			new Stats("angler_totem").add(Attributes.LUCK, "luck", 1.0, ADD_VALUE),
			List.of("tooltip.randywinterclassic26.perk.angler"));
	public static final Item HOMEWARD_TOTEM = emblem("homeward_totem", EmblemRarity.COMMON, new Stats("homeward_totem"),
			List.of("tooltip.randywinterclassic26.perk.homeward"));
	public static final Item TRADER_TOTEM = emblem("trader_totem", EmblemRarity.COMMON, new Stats("trader_totem"),
			List.of("tooltip.randywinterclassic26.perk.trader"));
	public static final Item SPRINTER_TOTEM = emblem("sprinter_totem", EmblemRarity.COMMON, new Stats("sprinter_totem"),
			List.of("tooltip.randywinterclassic26.perk.sprinter"));

	/** Common emblem (1 notch): right-click with an empty hand for infinite bone meal (GrowthPower). */
	public static final Item GROWTH_TOTEM = emblem("growth_totem", EmblemRarity.COMMON, new Stats("growth_totem"),
			List.of("tooltip.randywinterclassic26.perk.growth", "tooltip.randywinterclassic26.perk.growth.hint"));

	// Projectile totems (ProjectilePowers)
	public static final Item SNOWSTORM_TOTEM = emblem("snowstorm_totem", EmblemRarity.UNCOMMON, new Stats("snowstorm_totem"),
			List.of("tooltip.randywinterclassic26.perk.snowstorm"));
	public static final Item HOMING_TOTEM = emblem("homing_totem", EmblemRarity.EPIC, new Stats("homing_totem"),
			List.of("tooltip.randywinterclassic26.perk.homing", "tooltip.randywinterclassic26.perk.homing.hint"));
	public static final Item EXPLOSIVE_ARROW_TOTEM = emblem("explosive_arrow_totem", EmblemRarity.EPIC, new Stats("explosive_arrow_totem"),
			List.of("tooltip.randywinterclassic26.perk.explosive_arrows", "tooltip.randywinterclassic26.perk.explosive_arrows.hint"));

	// Legendary totems (standalone, one of a kind; all five are needed for The Shrimp Totem)
	/** Cheat death, recharging every 10 minutes (PhoenixPower). */
	public static final Item PHOENIX_TOTEM = emblem("phoenix_totem", EmblemRarity.LEGENDARY, new Stats("phoenix_totem"),
			List.of("tooltip.randywinterclassic26.perk.rebirth", "tooltip.randywinterclassic26.perk.rebirth_burst", "tooltip.randywinterclassic26.perk.rebirth.hint"));

	/** Fire a red beam from your chest (HeartbeamPower). */
	public static final Item HEARTBEAM_TOTEM = emblem("heartbeam_totem", EmblemRarity.LEGENDARY, new Stats("heartbeam_totem"),
			List.of("tooltip.randywinterclassic26.perk.heartbeam", "tooltip.randywinterclassic26.perk.heartbeam.hint"));

	// The Shrimp Totem's four pieces (crafting ingredients).
	public static final Item SHRIMP_FRAGMENT_HEAD = fragment("shrimp_fragment_head", 1);
	public static final Item SHRIMP_FRAGMENT_SHELL = fragment("shrimp_fragment_shell", 2);
	public static final Item SHRIMP_FRAGMENT_LEGS = fragment("shrimp_fragment_legs", 3);
	public static final Item SHRIMP_FRAGMENT_TAIL = fragment("shrimp_fragment_tail", 4);

	private ModItems() {
	}

	private static ItemAttributeModifiers viltrumiteAttributes() {
		// The slot group is ignored: emblem bonuses only apply while worn in the emblem slot.
		EquipmentSlotGroup slot = EquipmentSlotGroup.ANY;
		return ItemAttributeModifiers.builder()
				// Super strength
				.add(Attributes.ATTACK_DAMAGE, modifier("strength", 8.0, AttributeModifier.Operation.ADD_VALUE), slot)
				.add(Attributes.ATTACK_KNOCKBACK, modifier("knockback", 2.0, AttributeModifier.Operation.ADD_VALUE), slot)
				.add(Attributes.BLOCK_BREAK_SPEED, modifier("mining", 1.0, AttributeModifier.Operation.ADD_MULTIPLIED_BASE), slot)
				// Near-invulnerable body
				.add(Attributes.MAX_HEALTH, modifier("health", 20.0, AttributeModifier.Operation.ADD_VALUE), slot)
				.add(Attributes.ARMOR, modifier("armor", 10.0, AttributeModifier.Operation.ADD_VALUE), slot)
				.add(Attributes.ARMOR_TOUGHNESS, modifier("toughness", 6.0, AttributeModifier.Operation.ADD_VALUE), slot)
				.add(Attributes.KNOCKBACK_RESISTANCE, modifier("knockback_resistance", 0.8, AttributeModifier.Operation.ADD_VALUE), slot)
				.add(Attributes.FALL_DAMAGE_MULTIPLIER, modifier("no_fall_damage", -1.0, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL), slot)
				// Super speed
				.add(Attributes.MOVEMENT_SPEED, modifier("speed", 0.5, AttributeModifier.Operation.ADD_MULTIPLIED_BASE), slot)
				.add(Attributes.STEP_HEIGHT, modifier("step", 0.5, AttributeModifier.Operation.ADD_VALUE), slot)
				.add(Attributes.OXYGEN_BONUS, modifier("lungs", 3.0, AttributeModifier.Operation.ADD_VALUE), slot)
				.build();
	}

	private static Item fragment(String name, int number) {
		return register(key(name), properties -> new ShrimpFragmentItem(properties, number), new Item.Properties());
	}

	private static Item emblem(String name, EmblemRarity rarity, Stats stats, List<String> perks) {
		ItemAttributeModifiers attributes = stats.build();
		return register(key(name), properties -> new EmblemItem(properties, rarity, attributes, perks), new Item.Properties());
	}

	/** Emblem attribute bonuses; modifier ids are "<emblem>_<name>". */
	private static final class Stats {
		private final String prefix;
		private final ItemAttributeModifiers.Builder builder = ItemAttributeModifiers.builder();

		Stats(String prefix) {
			this.prefix = prefix;
		}

		Stats add(Holder<Attribute> attribute, String name, double amount, AttributeModifier.Operation operation) {
			// The slot group is ignored: emblem bonuses only apply while worn in the emblem slot.
			this.builder.add(attribute, new AttributeModifier(RandyWinterClassic26.id(this.prefix + "_" + name), amount, operation), EquipmentSlotGroup.ANY);
			return this;
		}

		ItemAttributeModifiers build() {
			return this.builder.build();
		}
	}

	private static AttributeModifier modifier(String name, double amount, AttributeModifier.Operation operation) {
		return new AttributeModifier(RandyWinterClassic26.id("shrimp_totem_" + name), amount, operation);
	}

	private static ResourceKey<Item> key(String name) {
		return ResourceKey.create(Registries.ITEM, RandyWinterClassic26.id(name));
	}

	private static Item register(ResourceKey<Item> key, Function<Item.Properties, Item> factory, Item.Properties properties) {
		return Registry.register(BuiltInRegistries.ITEM, key, factory.apply(properties.setId(key)));
	}

	public static void init() {
		CreativeModeTabEvents.modifyOutputEvent(CreativeModeTabs.COMBAT).register(output -> {
			output.accept(SHRIMP_TOTEM);
			output.accept(PHOENIX_TOTEM);
			output.accept(HEARTBEAM_TOTEM);
			output.accept(SNOWSTORM_TOTEM);
			output.accept(HOMING_TOTEM);
			output.accept(EXPLOSIVE_ARROW_TOTEM);
			output.accept(SHRIMP_FRAGMENT_HEAD);
			output.accept(SHRIMP_FRAGMENT_SHELL);
			output.accept(SHRIMP_FRAGMENT_LEGS);
			output.accept(SHRIMP_FRAGMENT_TAIL);
			for (Item item : List.of(BASIC_MINING_TOTEM, MINING_TOTEM, SUPER_MINING_TOTEM, BASIC_LUCK_TOTEM, LUCK_TOTEM, SUPER_LUCK_TOTEM,
					BASIC_SPEED_TOTEM, SPEED_TOTEM, SUPER_SPEED_TOTEM, BASIC_STRENGTH_TOTEM, STRENGTH_TOTEM, SUPER_STRENGTH_TOTEM,
					BASIC_RESISTANCE_TOTEM, RESISTANCE_TOTEM, SUPER_RESISTANCE_TOTEM,
					BASIC_HEALTH_TOTEM, HEALTH_TOTEM, SUPER_HEALTH_TOTEM, GROWTH_TOTEM,
					QUIVER_TOTEM, MAGNET_TOTEM, NIGHT_EYE_TOTEM, FEATHER_TOTEM, GILL_TOTEM, HEARTH_TOTEM, LANTERN_TOTEM, WISDOM_TOTEM,
					ANGLER_TOTEM, HOMEWARD_TOTEM, TRADER_TOTEM, SPRINTER_TOTEM)) {
				output.accept(item);
			}
		});
	}
}
