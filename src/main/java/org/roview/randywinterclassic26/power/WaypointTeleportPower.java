package org.roview.randywinterclassic26.power;

import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

import org.roview.randywinterclassic26.charm.Charm;
import org.roview.randywinterclassic26.item.ModItems;
import org.roview.randywinterclassic26.network.WaypointTeleportPayload;

/**
 * Enderman Charm together with the Super Map Charm (which has waypoints): Xaero's "Teleport" on a waypoint works for
 * everyone, with no operator rights. Xaero's waypoints live only on the client, so the client says where
 * (XaeroWaypointTeleportMixin); the server checks the charms and the cooldown and finds room to stand.
 * Same dimension only. The client is trusted about the coordinates, as with any waypoint mod.
 */
public final class WaypointTeleportPower {
	public static final int COOLDOWN_TICKS = 200;
	/** How far up, then down, from the waypoint to look for room to stand. */
	public static final int SEARCH = 16;

	private WaypointTeleportPower() {
	}

	public static void init() {
		PayloadTypeRegistry.serverboundPlay().register(WaypointTeleportPayload.TYPE, WaypointTeleportPayload.CODEC);
		ServerPlayNetworking.registerGlobalReceiver(WaypointTeleportPayload.TYPE,
				(payload, context) -> teleport(context.player(), new BlockPos(payload.x(), payload.y(), payload.z())));
	}

	/** Whether the player has the charm pair. Also used by the client, which knows what everyone wears. */
	public static boolean mayUse(Player player) {
		return Charm.isWearing(player, ModItems.ENDERMAN_CHARM) && Charm.isWearing(player, ModItems.SUPER_MAP_CHARM);
	}

	/** Returns whether the player moved. */
	public static boolean teleport(ServerPlayer player, BlockPos waypoint) {
		if (!mayUse(player) || !player.isAlive() || player.isSpectator()) {
			return false;
		}
		int wait = Cooldowns.remainingTicks(player, Cooldowns.WAYPOINT_TELEPORT);
		if (wait > 0) {
			player.sendOverlayMessage(Component.translatable("gui.randywinterclassic26.waypoint_recharging", (wait + 19) / 20));
			return false;
		}
		ServerLevel level = player.level();
		Vec3 to = standingPlace(player, waypoint);
		if (to == null) {
			player.sendOverlayMessage(Component.translatable("gui.randywinterclassic26.teleport_nowhere"));
			return false;
		}
		EndermanPower.effects(level, player.position());
		player.stopRiding();
		player.teleportTo(to.x, to.y, to.z);
		player.resetFallDistance();
		EndermanPower.effects(level, to);
		player.setAttached(Cooldowns.WAYPOINT_TELEPORT, level.getGameTime() + COOLDOWN_TICKS);
		return true;
	}

	/** The waypoint itself if there's room, else the nearest room above it, then below it; null if there's none. */
	public static @Nullable Vec3 standingPlace(ServerPlayer player, BlockPos waypoint) {
		ServerLevel level = player.level();
		if (!level.getWorldBorder().isWithinBounds(waypoint)) {
			return null;
		}
		level.getChunk(waypoint); // load it: blocks of an unloaded chunk read as empty
		for (int i = 0; i <= SEARCH * 2; i++) {
			int offset = i <= SEARCH ? i : SEARCH - i;
			int y = waypoint.getY() + offset;
			if (y < level.getMinY() || y > level.getMaxY()) {
				continue;
			}
			Vec3 at = Vec3.atBottomCenterOf(new BlockPos(waypoint.getX(), y, waypoint.getZ()));
			if (EndermanPower.fits(player, at)) {
				return at;
			}
		}
		return null;
	}
}
