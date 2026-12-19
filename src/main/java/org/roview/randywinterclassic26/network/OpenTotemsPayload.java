package org.roview.randywinterclassic26.network;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

import org.roview.randywinterclassic26.RandyWinterClassic26;

/** Client to server: open the Totems menu (inventory button or keybind). */
public record OpenTotemsPayload() implements CustomPacketPayload {
	public static final OpenTotemsPayload INSTANCE = new OpenTotemsPayload();
	public static final Type<OpenTotemsPayload> TYPE = new Type<>(RandyWinterClassic26.id("open_totems"));
	public static final StreamCodec<RegistryFriendlyByteBuf, OpenTotemsPayload> CODEC = StreamCodec.unit(INSTANCE);

	@Override
	public Type<? extends CustomPacketPayload> type() {
		return TYPE;
	}
}
