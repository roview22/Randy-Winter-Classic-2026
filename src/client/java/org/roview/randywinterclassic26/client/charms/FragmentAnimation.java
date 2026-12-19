package org.roview.randywinterclassic26.client.charms;

import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.item.ItemStack;

import org.roview.randywinterclassic26.network.FragmentPayload;

/** A new Shrimp Fragment fills the screen the way a Totem of Undying does, in a burst of sparks. */
public final class FragmentAnimation {
	private FragmentAnimation() {
	}

	public static void init() {
		ClientPlayNetworking.registerGlobalReceiver(FragmentPayload.TYPE, (payload, context) -> {
			LocalPlayer player = context.player();
			player.displayItemActivation(new ItemStack(payload.fragment()));
			context.client().particleEngine.createTrackingEmitter(player, ParticleTypes.TOTEM_OF_UNDYING, 30);
		});
	}
}
