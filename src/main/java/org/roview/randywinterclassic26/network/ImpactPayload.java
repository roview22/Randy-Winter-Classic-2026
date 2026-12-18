package org.roview.randywinterclassic26.network;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

import org.roview.randywinterclassic26.RandyWinterClassic26;

/** Client to server: a flying Viltrumite slammed into something, losing {@code speed} blocks/tick of velocity. */
public record ImpactPayload(float speed) implements CustomPacketPayload {
	public static final Type<ImpactPayload> TYPE = new Type<>(RandyWinterClassic26.id("impact"));
	public static final StreamCodec<RegistryFriendlyByteBuf, ImpactPayload> CODEC = StreamCodec.composite(
			ByteBufCodecs.FLOAT, ImpactPayload::speed,
			ImpactPayload::new);

	@Override
	public Type<? extends CustomPacketPayload> type() {
		return TYPE;
	}
}
