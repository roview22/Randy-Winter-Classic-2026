package org.roview.randywinterclassic26.charm;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.function.Consumer;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.advancements.AdvancementHolder;
import net.minecraft.advancements.DisplayInfo;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Item;
import org.jspecify.annotations.Nullable;

import org.roview.randywinterclassic26.RandyWinterClassic26;
import org.roview.randywinterclassic26.item.ModItems;

/**
 * Posts the mod's advancements, and each notch, Shrimp Fragment and Pure charm unlocked, to a Discord channel through a webhook (server side only). Set up in
 * config/randywinterclassic26.json: "discord_webhook_url" (empty = off) and "discord_min_rarity" (charms of this rarity or
 * stronger are announced; notches, fragments, Pure charms and collect-everything always are). Messages are queued and
 * sent from a background thread, at most a few a second, so a slow Discord never slows the server; mentions are off.
 */
public final class DiscordAnnouncer {
	public static final String CONFIG_FILE = "randywinterclassic26.json";
	private static final String URL_KEY = "discord_webhook_url";
	private static final String RARITY_KEY = "discord_min_rarity";
	/** Discord allows 10 embeds per message and about 30 messages a minute per webhook. */
	private static final int BATCH = 10;
	private static final long PAUSE_MS = 2300L;
	private static final int GOLD = 0xFFD34A;

	/** The settings: where to post (null = nowhere) and the weakest charm rarity to announce. */
	public record Config(@Nullable String webhookUrl, CharmRarity minRarity) {
		static final Config OFF = new Config(null, CharmRarity.RARE);

		public boolean enabled() {
			return this.webhookUrl != null;
		}
	}

	private static Config config = Config.OFF;
	/** Where a finished JSON payload goes: the webhook sender, or a test's list. */
	private static Consumer<JsonObject> sink = DiscordAnnouncer::enqueue;
	private static final LinkedBlockingQueue<JsonObject> QUEUE = new LinkedBlockingQueue<>();
	private static @Nullable Thread sender;
	private static Map<String, String> lang = Map.of();

	private DiscordAnnouncer() {
	}

	static void init() {
		ServerLifecycleEvents.SERVER_STARTING.register(server -> {
			config = load(FabricLoader.getInstance().getConfigDir().resolve(CONFIG_FILE));
			lang = loadLang();
		});
	}

	/** Reads the config, writing a template first if there is none. Anything wrong just turns announcing off. */
	static Config load(Path file) {
		try {
			if (!Files.exists(file)) {
				JsonObject template = new JsonObject();
				template.addProperty(URL_KEY, "");
				template.addProperty(RARITY_KEY, CharmRarity.RARE.name());
				Files.createDirectories(file.getParent());
				Files.writeString(file, new com.google.gson.GsonBuilder().setPrettyPrinting().create().toJson(template) + "\n");
				return Config.OFF;
			}
			JsonObject json = JsonParser.parseString(Files.readString(file)).getAsJsonObject();
			String url = json.has(URL_KEY) ? json.get(URL_KEY).getAsString().trim() : "";
			CharmRarity min = CharmRarity.RARE;
			if (json.has(RARITY_KEY)) {
				try {
					min = CharmRarity.valueOf(json.get(RARITY_KEY).getAsString().trim().toUpperCase(Locale.ROOT));
				} catch (IllegalArgumentException e) {
					RandyWinterClassic26.LOGGER.warn("{}: unknown {}, using RARE (valid: COMMON, UNCOMMON, RARE, EPIC, LEGENDARY, MYTHIC)", CONFIG_FILE, RARITY_KEY);
				}
			}
			if (url.isEmpty()) {
				return new Config(null, min);
			}
			if (!url.startsWith("https://discord.com/api/webhooks/") && !url.startsWith("https://discordapp.com/api/webhooks/")) {
				RandyWinterClassic26.LOGGER.warn("{}: {} is not a Discord webhook address, announcements are off", CONFIG_FILE, URL_KEY);
				return new Config(null, min);
			}
			RandyWinterClassic26.LOGGER.info("Discord announcements are on (charms of {} and above)", min);
			return new Config(url, min);
		} catch (IOException | RuntimeException e) {
			RandyWinterClassic26.LOGGER.warn("Couldn't read {}: {}. Discord announcements are off.", CONFIG_FILE, e.toString());
			return Config.OFF;
		}
	}

