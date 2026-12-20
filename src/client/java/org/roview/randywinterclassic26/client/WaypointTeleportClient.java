package org.roview.randywinterclassic26.client;

import java.lang.reflect.Method;

import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;

import org.roview.randywinterclassic26.network.WaypointTeleportPayload;
import org.roview.randywinterclassic26.power.WaypointTeleportPower;

/**
 * Enderman + Super Map Charms: what happens when the player picks Teleport on a Xaero waypoint (see
 * XaeroWaypointTeleportMixin). Xaero's classes are read by reflection, since nothing compiles against Xaero.
 */
public final class WaypointTeleportClient {
	private WaypointTeleportClient() {
	}

	/** Returns true if the charms took over, so Xaero must not run its own (operator-only) command. */
	public static boolean handle(Object waypoint, Object world) {
		Minecraft client = Minecraft.getInstance();
		LocalPlayer player = client.player;
		if (player == null || waypoint == null || !WaypointTeleportPower.mayUse(player)) {
			return false;
		}
		try {
			Object dimension = world == null ? null : call(world, "getDimId");
			if (dimension instanceof ResourceKey<?> key && !key.equals(player.level().dimension())) {
				message(player, "gui.randywinterclassic26.waypoint_other_dimension");
			} else if (!(Boolean) call(waypoint, "isYIncluded")) {
				message(player, "gui.randywinterclassic26.waypoint_no_height");
			} else {
				ClientPlayNetworking.send(new WaypointTeleportPayload((int) call(waypoint, "getX"), (int) call(waypoint, "getY"),
						(int) call(waypoint, "getZ")));
				client.gui.setScreen(null);
			}
		} catch (ReflectiveOperationException e) {
			throw new IllegalStateException("Xaero's waypoints changed", e);
		}
		return true;
	}

	private static Object call(Object target, String method) throws ReflectiveOperationException {
		Method m = target.getClass().getMethod(method);
		return m.invoke(target);
	}

	private static void message(LocalPlayer player, String key) {
		player.sendSystemMessage(Component.translatable(key));
	}
}
