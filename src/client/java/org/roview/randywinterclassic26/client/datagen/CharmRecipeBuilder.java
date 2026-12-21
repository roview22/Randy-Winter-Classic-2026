package org.roview.randywinterclassic26.client.datagen;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.data.recipes.RecipeOutput;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.ShapedRecipePattern;
import net.minecraft.world.level.ItemLike;

import org.roview.randywinterclassic26.recipe.CharmRecipe;

/** Builds a charm recipe (CharmRecipe), saved as data/<ns>/recipe/charm/<charm>.json. */
final class CharmRecipeBuilder {
	private final Item result;
	private final Function<TagKey<Item>, Ingredient> tags;
	private final List<String> pattern = new ArrayList<>();
	private final Map<Character, Ingredient> key = new LinkedHashMap<>();
	private final List<Item> requires = new ArrayList<>();
	private boolean everyOtherCharm;
	private boolean pure;

	CharmRecipeBuilder(Item result, Function<TagKey<Item>, Ingredient> tags) {
		this.result = result;
		this.tags = tags;
	}

	CharmRecipeBuilder pattern(String row) {
		this.pattern.add(row);
		return this;
	}

	CharmRecipeBuilder define(char symbol, ItemLike item) {
		this.key.put(symbol, Ingredient.of(item));
		return this;
	}

	CharmRecipeBuilder define(char symbol, TagKey<Item> tag) {
		this.key.put(symbol, this.tags.apply(tag));
		return this;
	}

	/** A charm or Shrimp Fragment the player must already have (not used up, not in the grid). */
	CharmRecipeBuilder requires(Item charm) {
		this.requires.add(charm);
		return this;
	}

	/** The player must own every other charm too (not used up). */
	CharmRecipeBuilder requiresEveryOtherCharm() {
		this.everyOtherCharm = true;
		return this;
	}

	/** This recipe makes the charm Pure (the charm itself must already be owned). */
	CharmRecipeBuilder pure() {
		this.pure = true;
		return this;
	}

	void save(RecipeOutput output) {
		Identifier id = BuiltInRegistries.ITEM.getKey(this.result);
		ResourceKey<net.minecraft.world.item.crafting.Recipe<?>> recipeKey =
				ResourceKey.create(Registries.RECIPE, id.withPrefix(this.pure ? "charm/pure_" : "charm/"));
		output.accept(recipeKey, new CharmRecipe(this.pattern.isEmpty() ? Optional.empty() : Optional.of(ShapedRecipePattern.of(this.key, this.pattern)), this.result, List.copyOf(this.requires), this.everyOtherCharm, this.pure), null);
	}
}
