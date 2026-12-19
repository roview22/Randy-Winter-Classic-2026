package org.roview.randywinterclassic26.client;

import net.fabricmc.api.ClientModInitializer;

import org.roview.randywinterclassic26.client.beam.HeartbeamClient;
import org.roview.randywinterclassic26.client.flight.SupermanPose;
import org.roview.randywinterclassic26.client.hud.HomewardHud;
import org.roview.randywinterclassic26.client.render.DroppedEmblemEffects;
import org.roview.randywinterclassic26.client.render.EmblemLayer;
import org.roview.randywinterclassic26.client.totems.TotemsClient;

public class RandyWinterClassic26Client implements ClientModInitializer {
	@Override
	public void onInitializeClient() {
		SupermanPose.init();
		EmblemLayer.register();
		DroppedEmblemEffects.init();
		TotemsClient.init();
		HeartbeamClient.init();
		HomewardHud.init();
	}
}
