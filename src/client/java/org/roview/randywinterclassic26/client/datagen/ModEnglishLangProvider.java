package org.roview.randywinterclassic26.client.datagen;

import java.util.concurrent.CompletableFuture;

import net.fabricmc.fabric.api.datagen.v1.FabricPackOutput;
import net.fabricmc.fabric.api.datagen.v1.provider.FabricLanguageProvider;
import net.minecraft.core.HolderLookup;

import org.roview.randywinterclassic26.item.ModItems;

public class ModEnglishLangProvider extends FabricLanguageProvider {
	public ModEnglishLangProvider(FabricPackOutput output, CompletableFuture<HolderLookup.Provider> registryLookup) {
		super(output, registryLookup);
	}

	@Override
	public void generateTranslations(HolderLookup.Provider registryLookup, TranslationBuilder builder) {
		builder.add(ModItems.SHRIMP_TOTEM, "The Shrimp Totem");
		builder.add("item.randywinterclassic26.shrimp_totem.desc", "Wear it and become a Viltrumite.");

		builder.add(ModItems.BASIC_MINING_TOTEM, "Basic Mining Totem");
		builder.add("item.randywinterclassic26.basic_mining_totem.desc", "A stronger swing, a faster dig.");
		builder.add(ModItems.MINING_TOTEM, "Mining Totem");
		builder.add("item.randywinterclassic26.mining_totem.desc", "No stone stands in your way.");
		builder.add(ModItems.SUPER_MINING_TOTEM, "Super Mining Totem");
		builder.add("item.randywinterclassic26.super_mining_totem.desc", "The world crumbles at your touch.");
		builder.add(ModItems.BASIC_LUCK_TOTEM, "Basic Luck Totem");
		builder.add("item.randywinterclassic26.basic_luck_totem.desc", "A little luck goes a long way.");
		builder.add(ModItems.LUCK_TOTEM, "Luck Totem");
		builder.add("item.randywinterclassic26.luck_totem.desc", "The earth gives more to those it favors.");
		builder.add(ModItems.SUPER_LUCK_TOTEM, "Super Luck Totem");
		builder.add("item.randywinterclassic26.super_luck_totem.desc", "Fortune itself follows you.");
		builder.add(ModItems.BASIC_SPEED_TOTEM, "Basic Speed Totem");
		builder.add("item.randywinterclassic26.basic_speed_totem.desc", "A little faster than everyone else.");
		builder.add(ModItems.SPEED_TOTEM, "Speed Totem");
		builder.add("item.randywinterclassic26.speed_totem.desc", "Outrun the storm.");
		builder.add(ModItems.SUPER_SPEED_TOTEM, "Super Speed Totem");
		builder.add("item.randywinterclassic26.super_speed_totem.desc", "The world stands still around you.");
		builder.add(ModItems.BASIC_STRENGTH_TOTEM, "Basic Strength Totem");
		builder.add("item.randywinterclassic26.basic_strength_totem.desc", "Hit a little harder.");
		builder.add(ModItems.STRENGTH_TOTEM, "Strength Totem");
		builder.add("item.randywinterclassic26.strength_totem.desc", "Every blow lands heavy.");
		builder.add(ModItems.SUPER_STRENGTH_TOTEM, "Super Strength Totem");
		builder.add("item.randywinterclassic26.super_strength_totem.desc", "Send them flying.");
		builder.add(ModItems.BASIC_RESISTANCE_TOTEM, "Basic Resistance Totem");
		builder.add("item.randywinterclassic26.basic_resistance_totem.desc", "Shrug it off.");
		builder.add(ModItems.RESISTANCE_TOTEM, "Resistance Totem");
		builder.add("item.randywinterclassic26.resistance_totem.desc", "Built to last.");
		builder.add(ModItems.SUPER_RESISTANCE_TOTEM, "Super Resistance Totem");
		builder.add("item.randywinterclassic26.super_resistance_totem.desc", "Fire, steel and stone, all the same to you.");
		builder.add(ModItems.BASIC_HEALTH_TOTEM, "Basic Health Totem");
		builder.add("item.randywinterclassic26.basic_health_totem.desc", "A little more to lose.");
		builder.add(ModItems.HEALTH_TOTEM, "Health Totem");
		builder.add("item.randywinterclassic26.health_totem.desc", "Your heart beats stronger.");
		builder.add(ModItems.SUPER_HEALTH_TOTEM, "Super Health Totem");
		builder.add("item.randywinterclassic26.super_health_totem.desc", "Wounds close as fast as they open.");
		builder.add(ModItems.GROWTH_TOTEM, "Growth Totem");
		builder.add("item.randywinterclassic26.growth_totem.desc", "Nature answers your touch.");

		builder.add(ModItems.PHOENIX_TOTEM, "Phoenix Totem");
		builder.add("item.randywinterclassic26.phoenix_totem.desc", "From the ashes, again and again.");
		builder.add(ModItems.HEARTBEAM_TOTEM, "Heartbeam Totem");
		builder.add("item.randywinterclassic26.heartbeam_totem.desc", "A furnace in your chest, aimed outward.");
		builder.add(ModItems.SNOWSTORM_TOTEM, "Snowstorm Totem");
		builder.add("item.randywinterclassic26.snowstorm_totem.desc", "Winter, by the handful.");
		builder.add(ModItems.HOMING_TOTEM, "Homing Totem");
		builder.add("item.randywinterclassic26.homing_totem.desc", "Your arrows know where to go.");
		builder.add(ModItems.EXPLOSIVE_ARROW_TOTEM, "Explosive Arrow Totem");
		builder.add("item.randywinterclassic26.explosive_arrow_totem.desc", "Every shot lands with a bang.");
		builder.add(ModItems.SHRIMP_FRAGMENT_HEAD, "Shrimp Fragment: Head");
		builder.add(ModItems.SHRIMP_FRAGMENT_SHELL, "Shrimp Fragment: Shell");
		builder.add(ModItems.SHRIMP_FRAGMENT_LEGS, "Shrimp Fragment: Legs");
		builder.add(ModItems.SHRIMP_FRAGMENT_TAIL, "Shrimp Fragment: Tail");
		builder.add("tooltip.randywinterclassic26.fragment_rarity", "\u2726 %s Fragment \u2726");
		builder.add("tooltip.randywinterclassic26.fragment_number", "Piece %s of 4");
		builder.add("tooltip.randywinterclassic26.fragment_hint", "Unite all four with the five Legendary Totems to forge The Shrimp Totem.");

		builder.add("tooltip.randywinterclassic26.emblem_rarity", "\u2726 %s Totem \u2726");
		builder.add("tooltip.randywinterclassic26.when_worn", "When equipped:");
		builder.add("tooltip.randywinterclassic26.perk.flight", "\u2708 Viltrumite flight");
		builder.add("tooltip.randywinterclassic26.perk.flight.hint", "Double-jump to fly. Sprint for afterburner, back to brake.");
		builder.add("tooltip.randywinterclassic26.perk.mining", "\u26cf Mine any block very quickly");
		builder.add("tooltip.randywinterclassic26.perk.silk_touch", "\u2727 Silk Touch on everything you mine");
		builder.add("tooltip.randywinterclassic26.perk.growth", "\u2618 Infinite bone meal");
		builder.add("tooltip.randywinterclassic26.perk.growth.hint", "Right-click plants with an empty hand.");
		builder.add("tooltip.randywinterclassic26.perk.basic_fortune", "\u2740 Fortune V on every block you break");
		builder.add("tooltip.randywinterclassic26.perk.basic_looting", "\u2694 Looting V on every mob you kill");
		builder.add("tooltip.randywinterclassic26.perk.fortune", "\u2740 Fortune X on every block you break");
		builder.add("tooltip.randywinterclassic26.perk.looting", "\u2694 Looting X on every mob you kill");
		builder.add("tooltip.randywinterclassic26.perk.super_fortune", "\u2740 Fortune XX on every block you break");
		builder.add("tooltip.randywinterclassic26.perk.super_looting", "\u2694 Looting XX on every mob you kill");
		builder.add("tooltip.randywinterclassic26.perk.water_run", "\u224b Sprint across water");
		builder.add("tooltip.randywinterclassic26.perk.lava_run", "\u224b Sprint across water and lava");
		builder.add("tooltip.randywinterclassic26.perk.trail", "\u26a1 Leaves a lightning trail");
		builder.add("tooltip.randywinterclassic26.perk.fluid_run.hint", "Only on still surfaces. Stop sprinting and you sink.");
		builder.add("tooltip.randywinterclassic26.perk.basic_resistance", "\u26e8 Take 15% less damage");
		builder.add("tooltip.randywinterclassic26.perk.resistance", "\u26e8 Take 25% less damage");
		builder.add("tooltip.randywinterclassic26.perk.super_resistance", "\u26e8 Take 40% less damage");
		builder.add("tooltip.randywinterclassic26.perk.fireproof", "\u2668 Immune to fire and lava");
		builder.add("tooltip.randywinterclassic26.perk.regen", "\u2764 Regenerate half a heart every 4 seconds");
		builder.add("tooltip.randywinterclassic26.perk.super_regen", "\u2764 Regenerate half a heart every 1.5 seconds");
		builder.add("tooltip.randywinterclassic26.perk.rebirth", "\u2668 Cheat death, like a Totem of Undying that isn't used up");
		builder.add("tooltip.randywinterclassic26.perk.rebirth_burst", "\u2604 Rebirth sets nearby enemies ablaze and throws them back");
		builder.add("tooltip.randywinterclassic26.perk.rebirth.hint", "Recharges 10 minutes after each rebirth.");
		builder.add("tooltip.randywinterclassic26.perk.heartbeam", "\u2600 Fire a searing red beam from your chest");
		builder.add("tooltip.randywinterclassic26.perk.heartbeam.hint", "Press R (rebindable). 2 seconds of fire, 30 second cooldown; you're slowed while it fires.");
		builder.add("key.randywinterclassic26.heartbeam", "Fire Heartbeam");
		builder.add("tooltip.randywinterclassic26.perk.snowstorm", "\u2744 Snowballs deal damage, slow and freeze");
		builder.add("tooltip.randywinterclassic26.perk.homing", "\u27b6 Arrows and tridents curve toward targets");
		builder.add("tooltip.randywinterclassic26.perk.homing.hint", "Locks onto players and hostile mobs ahead of the shot.");
		builder.add("tooltip.randywinterclassic26.perk.explosive_arrows", "\u2739 Fully drawn arrows explode on impact");
		builder.add("tooltip.randywinterclassic26.perk.explosive_arrows.hint", "Crossbow bolts always explode. The blast never hurts you.");
		builder.add("gamerule.randywinterclassic26.explosive_arrow_griefing", "Explosive arrow terrain damage");
		builder.add("gamerule.randywinterclassic26.explosive_arrow_griefing.description", "Whether Explosive Arrow Totem blasts break blocks");
		builder.add("tooltip.randywinterclassic26.perk.insta_mine", "\u26cf Insta-mine every block");
		builder.add("tooltip.randywinterclassic26.perk.fortune.hint", "Works with any tool or weapon, even your bare hand.");
		builder.add("rarity.randywinterclassic26.common", "Common");
		builder.add("rarity.randywinterclassic26.uncommon", "Uncommon");
		builder.add("rarity.randywinterclassic26.rare", "Rare");
		builder.add("rarity.randywinterclassic26.epic", "Epic");
		builder.add("rarity.randywinterclassic26.legendary", "Legendary");
		builder.add("rarity.randywinterclassic26.mythic", "Mythic");
		builder.add("slot.randywinterclassic26.emblem", "Totem");
		builder.add("container.randywinterclassic26.totems", "Totems");
		builder.add("gui.randywinterclassic26.notches", "Notches: %s/%s");
		builder.add("gui.randywinterclassic26.open_totems", "Totems (K)");
		builder.add("key.randywinterclassic26.totems", "Open Totems");
		builder.add("gui.randywinterclassic26.unlock_notch", "Locked notch (#%s)");
		builder.add("gui.randywinterclassic26.unlock_cost", "Unlock cost: 1 %s");
		builder.add("gui.randywinterclassic26.unlock_click", "Click to unlock");
		builder.add("gui.randywinterclassic26.unlock_missing", "You don't have one");
		builder.add("tooltip.randywinterclassic26.notch_cost", "Costs %s notches");
		builder.add("tooltip.randywinterclassic26.notch_cost.one", "Costs %s notch");
		builder.add("gamerule.randywinterclassic26.viltrumite_griefing", "Viltrumite terrain damage");
		builder.add("gamerule.randywinterclassic26.viltrumite_griefing.description", "Whether flying Viltrumites smash through blocks and leave craters on impact");
	}
}
