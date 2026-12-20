package org.roview.randywinterclassic26.network;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

import org.roview.randywinterclassic26.RandyWinterClassic26;

/** Client to server: teleport me to this waypoint of mine (Enderman Charm with the Super Map Charm). */
public record WaypointTeleportPayload(int x, int y, int z) implements CustomPacketPayload {
	public static final Type<WaypointTeleportPayload> TYPE = new Type<>(RandyWinterClassic26.id("waypoint_teleport"));
	public static final StreamCodec<RegistryFriendlyByteBuf, WaypointTeleportPayload> CODEC = StreamCodec.composite(
			ByteBufCodecs.VAR_INT, WaypointTeleportPayload::x,
			ByteBufCodecs.VAR_INT, WaypointTeleportPayload::y,
			ByteBufCodecs.VAR_INT, WaypointTeleportPayload::z,
			WaypointTeleportPayload::new);

	@Override
	public Type<? extends CustomPacketPayload> type() {
		return TYPE;
	}
}
