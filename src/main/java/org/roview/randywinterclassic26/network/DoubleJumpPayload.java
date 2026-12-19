package org.roview.randywinterclassic26.network;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

import org.roview.randywinterclassic26.RandyWinterClassic26;

/** Client to server: the player jumped again in mid-air (Wings Charm). */
public record DoubleJumpPayload() implements CustomPacketPayload {
	public static final DoubleJumpPayload INSTANCE = new DoubleJumpPayload();
	public static final Type<DoubleJumpPayload> TYPE = new Type<>(RandyWinterClassic26.id("double_jump"));
	public static final StreamCodec<RegistryFriendlyByteBuf, DoubleJumpPayload> CODEC = StreamCodec.unit(INSTANCE);

	@Override
	public Type<? extends CustomPacketPayload> type() {
		return TYPE;
	}
}
