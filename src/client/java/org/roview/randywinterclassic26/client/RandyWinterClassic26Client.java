package org.roview.randywinterclassic26.client;

import net.fabricmc.api.ClientModInitializer;

import org.roview.randywinterclassic26.client.flight.SupermanPose;

public class RandyWinterClassic26Client implements ClientModInitializer {
	@Override
	public void onInitializeClient() {
		SupermanPose.init();
	}
}
