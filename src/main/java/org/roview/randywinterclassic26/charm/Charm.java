package org.roview.randywinterclassic26.charm;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;

import com.mojang.serialization.Codec;
import org.jspecify.annotations.Nullable;

import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentSyncPredicate;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Prediction;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.ItemAttributeModifiers;

import org.roview.randywinterclassic26.RandyWinterClassic26;
import org.roview.randywinterclassic26.network.OpenCharmsPayload;

/**
 * Charm equipping, Hollow Knight charm style: nine charm slots share a notch budget, and each charm costs notches
 * by rarity. Players start with one notch and unlock up to nine by spending items (UNLOCK_COSTS) (CharmRarity.notches). Only one charm per family (Basic/normal/Super X) can be worn.
 * Stored as a player attachment: saved, kept on death with keepInventory, and synced to every client that can see
 * the player (the chest render shows the rarest worn charm).
 */
public final class Charm {
	public static final int SLOTS = 9;
	/** Most notches a player can unlock. Everyone starts with 1. */
	public static final int NOTCHES = 9;
	public static final int STARTING_NOTCHES = 1;
	/** Item consumed to unlock notch 2, 3, ... 9 (index 0 = the second notch). */
	public static final List<Item> UNLOCK_COSTS = List.of(Items.DIAMOND, Items.NAUTILUS_SHELL, Items.SNIFFER_EGG, Items.BREEZE_ROD,
			Items.TOTEM_OF_UNDYING, Items.GOAT_HORN, Items.ECHO_SHARD, Items.ENCHANTED_GOLDEN_APPLE);

	/** Notches unlocked so far. Kept forever (including through death). */
	public static final AttachmentType<Integer> UNLOCKED_NOTCHES = AttachmentRegistry.create(RandyWinterClassic26.id("notches"), builder -> builder
			.persistent(Codec.INT)
			.copyOnDeath()
			.syncWith(ByteBufCodecs.VAR_INT, AttachmentSyncPredicate.targetOnly()));

	public static final AttachmentType<List<ItemStack>> CHARMS = AttachmentRegistry.create(RandyWinterClassic26.id("charms"), builder -> builder
			.persistent(ItemStack.OPTIONAL_CODEC.listOf())
			.copyOnDeath()
			.syncWith(ItemStack.OPTIONAL_LIST_STREAM_CODEC, AttachmentSyncPredicate.all()));

	/** The old single charm slot. Still read so worlds from before the notch system keep their charm. */
	private static final AttachmentType<ItemStack> LEGACY_SLOT = AttachmentRegistry.create(RandyWinterClassic26.id("charm"), builder -> builder
			.persistent(ItemStack.OPTIONAL_CODEC)
			.copyOnDeath());

	/** Charms whose attribute bonuses are currently applied to each player. Keyed by entity, so respawns start clean. */
	private static final Map<ServerPlayer, Set<CharmItem>> APPLIED = new WeakHashMap<>();

	private Charm() {
	}

	public static void init() {
		CharmMenu.init();
		PayloadTypeRegistry.serverboundPlay().register(OpenCharmsPayload.TYPE, OpenCharmsPayload.CODEC);
		ServerPlayNetworking.registerGlobalReceiver(OpenCharmsPayload.TYPE, (payload, context) -> openMenu(context.player()));
		ServerTickEvents.END_SERVER_TICK.register(Charm::tick);
	}

	public static void openMenu(ServerPlayer player) {
		player.openMenu(new SimpleMenuProvider((id, inventory, p) -> new CharmMenu(id, inventory),
				Component.translatable("container.randywinterclassic26.charms")));
	}

	// ---- Slots

	public static ItemStack get(Player player, int slot) {
		List<ItemStack> charms = player.getAttached(CHARMS);
		return charms != null && slot < charms.size() ? charms.get(slot) : ItemStack.EMPTY;
	}

	public static void set(Player player, int slot, ItemStack stack) {
		List<ItemStack> charms = new ArrayList<>(Collections.nCopies(SLOTS, ItemStack.EMPTY));
		boolean any = !stack.isEmpty();
		for (int i = 0; i < SLOTS; i++) {
			if (i != slot) {
				charms.set(i, get(player, i));
				any |= !charms.get(i).isEmpty();
			}
		}
		charms.set(slot, stack);
		if (any) {
			player.setAttached(CHARMS, List.copyOf(charms));
		} else {
			player.removeAttached(CHARMS);
		}
	}

	/** Every non-empty charm slot. */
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

	public static boolean isCharm(ItemStack stack) {
		return stack.getItem() instanceof CharmItem;
	}

	/** Charms and Shrimp Fragments: protected when dropped (never despawn, indestructible, rescued from the void). */
	public static boolean isTreasure(ItemStack stack) {
		return stack.getItem() instanceof RarityItem;
	}

