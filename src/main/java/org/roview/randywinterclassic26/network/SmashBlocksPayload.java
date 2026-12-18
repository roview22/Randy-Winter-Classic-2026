package org.roview.randywinterclassic26.network;

import java.util.List;

import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

import org.roview.randywinterclassic26.RandyWinterClassic26;
import org.roview.randywinterclassic26.power.ViltrumiteFlight;

/** Client to server: blocks a flying Viltrumite is about to plough through this tick. */
public record SmashBlocksPayload(List<BlockPos> positions) implements CustomPacketPayload {
	public static final Type<SmashBlocksPayload> TYPE = new Type<>(RandyWinterClassic26.id("smash_blocks"));
	public static final StreamCodec<RegistryFriendlyByteBuf, SmashBlocksPayload> CODEC = StreamCodec.composite(
			BlockPos.STREAM_CODEC.apply(ByteBufCodecs.list(ViltrumiteFlight.MAX_SMASH_PER_TICK)), SmashBlocksPayload::positions,
			SmashBlocksPayload::new);

	@Override
	public Type<? extends CustomPacketPayload> type() {
		return TYPE;
	}
}
