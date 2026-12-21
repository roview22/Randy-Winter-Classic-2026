package org.roview.randywinterclassic26.test;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;

import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTestHelper;

import org.roview.randywinterclassic26.RandyWinterClassic26;
import org.roview.randywinterclassic26.item.ModSounds;

/** The Viltrumite's flight music: registered, listed in sounds.json, and its file is really in the mod. */
public class FlightSoundTests {
	private static byte[] resource(String path) throws IOException {
		try (InputStream in = ModSounds.class.getResourceAsStream(path)) {
			if (in == null) {
				throw new IOException("missing resource " + path);
			}
			return in.readAllBytes();
		}
	}

	@GameTest
	public void flightSoundIsRegisteredAndShipped(GameTestHelper helper) throws IOException {
		helper.assertTrue(BuiltInRegistries.SOUND_EVENT.containsKey(RandyWinterClassic26.id("viltrumite_flight")), "sound event registered");
		byte[] ogg = resource("/assets/randywinterclassic26/sounds/viltrumite_flight.ogg");
		helper.assertValueEqual(new String(ogg, 0, 4, StandardCharsets.US_ASCII), "OggS", "an Ogg file");
		String json = new String(resource("/assets/randywinterclassic26/sounds.json"), StandardCharsets.UTF_8);
		helper.assertTrue(json.contains("\"viltrumite_flight\"") && json.contains("randywinterclassic26:viltrumite_flight"), "listed in sounds.json");
		helper.succeed();
	}
}
