package org.roview.randywinterclassic26.client;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.ChatFormatting;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.data.AtlasIds;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.contents.objects.AtlasSprite;
import net.minecraft.resources.Identifier;

import org.roview.randywinterclassic26.network.TabCharmsPayload;

/** The player list: the chest charm's icon before each name and the charm total after it (PlayerTabOverlayMixin). */
public final class TabCharmsClient {
	private static final Map<UUID, TabCharmsPayload.Entry> ENTRIES = new HashMap<>();

	private TabCharmsClient() {
	}

	public static void init() {
		ClientPlayNetworking.registerGlobalReceiver(TabCharmsPayload.TYPE, (payload, context) -> {
			ENTRIES.clear();
			payload.entries().forEach(entry -> ENTRIES.put(entry.player(), entry));
		});
		ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> ENTRIES.clear());
	}

	public static Component decorate(UUID player, Component name) {
		TabCharmsPayload.Entry entry = ENTRIES.get(player);
		if (entry == null) {
			return name;
		}
		MutableComponent line = Component.empty();
		if (entry.emblem().isPresent()) {
			Identifier id = BuiltInRegistries.ITEM.getKey(entry.emblem().get());
			line.append(Component.object(new AtlasSprite(AtlasIds.ITEMS, id.withPrefix("item/"))).withStyle(ChatFormatting.WHITE)).append(" ");
		} else {
			// The same width, so names line up.
			line.append("   ");
		}
		return line.append(name).append(Component.literal("  " + entry.charms()).withStyle(ChatFormatting.GOLD));
	}
}
