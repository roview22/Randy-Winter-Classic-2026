package org.roview.randywinterclassic26.emblem;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;

import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentSyncPredicate;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Prediction;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemAttributeModifiers;

import org.roview.randywinterclassic26.RandyWinterClassic26;
import org.roview.randywinterclassic26.network.OpenTotemsPayload;

/**
 * Totem equipping, Hollow Knight charm style: nine totem slots share a budget of nine notches, and each totem
 * costs notches by rarity (EmblemRarity.notches). Only one totem per family (Basic/normal/Super X) can be worn.
 * Stored as a player attachment: saved, kept on death with keepInventory, and synced to every client that can see
 * the player (the chest render shows the rarest worn totem).
 */
public final class Emblem {
	public static final int SLOTS = 9;
	public static final int NOTCHES = 9;

	public static final AttachmentType<List<ItemStack>> TOTEMS = AttachmentRegistry.create(RandyWinterClassic26.id("totems"), builder -> builder
			.persistent(ItemStack.OPTIONAL_CODEC.listOf())
			.copyOnDeath()
			.syncWith(ItemStack.OPTIONAL_LIST_STREAM_CODEC, AttachmentSyncPredicate.all()));

	/** The old single emblem slot. Still read so worlds from before the notch system keep their emblem. */
	private static final AttachmentType<ItemStack> LEGACY_SLOT = AttachmentRegistry.create(RandyWinterClassic26.id("emblem"), builder -> builder
			.persistent(ItemStack.OPTIONAL_CODEC)
			.copyOnDeath());

	/** Totems whose attribute bonuses are currently applied to each player. Keyed by entity, so respawns start clean. */
	private static final Map<ServerPlayer, Set<EmblemItem>> APPLIED = new WeakHashMap<>();

	private Emblem() {
	}

	public static void init() {
		TotemMenu.init();
		PayloadTypeRegistry.serverboundPlay().register(OpenTotemsPayload.TYPE, OpenTotemsPayload.CODEC);
		ServerPlayNetworking.registerGlobalReceiver(OpenTotemsPayload.TYPE, (payload, context) -> openMenu(context.player()));
		ServerTickEvents.END_SERVER_TICK.register(Emblem::tick);
	}

	public static void openMenu(ServerPlayer player) {
		player.openMenu(new SimpleMenuProvider((id, inventory, p) -> new TotemMenu(id, inventory),
				Component.translatable("container.randywinterclassic26.totems")));
	}

	// ---- Slots

	public static ItemStack get(Player player, int slot) {
		List<ItemStack> totems = player.getAttached(TOTEMS);
		return totems != null && slot < totems.size() ? totems.get(slot) : ItemStack.EMPTY;
	}

	public static void set(Player player, int slot, ItemStack stack) {
		List<ItemStack> totems = new ArrayList<>(Collections.nCopies(SLOTS, ItemStack.EMPTY));
		boolean any = !stack.isEmpty();
		for (int i = 0; i < SLOTS; i++) {
			if (i != slot) {
				totems.set(i, get(player, i));
				any |= !totems.get(i).isEmpty();
			}
		}
		totems.set(slot, stack);
		if (any) {
			player.setAttached(TOTEMS, List.copyOf(totems));
		} else {
			player.removeAttached(TOTEMS);
		}
	}

	/** Every non-empty totem slot. */
	public static List<ItemStack> worn(Player player) {
		List<ItemStack> worn = new ArrayList<>();
		for (int i = 0; i < SLOTS; i++) {
			ItemStack stack = get(player, i);
			if (!stack.isEmpty()) {
				worn.add(stack);
			}
		}
		return worn;
	}

	public static boolean isEmblem(ItemStack stack) {
		return stack.getItem() instanceof EmblemItem;
	}

	public static boolean isWearing(Player player, Item item) {
		for (int i = 0; i < SLOTS; i++) {
			if (get(player, i).is(item)) {
				return true;
			}
		}
		return false;
	}

