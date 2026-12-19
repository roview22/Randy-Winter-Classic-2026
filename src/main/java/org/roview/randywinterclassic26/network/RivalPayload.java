package org.roview.randywinterclassic26.network;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

import org.roview.randywinterclassic26.RandyWinterClassic26;

/** Client to server: The Rival's keys ({@link #FLASHTIME}, {@link #PHASE_ON}, {@link #PHASE_OFF}). */
public record RivalPayload(int action) implements CustomPacketPayload {
	public static final int FLASHTIME = 0;
	public static final int PHASE_ON = 1;
	public static final int PHASE_OFF = 2;

	public static final Type<RivalPayload> TYPE = new Type<>(RandyWinterClassic26.id("rival"));
	public static final StreamCodec<RegistryFriendlyByteBuf, RivalPayload> CODEC = StreamCodec.composite(
			ByteBufCodecs.VAR_INT, RivalPayload::action,
			RivalPayload::new);

	@Override
	public Type<? extends CustomPacketPayload> type() {
		return TYPE;
	}
}
