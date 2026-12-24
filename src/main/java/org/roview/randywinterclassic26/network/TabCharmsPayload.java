package org.roview.randywinterclassic26.network;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import net.minecraft.core.UUIDUtil;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.world.item.Item;

import org.roview.randywinterclassic26.RandyWinterClassic26;

/**
 * Server to client: what the player list shows for everyone online. Charm attachments only reach players who can see
 * each other (and collections only their owner), so the list needs its own message.
 */
public record TabCharmsPayload(List<Entry> entries) implements CustomPacketPayload {
	/** A player's charm total, and the charm on their chest if any. */
	public record Entry(UUID player, int charms, Optional<Item> emblem) {
		static final StreamCodec<RegistryFriendlyByteBuf, Entry> CODEC = StreamCodec.composite(
				UUIDUtil.STREAM_CODEC, Entry::player,
				ByteBufCodecs.VAR_INT, Entry::charms,
				ByteBufCodecs.optional(ByteBufCodecs.registry(Registries.ITEM)), Entry::emblem,
				Entry::new);
	}

	public static final Type<TabCharmsPayload> TYPE = new Type<>(RandyWinterClassic26.id("tab_charms"));
	public static final StreamCodec<RegistryFriendlyByteBuf, TabCharmsPayload> CODEC =
			Entry.CODEC.apply(ByteBufCodecs.list()).map(TabCharmsPayload::new, TabCharmsPayload::entries);

	@Override
	public Type<TabCharmsPayload> type() {
		return TYPE;
	}
}