	/** The mod's own English texts: a dedicated server has no mod language files loaded, so names come from here. */
	private static Map<String, String> loadLang() {
		try (InputStream in = DiscordAnnouncer.class.getResourceAsStream("/assets/randywinterclassic26/lang/en_us.json")) {
			if (in == null) {
				return Map.of();
			}
			Map<String, String> map = new HashMap<>();
			JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject()
					.entrySet().forEach(entry -> map.put(entry.getKey(), entry.getValue().getAsString()));
			return map;
		} catch (IOException | RuntimeException e) {
			return Map.of();
		}
	}

	/** For tests: use these settings and hand payloads to {@code testSink} instead of Discord. Null sink = the real one. */
	public static void configureForTest(@Nullable Config testConfig, @Nullable Consumer<JsonObject> testSink) {
		config = testConfig == null ? Config.OFF : testConfig;
		sink = testSink == null ? DiscordAnnouncer::enqueue : testSink;
		if (lang.isEmpty()) {
			lang = loadLang();
		}
	}

	public static Config testConfig(String url, CharmRarity min) {
		return new Config(url, min);
	}

	/** Called when a player has just completed one of the mod's advancements. */
	static void announce(ServerPlayer player, AdvancementHolder advancement) {
		if (!config.enabled()) {
			return;
		}
		JsonObject embed = embed(player.getName().getString(), advancement, config.minRarity());
		if (embed != null) {
			send(embed);
		}
	}

	// ---- Progress that isn't one advancement per step. Always announced, whatever the rarity setting.

	/** A notch was just unlocked; {@code capacity} is how many the player now has. */
	static void notch(ServerPlayer player, int capacity) {
		progress(player, " unlocked a charm notch (" + capacity + "/" + Charm.NOTCHES + ")");
		if (capacity == Charm.NOTCHES) {
			progress(player, " unlocked **all " + Charm.NOTCHES + " charm notches**!");
		}
	}

	/** A charm was just made Pure. Making them all Pure has its own advancement. */
	static void pureCharm(ServerPlayer player, Item charm, int count) {
		progress(player, " made **" + itemName(charm) + "** Pure (" + count + "/" + ModItems.PURE_FLOWERS.size() + ")");
	}

	/** A Shrimp Fragment was just obtained; {@code count} is how many the player now has. */
	static void fragment(ServerPlayer player, Item fragment, int count) {
		progress(player, " obtained the **" + itemName(fragment) + "** (" + count + "/" + ShrimpFragments.ALL.size() + ")");
		if (count == ShrimpFragments.ALL.size()) {
			progress(player, " collected **all four Shrimp Fragments**!");
		}
	}

	private static String itemName(Item item) {
		return escape(name(Component.translatable(item.getDescriptionId())));
	}

	private static void progress(ServerPlayer player, String did) {
		if (config.enabled()) {
			send(embed("**" + escape(player.getName().getString()) + "**" + did, GOLD));
		}
	}

	private static JsonObject embed(String text, int color) {
		JsonObject embed = new JsonObject();
		embed.addProperty("description", text);
		embed.addProperty("color", color);
		return embed;
	}

	private static void send(JsonObject embed) {
		JsonObject payload = new JsonObject();
		// Never ping anyone, whatever a player is called.
		JsonObject mentions = new JsonObject();
		mentions.add("parse", new JsonArray());
		payload.add("allowed_mentions", mentions);
		JsonArray embeds = new JsonArray();
		embeds.add(embed);
		payload.add("embeds", embeds);
		sink.accept(payload);
	}

