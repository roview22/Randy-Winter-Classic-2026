package org.roview.randywinterclassic26.network;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

import org.roview.randywinterclassic26.RandyWinterClassic26;

/** Server to clients: entity {@code entityId} started a Heartbeam (charge, then fire). Clients draw it themselves. */
public record BeamPayload(int entityId) implements CustomPacketPayload {
	public static final Type<BeamPayload> TYPE = new Type<>(RandyWinterClassic26.id("beam"));
	public static final StreamCodec<RegistryFriendlyByteBuf, BeamPayload> CODEC = StreamCodec.composite(
			ByteBufCodecs.VAR_INT, BeamPayload::entityId,
			BeamPayload::new);

	@Override
	public Type<? extends CustomPacketPayload> type() {
		return TYPE;
	}
}
