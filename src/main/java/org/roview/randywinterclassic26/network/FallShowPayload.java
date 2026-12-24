package org.roview.randywinterclassic26.network;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.world.phys.Vec3;

import org.roview.randywinterclassic26.RandyWinterClassic26;

/**
 * Server to clients: the Viltrumite fell at {@code at} (ShrimpFall), so draw the show's light there, or
 * ({@code running} false) every show has been stopped.
 */
public record FallShowPayload(Vec3 at, boolean running) implements CustomPacketPayload {
	public static final Type<FallShowPayload> TYPE = new Type<>(RandyWinterClassic26.id("fall_show"));
	public static final StreamCodec<RegistryFriendlyByteBuf, FallShowPayload> CODEC = StreamCodec.composite(
			Vec3.STREAM_CODEC, FallShowPayload::at,
			ByteBufCodecs.BOOL, FallShowPayload::running,
			FallShowPayload::new);

	@Override
	public Type<? extends CustomPacketPayload> type() {
		return TYPE;
	}
}
