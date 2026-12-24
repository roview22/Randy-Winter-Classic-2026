package org.roview.randywinterclassic26.client;

import net.fabricmc.api.ClientModInitializer;

import org.roview.randywinterclassic26.client.beam.HeartbeamClient;
import org.roview.randywinterclassic26.client.flight.SupermanPose;
import org.roview.randywinterclassic26.client.flight.ViltrumiteClient;
import org.roview.randywinterclassic26.client.speed.RivalClient;
import org.roview.randywinterclassic26.client.hud.CooldownHud;
import org.roview.randywinterclassic26.client.render.DroppedCharmEffects;
import org.roview.randywinterclassic26.client.render.CharmLayer;
import org.roview.randywinterclassic26.client.render.IcarusWingsLayer;
import org.roview.randywinterclassic26.client.charms.CharmsClient;
import org.roview.randywinterclassic26.client.zoom.ZoomClient;

public class RandyWinterClassic26Client implements ClientModInitializer {
	@Override
	public void onInitializeClient() {
		SupermanPose.init();
		org.roview.randywinterclassic26.client.render.FallShowRenderer.init();
		org.roview.randywinterclassic26.client.flight.FlightSoundClient.init();
		ViltrumiteClient.init();
		RivalClient.init();
		CharmLayer.register();
		IcarusWingsLayer.register();
		org.roview.randywinterclassic26.client.render.HatLayer.register();
		EndermanAndGuide.init();
		MorphClient.init();
		PortalClient.init();
		BrushClient.init();
		InventoryExtras.init();
		org.roview.randywinterclassic26.client.hud.CharmHud.init();
		org.roview.randywinterclassic26.client.charms.FragmentAnimation.init();
		DroppedCharmEffects.init();
		CharmsClient.init();
		HeartbeamClient.init();
		CooldownHud.init();
		ZoomClient.init();
		TabCharmsClient.init();
	}
}