	/** The totem shown on the chest: the rarest one worn (first slot wins ties), or empty. */
	public static ItemStack displayed(Player player) {
		ItemStack best = ItemStack.EMPTY;
		for (ItemStack stack : worn(player)) {
			if (stack.getItem() instanceof EmblemItem emblem
					&& (best.isEmpty() || emblem.rarity().ordinal() > ((EmblemItem) best.getItem()).rarity().ordinal())) {
				best = stack;
			}
		}
		return best;
	}

	// ---- Notches

	public static int cost(ItemStack stack) {
		return stack.getItem() instanceof EmblemItem emblem ? emblem.rarity().notches() : 0;
	}

	/** Notches used by every slot except {@code exceptSlot} (pass -1 for all). */
	public static int usedNotches(Player player, int exceptSlot) {
		int used = 0;
		for (int i = 0; i < SLOTS; i++) {
			if (i != exceptSlot) {
				used += cost(get(player, i));
			}
		}
		return used;
	}

	/** "mining_totem" for the Basic, normal and Super Mining Totems: only one per family can be worn. */
	public static String family(Item item) {
		String path = BuiltInRegistries.ITEM.getKey(item).getPath();
		if (path.startsWith("basic_")) {
			return path.substring("basic_".length());
		}
		return path.startsWith("super_") ? path.substring("super_".length()) : path;
	}

	/** Whether {@code stack} may go into {@code slot}, replacing whatever is there now. */
	public static boolean canEquip(Player player, int slot, ItemStack stack) {
		if (!isEmblem(stack) || cost(stack) + usedNotches(player, slot) > NOTCHES) {
			return false;
		}
		String family = family(stack.getItem());
		for (int i = 0; i < SLOTS; i++) {
			ItemStack other = get(player, i);
			if (i != slot && !other.isEmpty() && family(other.getItem()).equals(family)) {
				return false;
			}
		}
		return true;
	}

	// ---- Server tick: legacy migration and attribute bonuses

	private static void tick(MinecraftServer server) {
		for (ServerPlayer player : server.getPlayerList().getPlayers()) {
			migrateLegacySlot(player);

			Set<EmblemItem> current = new HashSet<>();
			for (ItemStack stack : worn(player)) {
				if (stack.getItem() instanceof EmblemItem emblem) {
					current.add(emblem);
				}
			}
			Set<EmblemItem> applied = APPLIED.getOrDefault(player, Set.of());
			if (current.equals(applied)) {
				continue;
			}
			for (EmblemItem emblem : applied) {
				if (!current.contains(emblem)) {
					applyModifiers(player, emblem, false);
				}
			}
			for (EmblemItem emblem : current) {
				if (!applied.contains(emblem)) {
					applyModifiers(player, emblem, true);
				}
			}
			APPLIED.put(player, current);
		}
	}

	private static void migrateLegacySlot(ServerPlayer player) {
		ItemStack legacy = player.removeAttached(LEGACY_SLOT);
		if (legacy == null || legacy.isEmpty()) {
			return;
		}
		for (int i = 0; i < SLOTS; i++) {
			if (get(player, i).isEmpty() && canEquip(player, i, legacy)) {
				set(player, i, legacy);
				return;
			}
		}
		if (!player.getInventory().add(legacy)) {
			player.drop(legacy, false, Prediction.SERVER_ONLY);
		}
	}

	private static void applyModifiers(ServerPlayer player, EmblemItem emblem, boolean add) {
		for (ItemAttributeModifiers.Entry entry : emblem.wornModifiers().modifiers()) {
			AttributeInstance instance = player.getAttribute(entry.attribute());
			if (instance == null) {
				continue;
			}
			Identifier id = entry.modifier().id().withSuffix("_emblem");
			if (add) {
				instance.addOrUpdateTransientModifier(new AttributeModifier(id, entry.modifier().amount(), entry.modifier().operation()));
			} else {
				instance.removeModifier(id);
			}
		}
	}
}
