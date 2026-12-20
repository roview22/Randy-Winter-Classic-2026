package org.roview.randywinterclassic26.network;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

import org.roview.randywinterclassic26.RandyWinterClassic26;

/** Client to server: morph into what I'm looking at, or change back (Mimic and Prop Charms). */
public record MorphPayload() implements CustomPacketPayload {
	public static final MorphPayload INSTANCE = new MorphPayload();
	public static final Type<MorphPayload> TYPE = new Type<>(RandyWinterClassic26.id("morph"));
	public static final StreamCodec<RegistryFriendlyByteBuf, MorphPayload> CODEC = StreamCodec.unit(INSTANCE);

	@Override
	public Type<? extends CustomPacketPayload> type() {
		return TYPE;
	}
}
