package org.roview.randywinterclassic26.client;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import net.minecraft.client.KeyMapping;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;

import org.roview.randywinterclassic26.RandyWinterClassic26;
import org.roview.randywinterclassic26.charm.Charm;
import org.roview.randywinterclassic26.power.ViltrumiteFlight;

/** The "Charms" section of Options > Controls > Key Binds, where all the mod's keys can be rebound. */
public final class CharmKeys {
	public static final KeyMapping.Category CATEGORY = KeyMapping.Category.register(RandyWinterClassic26.id("charms"));

	/**
	 * A Pure Shrimp Charm can be worn with charms that use its keys (V, C). One press does one thing: in Viltrumite
	 * flight the key is the Shrimp's, otherwise the other charm's.
	 */
	private static final Map<KeyMapping, Item> SHARED = new LinkedHashMap<>();
	private static final List<KeyMapping> SHRIMP = new ArrayList<>();

	private CharmKeys() {
	}

	/** Registers a key of another charm. */
	public static KeyMapping shared(Item charm, KeyMapping key) {
		SHARED.put(key, charm);
		return key;
	}

	/** Registers one of the Shrimp Charm's move keys. */
	public static KeyMapping shrimp(KeyMapping key) {
		SHRIMP.add(key);
		return key;
	}

	/** Whether another charm's key press belongs to the Shrimp Charm right now. */
	public static boolean takenByShrimp(Player player, KeyMapping key) {
		return ViltrumiteFlight.isFlying(player) && SHRIMP.stream().anyMatch(key::same);
	}

	/** Whether a Shrimp Charm key press belongs to another worn charm right now. */
	public static boolean leftToOthers(Player player, KeyMapping key) {
		return !ViltrumiteFlight.isFlying(player)
				&& SHARED.entrySet().stream().anyMatch(other -> other.getKey().same(key) && Charm.isWearing(player, other.getValue()));
	}
}
