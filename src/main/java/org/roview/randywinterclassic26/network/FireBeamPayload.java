package org.roview.randywinterclassic26.network;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

import org.roview.randywinterclassic26.RandyWinterClassic26;

/** Client to server: the Heartbeam key was pressed. */
public record FireBeamPayload() implements CustomPacketPayload {
	public static final FireBeamPayload INSTANCE = new FireBeamPayload();
	public static final Type<FireBeamPayload> TYPE = new Type<>(RandyWinterClassic26.id("fire_beam"));
	public static final StreamCodec<RegistryFriendlyByteBuf, FireBeamPayload> CODEC = StreamCodec.unit(INSTANCE);

	@Override
	public Type<? extends CustomPacketPayload> type() {
		return TYPE;
	}
}