	public static boolean isWearing(Player player, Item item) {
		for (int i = 0; i < SLOTS; i++) {
			if (get(player, i).is(item)) {
				return true;
			}
		}
		return false;
	}

	/** The charm shown on the chest: the rarest one worn (first slot wins ties), or empty. */
	public static ItemStack displayed(Player player) {
		ItemStack best = ItemStack.EMPTY;
		for (ItemStack stack : worn(player)) {
			if (stack.getItem() instanceof CharmItem charm
					&& (best.isEmpty() || charm.rarity().ordinal() > ((CharmItem) best.getItem()).rarity().ordinal())) {
				best = stack;
			}
		}
		return best;
	}

	// ---- Notches

	public static int capacity(Player player) {
		return Math.clamp(player.getAttachedOrElse(UNLOCKED_NOTCHES, STARTING_NOTCHES), STARTING_NOTCHES, NOTCHES);
	}

	/** The item needed to unlock the next notch, or null when all nine are unlocked. */
	public static @Nullable Item nextUnlockCost(Player player) {
		int capacity = capacity(player);
		return capacity < NOTCHES ? UNLOCK_COSTS.get(capacity - STARTING_NOTCHES) : null;
	}

	/** Spend one of the next cost item (free in creative) to unlock a notch. Server side. */
	public static boolean tryUnlockNotch(ServerPlayer player) {
		Item cost = nextUnlockCost(player);
		if (cost == null) {
			return false;
		}
		if (!player.hasInfiniteMaterials()) {
			Inventory inventory = player.getInventory();
			int slot = -1;
			for (int i = 0; i < inventory.getContainerSize() && slot < 0; i++) {
				if (inventory.getItem(i).is(cost)) {
					slot = i;
				}
			}
			if (slot < 0) {
				return false;
			}
			inventory.removeItem(slot, 1);
		}
		player.setAttached(UNLOCKED_NOTCHES, capacity(player) + 1);
		player.level().playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.PLAYER_LEVELUP, SoundSource.PLAYERS, 0.8F, 1.4F);
		return true;
	}

	public static int cost(ItemStack stack) {
		return stack.getItem() instanceof CharmItem charm ? charm.rarity().notches() : 0;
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

	/** "mining_charm" for the Basic, normal and Super Mining Charms: only one per family can be worn. */
	public static String family(Item item) {
		String path = BuiltInRegistries.ITEM.getKey(item).getPath();
		if (path.startsWith("basic_")) {
			return path.substring("basic_".length());
		}
		return path.startsWith("super_") ? path.substring("super_".length()) : path;
	}

	/** Whether {@code stack} may go into {@code slot}, replacing whatever is there now. */
	public static boolean canEquip(Player player, int slot, ItemStack stack) {
		if (!isCharm(stack) || cost(stack) + usedNotches(player, slot) > capacity(player)) {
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
			enforceCapacity(player);

			Set<CharmItem> current = new HashSet<>();
			for (ItemStack stack : worn(player)) {
				if (stack.getItem() instanceof CharmItem charm) {
					current.add(charm);
				}
			}
			Set<CharmItem> applied = APPLIED.getOrDefault(player, Set.of());
			if (current.equals(applied)) {
				continue;
			}
			for (CharmItem charm : applied) {
				if (!current.contains(charm)) {
					applyModifiers(player, charm, false);
				}
			}
			for (CharmItem charm : current) {
				if (!applied.contains(charm)) {
					applyModifiers(player, charm, true);
				}
			}
			APPLIED.put(player, current);
		}
	}

	/** Charms over the notch budget (e.g. equipped before notches had to be unlocked) go back to the inventory. */
	private static void enforceCapacity(ServerPlayer player) {
		for (int i = SLOTS - 1; i >= 0 && usedNotches(player, -1) > capacity(player); i--) {
			ItemStack stack = get(player, i);
			if (!stack.isEmpty()) {
				set(player, i, ItemStack.EMPTY);
				giveOrDrop(player, stack);
			}
		}
	}

	private static void giveOrDrop(ServerPlayer player, ItemStack stack) {
		if (!player.getInventory().add(stack)) {
			player.drop(stack, false, Prediction.SERVER_ONLY);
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
		giveOrDrop(player, legacy);
	}

	private static void applyModifiers(ServerPlayer player, CharmItem charm, boolean add) {
		for (ItemAttributeModifiers.Entry entry : charm.wornModifiers().modifiers()) {
			AttributeInstance instance = player.getAttribute(entry.attribute());
			if (instance == null) {
				continue;
			}
			Identifier id = entry.modifier().id().withSuffix("_charm");
			if (add) {
				instance.addOrUpdateTransientModifier(new AttributeModifier(id, entry.modifier().amount(), entry.modifier().operation()));
			} else {
				instance.removeModifier(id);
			}
		}
	}
}
