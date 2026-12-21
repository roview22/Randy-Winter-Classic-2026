package org.roview.randywinterclassic26.network;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

import org.roview.randywinterclassic26.RandyWinterClassic26;

/** Client to server: the brush key went down ({@code holding}) or up (Toothbrush Charm). */
public record BrushPayload(boolean holding) implements CustomPacketPayload {
	public static final Type<BrushPayload> TYPE = new Type<>(RandyWinterClassic26.id("brush"));
	public static final StreamCodec<RegistryFriendlyByteBuf, BrushPayload> CODEC = StreamCodec.composite(
			ByteBufCodecs.BOOL, BrushPayload::holding, BrushPayload::new);

	@Override
	public Type<? extends CustomPacketPayload> type() {
		return TYPE;
	}
}
