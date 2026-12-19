package org.roview.randywinterclassic26.network;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

import org.roview.randywinterclassic26.RandyWinterClassic26;

/** Client to server: open the Charms menu (inventory button or keybind). */
public record OpenCharmsPayload() implements CustomPacketPayload {
	public static final OpenCharmsPayload INSTANCE = new OpenCharmsPayload();
	public static final Type<OpenCharmsPayload> TYPE = new Type<>(RandyWinterClassic26.id("open_charms"));
	public static final StreamCodec<RegistryFriendlyByteBuf, OpenCharmsPayload> CODEC = StreamCodec.unit(INSTANCE);

	@Override
	public Type<? extends CustomPacketPayload> type() {
		return TYPE;
	}
}
