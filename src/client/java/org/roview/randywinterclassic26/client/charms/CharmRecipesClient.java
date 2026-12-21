package org.roview.randywinterclassic26.client.charms;

import java.util.HashMap;
import java.util.Map;

import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.world.item.Item;
import org.jspecify.annotations.Nullable;

import org.roview.randywinterclassic26.network.CharmRecipesPayload;
import org.roview.randywinterclassic26.recipe.CharmRecipe;

/** The server's charm recipes, kept for the Charms screen's recipe preview. */
public final class CharmRecipesClient {
	private static final Map<Item, CharmRecipe> BY_RESULT = new HashMap<>();
	private static final Map<Item, CharmRecipe> PURE_BY_RESULT = new HashMap<>();

	private CharmRecipesClient() {
	}

	public static void init() {
		ClientPlayNetworking.registerGlobalReceiver(CharmRecipesPayload.TYPE, (payload, context) -> {
			BY_RESULT.clear();
			PURE_BY_RESULT.clear();
			for (CharmRecipe recipe : payload.recipes()) {
				(recipe.pure() ? PURE_BY_RESULT : BY_RESULT).put(recipe.result(), recipe);
			}
		});
	}

	/** The recipe that makes the charm Pure, or null if it can't be. */
	public static @Nullable CharmRecipe pureRecipeFor(Item charm) {
		return PURE_BY_RESULT.get(charm);
	}

	public static @Nullable CharmRecipe recipeFor(Item charm) {
		return BY_RESULT.get(charm);
	}
}
