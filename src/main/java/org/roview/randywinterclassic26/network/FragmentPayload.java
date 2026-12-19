package org.roview.randywinterclassic26.network;

import net.minecraft.core.registries.Registries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.world.item.Item;

import org.roview.randywinterclassic26.RandyWinterClassic26;

/** Server to client: you just obtained this Shrimp Fragment; play the animation. */
public record FragmentPayload(Item fragment) implements CustomPacketPayload {
	public static final Type<FragmentPayload> TYPE = new Type<>(RandyWinterClassic26.id("fragment"));
	public static final StreamCodec<RegistryFriendlyByteBuf, FragmentPayload> CODEC = StreamCodec.composite(
			ByteBufCodecs.registry(Registries.ITEM), FragmentPayload::fragment,
			FragmentPayload::new);

	@Override
	public Type<? extends CustomPacketPayload> type() {
		return TYPE;
	}
}
