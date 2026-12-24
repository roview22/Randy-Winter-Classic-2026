package org.roview.randywinterclassic26.charm;

import java.util.List;
import java.util.Optional;

import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;

import org.roview.randywinterclassic26.network.TabCharmsPayload;

/** Keeps every client's player list up to date with everyone's charm total and chest charm. */
public final class TabCharms {
	/** How often changes are looked for. */
	private static final int PERIOD = 10;
	private static List<TabCharmsPayload.Entry> sent = List.of();

	private TabCharms() {
	}

	static void init() {
		PayloadTypeRegistry.clientboundPlay().register(TabCharmsPayload.TYPE, TabCharmsPayload.CODEC);
		// Someone new has nothing yet: send again at the next check.
		ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> sent = List.of());
		ServerTickEvents.END_SERVER_TICK.register(TabCharms::tick);
	}

	public static TabCharmsPayload.Entry entry(ServerPlayer player) {
		ItemStack shown = Charm.displayed(player);
		return new TabCharmsPayload.Entry(player.getUUID(), Charm.collection(player).size(),
				shown.isEmpty() ? Optional.empty() : Optional.of(shown.getItem()));
	}

	private static void tick(MinecraftServer server) {
		if (server.getTickCount() % PERIOD != 0) {
			return;
		}
		List<TabCharmsPayload.Entry> now = server.getPlayerList().getPlayers().stream().map(TabCharms::entry).toList();
		if (!now.equals(sent)) {
			sent = now;
			TabCharmsPayload payload = new TabCharmsPayload(now);
			server.getPlayerList().getPlayers().forEach(player -> ServerPlayNetworking.send(player, payload));
		}
	}
}
