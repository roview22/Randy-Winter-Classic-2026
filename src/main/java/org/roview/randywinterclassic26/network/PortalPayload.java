package org.roview.randywinterclassic26.network;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

import org.roview.randywinterclassic26.RandyWinterClassic26;

/** Client to server: put a portal where I'm looking (Portal Charm). {@code colour} is 0 (blue) or 1 (orange). */
public record PortalPayload(int colour) implements CustomPacketPayload {
	public static final Type<PortalPayload> TYPE = new Type<>(RandyWinterClassic26.id("portal"));
	public static final StreamCodec<RegistryFriendlyByteBuf, PortalPayload> CODEC = StreamCodec.composite(
			ByteBufCodecs.VAR_INT, PortalPayload::colour, PortalPayload::new);

	@Override
	public Type<? extends CustomPacketPayload> type() {
		return TYPE;
	}
}
