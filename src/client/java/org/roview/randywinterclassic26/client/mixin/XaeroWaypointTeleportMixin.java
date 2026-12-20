package org.roview.randywinterclassic26.client.mixin;

import net.minecraft.client.gui.screens.Screen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import org.roview.randywinterclassic26.client.WaypointTeleportClient;

/**
 * Enderman + Super Map Charms: Xaero's "Teleport" on a waypoint (its waypoint screen and its world map menu both end
 * here) sends a chat command that needs operator rights. For charm wearers we send our own request instead. Targeted
 * by name (Xaero isn't compiled against); if an update moves this method, the client fails to start instead of
 * quietly losing the feature.
 */
@Pseudo
@Mixin(targets = "xaero.hud.minimap.waypoint.WaypointTeleport", remap = false)
abstract class XaeroWaypointTeleportMixin {
	@Inject(method = "teleportToWaypoint(Lxaero/common/minimap/waypoints/Waypoint;Lxaero/hud/minimap/world/MinimapWorld;"
			+ "Lnet/minecraft/client/gui/screens/Screen;Z)V", at = @At("HEAD"), cancellable = true, require = 1)
	private void randywinterclassic26$charmTeleport(@Coerce Object waypoint, @Coerce Object world, Screen screen, boolean confirmed,
			CallbackInfo ci) {
		if (WaypointTeleportClient.handle(waypoint, world)) {
			ci.cancel();
		}
	}
}
