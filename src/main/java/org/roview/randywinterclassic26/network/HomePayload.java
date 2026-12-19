package org.roview.randywinterclassic26.network;

import net.minecraft.core.GlobalPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

import org.roview.randywinterclassic26.RandyWinterClassic26;

/** Server to client: where a Homeward Charm wearer respawns (bed, anchor or world spawn). Sent once a second. */
public record HomePayload(GlobalPos home) implements CustomPacketPayload {
	public static final Type<HomePayload> TYPE = new Type<>(RandyWinterClassic26.id("home"));
	public static final StreamCodec<RegistryFriendlyByteBuf, HomePayload> CODEC = StreamCodec.composite(
			GlobalPos.STREAM_CODEC, HomePayload::home,
			HomePayload::new);

	@Override
	public Type<? extends CustomPacketPayload> type() {
		return TYPE;
	}
}
