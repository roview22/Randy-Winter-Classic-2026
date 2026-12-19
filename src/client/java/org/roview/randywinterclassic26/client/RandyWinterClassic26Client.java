package org.roview.randywinterclassic26.client;

import net.fabricmc.api.ClientModInitializer;

import org.roview.randywinterclassic26.client.beam.HeartbeamClient;
import org.roview.randywinterclassic26.client.flight.SupermanPose;
import org.roview.randywinterclassic26.client.hud.HomewardHud;
import org.roview.randywinterclassic26.client.render.DroppedCharmEffects;
import org.roview.randywinterclassic26.client.render.CharmLayer;
import org.roview.randywinterclassic26.client.charms.CharmsClient;

public class RandyWinterClassic26Client implements ClientModInitializer {
	@Override
	public void onInitializeClient() {
		SupermanPose.init();
		CharmLayer.register();
		DroppedCharmEffects.init();
		CharmsClient.init();
		HeartbeamClient.init();
		HomewardHud.init();
	}
}
