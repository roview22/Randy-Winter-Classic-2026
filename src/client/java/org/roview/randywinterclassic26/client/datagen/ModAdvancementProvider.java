package org.roview.randywinterclassic26.client.datagen;

import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.function.Consumer;

import net.fabricmc.fabric.api.datagen.v1.FabricPackOutput;
import net.fabricmc.fabric.api.datagen.v1.provider.FabricAdvancementProvider;
import net.minecraft.advancements.Advancement;
import net.minecraft.advancements.AdvancementHolder;
import net.minecraft.advancements.AdvancementType;
import net.minecraft.advancements.triggers.Criterion;
import net.minecraft.advancements.triggers.CriteriaTriggers;
import net.minecraft.advancements.triggers.ImpossibleTrigger;
import net.minecraft.advancements.triggers.PlayerTrigger;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;

import org.roview.randywinterclassic26.RandyWinterClassic26;
import org.roview.randywinterclassic26.charm.Charm;
import org.roview.randywinterclassic26.charm.CharmAdvancements;
import org.roview.randywinterclassic26.charm.CharmItem;
import org.roview.randywinterclassic26.charm.CharmRarity;
import org.roview.randywinterclassic26.item.ModItems;

/**
 * The Charms advancement tab: one per charm (families chained, the rest chained by rarity), one for a first Shrimp
 * Fragment, and one for the whole collection.
 */
public class ModAdvancementProvider extends FabricAdvancementProvider {
	public ModAdvancementProvider(FabricPackOutput output, CompletableFuture<HolderLookup.Provider> registries) {
		super(output, registries);
	}

	@Override
	public void generateAdvancement(HolderLookup.Provider registries, Consumer<AdvancementHolder> output) {
		Criterion<?> impossible = CriteriaTriggers.IMPOSSIBLE.createCriterion(new ImpossibleTrigger.TriggerInstance());
		AdvancementHolder root = Advancement.Builder.advancement()
				.rootDisplay(ModItems.SHRIMP_CHARM, text("root.title"), text("root.description"),
						Identifier.withDefaultNamespace("gui/advancements/backgrounds/stone"), AdvancementType.TASK, false, false, false)
				.addCriterion(CharmAdvancements.CRITERION, PlayerTrigger.TriggerInstance.tick())
				.build(RandyWinterClassic26.id("charms/root"));
		output.accept(root);

		AdvancementHolder fragment = Advancement.Builder.advancement()
				.parent(root)
				.display(ModItems.SHRIMP_FRAGMENT_HEAD, text("fragment.title"), text("fragment.description"), AdvancementType.GOAL, true, true, false)
				.addCriterion(CharmAdvancements.CRITERION, impossible)
				.build(CharmAdvancements.FRAGMENT);
		output.accept(fragment);

		Map<String, AdvancementHolder> families = new HashMap<>();
		Map<CharmRarity, AdvancementHolder> rarities = new HashMap<>();
		AdvancementHolder shrimp = null;
		for (CharmItem charm : ModItems.CHARMS) {
			boolean special = charm.rarity().atLeast(CharmRarity.LEGENDARY);
			String family = Charm.family(charm);
			AdvancementHolder parent = charm == ModItems.SHRIMP_CHARM ? fragment
					: families.getOrDefault(family, rarities.getOrDefault(charm.rarity(), root));
			Component name = Component.translatable(charm.getDescriptionId());
			AdvancementHolder advancement = Advancement.Builder.advancement()
					.parent(parent)
					.display(charm, name, Component.translatable("advancements.randywinterclassic26.charm", name),
							special ? AdvancementType.GOAL : AdvancementType.TASK, true, special, false)
					.addCriterion(CharmAdvancements.CRITERION, impossible)
					.build(CharmAdvancements.id(charm));
			output.accept(advancement);
			if (!families.containsKey(family)) {
				rarities.put(charm.rarity(), advancement);
			}
			families.put(family, advancement);
			if (charm == ModItems.SHRIMP_CHARM) {
				shrimp = advancement;
			}
		}

		Advancement.Builder all = Advancement.Builder.advancement()
				.parent(shrimp)
				.display(ModItems.SHRIMP_CHARM, text("all.title"), text("all.description"), AdvancementType.CHALLENGE, true, true, false);
		for (CharmItem charm : ModItems.CHARMS) {
			all.addCriterion(BuiltInRegistries.ITEM.getKey(charm).getPath(), impossible);
		}
		output.accept(all.build(CharmAdvancements.ALL));

		// Pure charms: any one, then every one that can be.
		AdvancementHolder pureAny = Advancement.Builder.advancement()
				.parent(root)
				.display(net.minecraft.world.item.Items.DRAGON_BREATH, text("pure_any.title"), text("pure_any.description"), AdvancementType.TASK, true, true, false)
				.addCriterion(CharmAdvancements.CRITERION, impossible)
				.build(CharmAdvancements.PURE_ANY);
		output.accept(pureAny);
		Advancement.Builder pureAll = Advancement.Builder.advancement()
				.parent(pureAny)
				.display(net.minecraft.world.item.Items.NETHER_STAR, text("pure_all.title"), text("pure_all.description"), AdvancementType.CHALLENGE, true, true, false);
		for (CharmItem charm : ModItems.CHARMS) {
			if (ModItems.PURE_FLOWERS.containsKey(charm)) {
				pureAll.addCriterion(BuiltInRegistries.ITEM.getKey(charm).getPath(), impossible);
			}
		}
		output.accept(pureAll.build(CharmAdvancements.PURE_ALL));
	}

	private static Component text(String key) {
		return Component.translatable("advancements.randywinterclassic26." + key);
	}
}
