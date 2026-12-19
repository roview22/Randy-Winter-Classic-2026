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

		builder.add(ModItems.MINING_TOTEM, "Mining Totem");
		builder.add("item.randywinterclassic26.mining_totem.desc", "No stone stands in your way.");

		builder.add(ModItems.SUPER_MINING_TOTEM, "Super Mining Totem");
		builder.add("item.randywinterclassic26.super_mining_totem.desc", "The world crumbles at your touch.");
		builder.add(ModItems.GROWTH_TOTEM, "Growth Totem");
		builder.add("item.randywinterclassic26.growth_totem.desc", "Nature answers your touch.");

		builder.add(ModItems.LUCK_TOTEM, "Luck Totem");
		builder.add("item.randywinterclassic26.luck_totem.desc", "The earth gives more to those it favors.");

		builder.add(ModItems.SUPER_LUCK_TOTEM, "Super Luck Totem");
		builder.add("item.randywinterclassic26.super_luck_totem.desc", "Fortune itself follows you.");

		builder.add(ModItems.SWIFT_CHARM, "Swift Charm");
		builder.add("item.randywinterclassic26.swift_charm.desc", "A little faster than everyone else.");
		builder.add(ModItems.FLEETFOOT_CHARM, "Fleetfoot Charm");
		builder.add("item.randywinterclassic26.fleetfoot_charm.desc", "Your feet barely touch the ground.");
		builder.add(ModItems.TEMPEST_CHARM, "Tempest Charm");
		builder.add("item.randywinterclassic26.tempest_charm.desc", "Outrun the storm.");
		builder.add(ModItems.THUNDERSTRIDE_CHARM, "Thunderstride Charm");
		builder.add("item.randywinterclassic26.thunderstride_charm.desc", "Every step, a thunderclap.");
		builder.add(ModItems.LIGHTSPEED_CHARM, "Lightspeed Charm");
		builder.add("item.randywinterclassic26.lightspeed_charm.desc", "The world stands still around you.");

		builder.add("tooltip.randywinterclassic26.emblem_rarity", "\u2726 %s Emblem \u2726");
		builder.add("tooltip.randywinterclassic26.when_worn", "When worn as Emblem:");
		builder.add("tooltip.randywinterclassic26.perk.flight", "\u2708 Viltrumite flight");
		builder.add("tooltip.randywinterclassic26.perk.flight.hint", "Double-jump to fly. Sprint for afterburner, back to brake.");
		builder.add("tooltip.randywinterclassic26.perk.mining", "\u26cf Mine any block very quickly");
		builder.add("tooltip.randywinterclassic26.perk.silk_touch", "\u2727 Silk Touch on everything you mine");
		builder.add("tooltip.randywinterclassic26.perk.growth", "\u2618 Infinite bone meal");
		builder.add("tooltip.randywinterclassic26.perk.growth.hint", "Right-click plants with an empty hand.");
		builder.add("tooltip.randywinterclassic26.perk.fortune", "\u2740 Fortune X on every block you break");
		builder.add("tooltip.randywinterclassic26.perk.looting", "\u2694 Looting X on every mob you kill");
		builder.add("tooltip.randywinterclassic26.perk.super_fortune", "\u2740 Fortune XX on every block you break");
		builder.add("tooltip.randywinterclassic26.perk.super_looting", "\u2694 Looting XX on every mob you kill");
		builder.add("tooltip.randywinterclassic26.perk.water_run", "\u224b Sprint across water");
		builder.add("tooltip.randywinterclassic26.perk.lava_run", "\u224b Sprint across water and lava");
		builder.add("tooltip.randywinterclassic26.perk.trail", "\u26a1 Leaves a lightning trail");
		builder.add("tooltip.randywinterclassic26.perk.fluid_run.hint", "Only on still surfaces. Stop sprinting and you sink.");
		builder.add("tooltip.randywinterclassic26.perk.insta_mine", "\u26cf Insta-mine every block");
		builder.add("tooltip.randywinterclassic26.perk.fortune.hint", "Works with any tool or weapon, even your bare hand.");
		builder.add("rarity.randywinterclassic26.common", "Common");
		builder.add("rarity.randywinterclassic26.uncommon", "Uncommon");
		builder.add("rarity.randywinterclassic26.rare", "Rare");
		builder.add("rarity.randywinterclassic26.epic", "Epic");
		builder.add("rarity.randywinterclassic26.legendary", "Legendary");
		builder.add("rarity.randywinterclassic26.mythic", "Mythic");
		builder.add("slot.randywinterclassic26.emblem", "Emblem");
		builder.add("gamerule.randywinterclassic26.viltrumite_griefing", "Viltrumite terrain damage");
		builder.add("gamerule.randywinterclassic26.viltrumite_griefing.description", "Whether flying Viltrumites smash through blocks and leave craters on impact");
	}
}