	/** The embed for this advancement, or null when it isn't announced (a charm below the minimum rarity). */
	static @Nullable JsonObject embed(String playerName, AdvancementHolder advancement, CharmRarity min) {
		String path = advancement.id().getPath();
		CharmItem charm = ModItems.CHARMS.stream().filter(item -> path.equals("charms/" + BuiltInRegistries.ITEM.getKey(item).getPath())).findFirst().orElse(null);
		String who = "**" + escape(playerName) + "**";
		String text;
		int color;
		if (charm != null) {
			if (!charm.rarity().atLeast(min)) {
				return null;
			}
			text = who + " crafted **" + escape(name(Component.translatable(charm.getDescriptionId()))) + "** (" + escape(name(Component.translatable(charm.rarity().translationKey()))) + ")";
			color = charm.rarity().color();
		} else {
			DisplayInfo display = advancement.value().display().orElse(null);
			if (display == null) {
				return null;
			}
			text = switch (path) {
				// Each fragment and each Pure charm is announced by name instead.
				case "charms/shrimp_fragment", "charms/pure_any" -> null;
				case "charms/all" -> who + " collected **every charm**!";
				case "charms/pure_all" -> who + " made **every charm Pure**!";
				default -> who + " earned **" + escape(name(display.title())) + "**";
			};
			color = GOLD;
		}
		return text == null ? null : embed(text, color);
	}

	/** A component's English text, from the mod's own language file when it is a translation key. */
	private static String name(Component component) {
		if (component.getContents() instanceof TranslatableContents translatable) {
			return lang.getOrDefault(translatable.getKey(), component.getString());
		}
		return component.getString();
	}

	/** Discord markdown and mention characters in a name are made harmless. */
	static String escape(String text) {
		StringBuilder out = new StringBuilder();
		for (char c : text.toCharArray()) {
			if ("\\*_~`|>:@#[]()<".indexOf(c) >= 0) {
				out.append('\\');
			}
			out.append(c);
		}
		return out.toString();
	}

	// ---- Sending

	private static synchronized void enqueue(JsonObject payload) {
		QUEUE.add(payload);
		if (sender == null) {
			sender = new Thread(DiscordAnnouncer::sendLoop, "randywinterclassic26-discord");
			sender.setDaemon(true);
			sender.start();
		}
	}

	private static void sendLoop() {
		HttpClient client = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(10)).build();
		while (true) {
			try {
				JsonObject first = QUEUE.take();
				Thread.sleep(1000L); // let a burst gather into one message
				List<JsonObject> batch = new ArrayList<>();
				batch.add(first);
				QUEUE.drainTo(batch, BATCH - 1);
				JsonArray embeds = new JsonArray();
				for (JsonObject payload : batch) {
					payload.getAsJsonArray("embeds").forEach(embeds::add);
				}
				JsonObject body = new JsonObject();
				body.add("allowed_mentions", first.get("allowed_mentions"));
				body.add("embeds", embeds);
				long wait = post(client, body.toString());
				Thread.sleep(wait);
			} catch (InterruptedException e) {
				return;
			} catch (RuntimeException e) {
				RandyWinterClassic26.LOGGER.warn("Discord announcement failed: {}", e.toString());
			}
		}
	}

	/** Sends one message; returns how long to wait before the next (longer when Discord asks us to slow down). */
	private static long post(HttpClient client, String json) {
		String url = config.webhookUrl();
		if (url == null) {
			return PAUSE_MS;
		}
		try {
			HttpRequest request = HttpRequest.newBuilder(URI.create(url)).timeout(Duration.ofSeconds(15))
					.header("Content-Type", "application/json").POST(HttpRequest.BodyPublishers.ofString(json)).build();
			HttpResponse<String> response = client.send(request, HttpResponse.BodyHandlers.ofString());
			if (response.statusCode() == 429) {
				long seconds = response.headers().firstValue("Retry-After").map(value -> (long) Math.ceil(Double.parseDouble(value))).orElse(5L);
				RandyWinterClassic26.LOGGER.warn("Discord asked us to slow down for {} s", seconds);
				return Math.max(PAUSE_MS, seconds * 1000L);
			}
			if (response.statusCode() / 100 != 2) {
				// The address is deliberately not logged: it is a secret.
				RandyWinterClassic26.LOGGER.warn("Discord answered {} to an announcement", response.statusCode());
			}
		} catch (IOException | RuntimeException e) {
			RandyWinterClassic26.LOGGER.warn("Couldn't reach Discord: {}", e.toString());
		} catch (InterruptedException e) {
			Thread.currentThread().interrupt();
		}
		return PAUSE_MS;
	}
}
