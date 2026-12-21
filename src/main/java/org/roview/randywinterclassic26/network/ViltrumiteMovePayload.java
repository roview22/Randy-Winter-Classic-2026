package org.roview.randywinterclassic26.network;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

import org.roview.randywinterclassic26.RandyWinterClassic26;

/** Client to server: a Viltrumite used a move ({@link #PUNCH}, {@link #GRAB} or {@link #SLAM}). */
public record ViltrumiteMovePayload(int move) implements CustomPacketPayload {
	public static final int PUNCH = 0;
	public static final int GRAB = 1;
	public static final int SLAM = 2;
	public static final int GENTLE = 3;

	public static final Type<ViltrumiteMovePayload> TYPE = new Type<>(RandyWinterClassic26.id("viltrumite_move"));
	public static final StreamCodec<RegistryFriendlyByteBuf, ViltrumiteMovePayload> CODEC = StreamCodec.composite(
			ByteBufCodecs.VAR_INT, ViltrumiteMovePayload::move,
			ViltrumiteMovePayload::new);

	@Override
	public Type<? extends CustomPacketPayload> type() {
		return TYPE;
	}
}
