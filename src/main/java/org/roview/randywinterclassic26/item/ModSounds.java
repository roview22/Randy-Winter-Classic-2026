package org.roview.randywinterclassic26.item;

import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.sounds.SoundEvent;

import org.roview.randywinterclassic26.RandyWinterClassic26;

/** The mod's sounds (assets/randywinterclassic26/sounds.json and sounds/). */
public final class ModSounds {
	/** The Viltrumite's flight music, a mono file so it gets quieter with distance; carries 48 blocks (sounds.json). */
	public static final SoundEvent VILTRUMITE_FLIGHT = register("viltrumite_flight");

	/** The strike that opens the Viltrumite's fall. */
	public static final SoundEvent VILTRUMITE_GONG = register("viltrumite_gong");

	private ModSounds() {
	}

	private static SoundEvent register(String name) {
		var id = RandyWinterClassic26.id(name);
		return Registry.register(BuiltInRegistries.SOUND_EVENT, id, SoundEvent.createFixedRangeEvent(id, 48.0F));
	}

	public static void init() {
		// Loading the class registers the sounds.
	}
}
