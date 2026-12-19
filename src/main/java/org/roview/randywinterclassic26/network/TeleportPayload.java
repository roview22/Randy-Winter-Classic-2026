package org.roview.randywinterclassic26.network;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

import org.roview.randywinterclassic26.RandyWinterClassic26;

/** Client to server: teleport to where I'm looking (Enderman Charm). */
public record TeleportPayload() implements CustomPacketPayload {
	public static final TeleportPayload INSTANCE = new TeleportPayload();
	public static final Type<TeleportPayload> TYPE = new Type<>(RandyWinterClassic26.id("teleport"));
	public static final StreamCodec<RegistryFriendlyByteBuf, TeleportPayload> CODEC = StreamCodec.unit(INSTANCE);

	@Override
	public Type<? extends CustomPacketPayload> type() {
		return TYPE;
	}
}
