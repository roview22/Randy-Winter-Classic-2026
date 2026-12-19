package org.roview.randywinterclassic26.network;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

import org.roview.randywinterclassic26.RandyWinterClassic26;

/** Client to server: open my ender chest (Ender Chest Charm). */
public record OpenEnderChestPayload() implements CustomPacketPayload {
	public static final OpenEnderChestPayload INSTANCE = new OpenEnderChestPayload();
	public static final Type<OpenEnderChestPayload> TYPE = new Type<>(RandyWinterClassic26.id("open_ender_chest"));
	public static final StreamCodec<RegistryFriendlyByteBuf, OpenEnderChestPayload> CODEC = StreamCodec.unit(INSTANCE);

	@Override
	public Type<? extends CustomPacketPayload> type() {
		return TYPE;
	}
}
