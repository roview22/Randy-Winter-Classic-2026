package org.roview.randywinterclassic26.charm;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.HashMap;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

import com.mojang.serialization.Codec;
import org.jspecify.annotations.Nullable;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentSyncPredicate;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents;
import net.fabricmc.fabric.api.event.Event;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.ItemAttributeModifiers;

import org.roview.randywinterclassic26.RandyWinterClassic26;
import org.roview.randywinterclassic26.item.ModItems;
import org.roview.randywinterclassic26.network.OpenCharmsPayload;

/**
 * Charms, Hollow Knight style. Crafting a charm (from the Charms menu) adds it to the player's collection for good:
 * charms are never items in the inventory, can't be dropped or traded, and are kept through death.
 * From the collection the player equips charms into a notch budget: each charm costs notches by rarity
 * (CharmRarity.notches), players start with one notch and unlock up to nine by spending items (UNLOCK_COSTS).
 * Only one charm per family (Basic/normal/Super X) can be equipped.
 */
public final class Charm {
	/** Most charms equipped at once (nine Common charms fill nine notches). */
	public static final int SLOTS = 9;
	/** Most notches a player can unlock. Everyone starts with 1. */
	public static final int NOTCHES = 9;
	public static final int STARTING_NOTCHES = 1;
	/** Extra slots that only hold Pure charms (a Pure charm takes no notch and no ordinary slot). */
	public static final int PURE_SLOTS = 5;
	/** The items that unlock notches 2 to 9: one notch each, spent in whatever order the player likes. */
	public static final List<Item> UNLOCK_COSTS = List.of(Items.DIAMOND, Items.NAUTILUS_SHELL, Items.SNIFFER_EGG, Items.BREEZE_ROD,
			Items.TOTEM_OF_UNDYING, Items.GOAT_HORN, Items.ECHO_SHARD, Items.ENCHANTED_GOLDEN_APPLE);

	/** Skips ids that no longer exist, so removing a charm from the mod doesn't wipe saved collections. */
	private static final Codec<List<Item>> ITEM_LIST_CODEC = Identifier.CODEC.listOf().xmap(
			ids -> ids.stream().flatMap(id -> BuiltInRegistries.ITEM.getOptional(id).stream()).toList(),
			items -> items.stream().map(BuiltInRegistries.ITEM::getKey).toList());
	private static final StreamCodec<RegistryFriendlyByteBuf, List<Item>> ITEM_LIST_STREAM_CODEC =
			ByteBufCodecs.registry(Registries.ITEM).apply(ByteBufCodecs.list());

	/** Notches unlocked so far. Kept forever (including through death). */
	public static final AttachmentType<Integer> UNLOCKED_NOTCHES = AttachmentRegistry.create(RandyWinterClassic26.id("notches"), builder -> builder
			.persistent(Codec.INT)
			.copyOnDeath()
			.syncWith(ByteBufCodecs.VAR_INT, AttachmentSyncPredicate.targetOnly()));

	/**
	 * Which of the {@link #UNLOCK_COSTS} the player has spent. Saves from when the order was fixed have none recorded:
	 * {@link #spentNotchItems} fills them in from the old order.
	 */
	public static final AttachmentType<List<Item>> NOTCH_ITEMS = AttachmentRegistry.create(RandyWinterClassic26.id("notch_items"), builder -> builder
			.persistent(ITEM_LIST_CODEC)
			.copyOnDeath()
			.syncWith(ITEM_LIST_STREAM_CODEC, AttachmentSyncPredicate.targetOnly()));

	/** Every charm the player has crafted, in crafting order. Only the player needs to see it. */
	public static final AttachmentType<List<Item>> COLLECTION = AttachmentRegistry.create(RandyWinterClassic26.id("charm_collection"), builder -> builder
			.persistent(ITEM_LIST_CODEC)
			.copyOnDeath()
			.syncWith(ITEM_LIST_STREAM_CODEC, AttachmentSyncPredicate.targetOnly()));

	/** Equipped charms, in equip order. Everyone nearby sees it (the chest render shows the rarest). */
	public static final AttachmentType<List<Item>> EQUIPPED = AttachmentRegistry.create(RandyWinterClassic26.id("equipped_charms"), builder -> builder
			.persistent(ITEM_LIST_CODEC)
			.copyOnDeath()
			.syncWith(ITEM_LIST_STREAM_CODEC, AttachmentSyncPredicate.all()));

	/**
	 * Charms the player has made Pure (a subset of the collection, in the order they were purified). A Pure charm is
	 * the same charm in every way except it costs 0 notches, is worn in one of the {@link #PURE_SLOTS} pure slots and
	 * shows pale white. Everyone needs to see it: other players' chest render skips Pure charms.
	 */
	public static final AttachmentType<List<Item>> PURE = AttachmentRegistry.create(RandyWinterClassic26.id("pure_charms"), builder -> builder
			.persistent(ITEM_LIST_CODEC)
			.copyOnDeath()
			.syncWith(ITEM_LIST_STREAM_CODEC, AttachmentSyncPredicate.all()));

	private static final String MODIFIER_SUFFIX = "_charm";
	private static final Set<Holder<Attribute>> PURE_SHRIMP_LACKS = Set.of(Attributes.MAX_HEALTH, Attributes.ARMOR, Attributes.ARMOR_TOUGHNESS);
	private static Set<Holder<Attribute>> charmAttributes;

	private Charm() {
	}

	public static void init() {
		CharmMenu.init();
		CharmAdvancements.init();
		ShrimpFragments.init();
		TabCharms.init();
		ShrimpThrone.init();
		PayloadTypeRegistry.serverboundPlay().register(OpenCharmsPayload.TYPE, OpenCharmsPayload.CODEC);
		ServerPlayNetworking.registerGlobalReceiver(OpenCharmsPayload.TYPE, (payload, context) -> openMenu(context.player()));
		ServerTickEvents.END_SERVER_TICK.register(Charm::tick);
		// A player who died comes back without the bonuses: put them on at once, so they respawn at full health.
		// In a later phase: Fabric copies the charm data to the new player in the default one, and whether that runs
		// before or after a default listener of ours depends on the order mods happen to load in.
		Identifier afterDataCopy = RandyWinterClassic26.id("after_data_copy");
		ServerPlayerEvents.AFTER_RESPAWN.addPhaseOrdering(Event.DEFAULT_PHASE, afterDataCopy);
		ServerPlayerEvents.AFTER_RESPAWN.register(afterDataCopy, (oldPlayer, newPlayer, alive) -> {
			syncModifiers(newPlayer);
			if (!alive) {
				newPlayer.setHealth(newPlayer.getMaxHealth());
			}
		});
	}

	public static void openMenu(ServerPlayer player) {
		player.openMenu(new SimpleMenuProvider((id, inventory, p) -> new CharmMenu(id, inventory),
				Component.translatable("container.randywinterclassic26.charms")));
	}

	// ---- Collection

	private static List<CharmItem> charms(@Nullable List<Item> items) {
		List<CharmItem> charms = new ArrayList<>();
		if (items != null) {
			for (Item item : items) {
				if (item instanceof CharmItem charm && !charms.contains(charm)) {
					charms.add(charm);
				}
			}
		}
		return charms;
	}

	/** Charms the player has crafted. */
	public static List<CharmItem> collection(Player player) {
		return charms(player.getAttached(COLLECTION));
	}

	public static boolean owns(Player player, Item item) {
		return collection(player).contains(item);
	}

	/** Add a charm to the collection. Returns false if it was already there (each charm is crafted once). */
	public static boolean learn(Player player, Item item) {
		if (!(item instanceof CharmItem charm) || owns(player, charm)) {
			return false;
		}
		List<Item> collection = new ArrayList<>(collection(player));
		collection.add(charm);
		player.setAttached(COLLECTION, List.copyOf(collection));
		if (player instanceof ServerPlayer serverPlayer) {
			CharmAdvancements.charm(serverPlayer, charm);
		}
		return true;
	}

	/** Whether a recipe's requirement is met: a charm in the collection, or a Shrimp Fragment obtained. */
	public static boolean has(Player player, Item requirement) {
		return owns(player, requirement) || ShrimpFragments.has(player, requirement);
	}

	/** Remove a charm from the collection (and unequip it). For admins and tests. */
	public static boolean forget(Player player, Item item) {
		if (!owns(player, item)) {
			return false;
		}
		unequip(player, item);
		List<Item> pure = new ArrayList<>(player.getAttachedOrElse(PURE, List.of()));
		if (pure.remove(item)) {
			setOrRemove(player, PURE, pure);
		}
		List<Item> collection = new ArrayList<>(collection(player));
		collection.remove(item);
		setOrRemove(player, COLLECTION, collection);
		return true;
	}

	/** Take every charm away: worn, Pure and collected. Notches, Shrimp Fragments and earned advancements stay. */
	public static void forgetAll(Player player) {
		List.copyOf(collection(player)).forEach(charm -> forget(player, charm));
		// Anything worn or Pure without being collected (it can't normally happen) goes too.
		player.removeAttached(EQUIPPED);
		player.removeAttached(PURE);
	}

	// ---- Pure charms

	/** Whether the charm is one of those that can be made Pure. */
	public static boolean isPurifiable(Item item) {
		return ModItems.PURE_FLOWERS.containsKey(item);
	}

	/** Whether the player has made this charm Pure. */
	public static boolean isPure(Player player, Item item) {
		return player.getAttachedOrElse(PURE, List.<Item>of()).contains(item);
	}

	/** Whether this charm is owned, can be Pure and isn't yet. */
	public static boolean canPurify(Player player, Item item) {
		return isPurifiable(item) && owns(player, item) && !isPure(player, item);
	}

	/**
	 * Makes an owned, qualifying charm Pure for good. If it was worn it stays worn in a pure slot, or comes off when
	 * all the pure slots are taken. Returns false if it can't be made Pure.
	 */
	public static boolean purify(Player player, Item item) {
		if (!canPurify(player, item)) {
			return false;
		}
		List<Item> pure = new ArrayList<>(player.getAttachedOrElse(PURE, List.of()));
		pure.add(item);
		player.setAttached(PURE, List.copyOf(pure));
		if (player instanceof ServerPlayer serverPlayer) {
			DiscordAnnouncer.pureCharm(serverPlayer, item, pure.size());
			CharmAdvancements.pure(serverPlayer, item);
		}
		if (isWearing(player, item) && equippedPure(player).size() > PURE_SLOTS) {
			unequip(player, item);
		}
		return true;
	}

	/** Marks a charm Pure or not, with no recipe or announcement: the Shrimp Charm follows the server's stage. */
	static void setPure(Player player, Item item, boolean on) {
		List<Item> pure = new ArrayList<>(player.getAttachedOrElse(PURE, List.of()));
		pure.remove(item);
		if (on) {
			pure.add(item);
		}
		setOrRemove(player, PURE, pure);
	}

	/** Worn charms in the ordinary slots (those that aren't Pure). */
	public static List<CharmItem> equippedNormal(Player player) {
		return equipped(player).stream().filter(charm -> !isPure(player, charm)).toList();
	}

	/** Worn Pure charms. */
	public static List<CharmItem> equippedPure(Player player) {
		return equipped(player).stream().filter(charm -> isPure(player, charm)).toList();
	}

	// ---- Equipped

	public static List<CharmItem> equipped(Player player) {
		return charms(player.getAttached(EQUIPPED));
	}

	public static boolean isWearing(Player player, Item item) {
		return equipped(player).contains(item);
	}

	/** The charm shown on the chest: the rarest one equipped (Pure charms are never shown) (equipped first wins ties), or empty. */
	public static ItemStack displayed(Player player) {
		CharmItem best = null;
		for (CharmItem charm : equippedNormal(player)) {
			if (best == null || charm.rarity().ordinal() > best.rarity().ordinal()) {
				best = charm;
			}
		}
		return best == null ? ItemStack.EMPTY : new ItemStack(best);
	}

	public enum EquipResult {
		OK, NOT_OWNED, ALREADY_EQUIPPED, SAME_FAMILY, NO_NOTCHES, FULL, FULL_PURE, THRONE_TAKEN, TOO_FAMOUS;

		/** Why the charm can't be equipped, for the tooltip, or null when it can. */
		public @Nullable Component reason() {
			return this == OK ? null : Component.translatable("gui.randywinterclassic26.equip." + this.name().toLowerCase(java.util.Locale.ROOT));
		}
	}

	public static EquipResult checkEquip(Player player, Item item) {
		if (!(item instanceof CharmItem charm) || !owns(player, charm)) {
			return EquipResult.NOT_OWNED;
		}
		List<CharmItem> equipped = equipped(player);
		if (equipped.contains(charm)) {
			return EquipResult.ALREADY_EQUIPPED;
		}
		if (charm == ModItems.SHRIMP_CHARM && ShrimpThrone.takenFor(player)) {
			return EquipResult.THRONE_TAKEN;
		}
		// Nobody hides while carrying a Legendary or Mythic charm.
		if (charm == ModItems.SHROUD_CHARM && equipped.stream().anyMatch(Charm::revealing)
				|| revealing(charm) && equipped.contains(ModItems.SHROUD_CHARM)) {
			return EquipResult.TOO_FAMOUS;
		}
		String family = family(charm);
		for (CharmItem other : equipped) {
			if (family(other).equals(family)) {
				return EquipResult.SAME_FAMILY;
			}
		}
		if (isPure(player, charm)) {
			return equippedPure(player).size() >= PURE_SLOTS ? EquipResult.FULL_PURE : EquipResult.OK;
		}
		if (equippedNormal(player).size() >= SLOTS) {
			return EquipResult.FULL;
		}
		return usedNotches(player) + cost(charm) > capacity(player) ? EquipResult.NO_NOTCHES : EquipResult.OK;
	}

	/** Too great to be worn alongside the Shroud. */
	private static boolean revealing(Item item) {
		return item instanceof CharmItem charm && charm.rarity().atLeast(CharmRarity.LEGENDARY);
	}

	public static boolean canEquip(Player player, Item item) {
		return checkEquip(player, item) == EquipResult.OK;
	}

	public static boolean equip(Player player, Item item) {
		if (!canEquip(player, item)) {
			return false;
		}
		List<Item> equipped = new ArrayList<>(equipped(player));
		equipped.add(item);
		player.setAttached(EQUIPPED, List.copyOf(equipped));
		if (item == ModItems.SHRIMP_CHARM && player instanceof ServerPlayer serverPlayer) {
			ShrimpThrone.claim(serverPlayer);
		}
		return true;
	}

	public static boolean unequip(Player player, Item item) {
		List<Item> equipped = new ArrayList<>(equipped(player));
		if (!equipped.remove(item)) {
			return false;
		}
		setOrRemove(player, EQUIPPED, equipped);
		return true;
	}

	/** Equip it if it's off (and fits), take it off if it's on. Server side, from the Charms menu. */
	public static boolean toggle(Player player, Item item) {
		if (!isWearing(player, item)) {
			return equip(player, item);
		}
		// The Viltrumite can't take it off.
		return !(item == ModItems.SHRIMP_CHARM && ShrimpThrone.bound(player)) && unequip(player, item);
	}

	private static void setOrRemove(Player player, AttachmentType<List<Item>> type, List<Item> items) {
		if (items.isEmpty()) {
			player.removeAttached(type);
		} else {
			player.setAttached(type, List.copyOf(items));
		}
	}

	// ---- Notches

	public static int capacity(Player player) {
		return Math.clamp(player.getAttachedOrElse(UNLOCKED_NOTCHES, STARTING_NOTCHES), STARTING_NOTCHES, NOTCHES);
	}

	/** The unlock items already used, one for every notch past the first. */
	public static List<Item> spentNotchItems(Player player) {
		int count = capacity(player) - STARTING_NOTCHES;
		List<Item> spent = new ArrayList<>(player.getAttachedOrElse(NOTCH_ITEMS, List.of()).stream()
				.filter(UNLOCK_COSTS::contains).distinct().limit(count).toList());
		for (Item item : UNLOCK_COSTS) {
			if (spent.size() < count && !spent.contains(item)) {
				spent.add(item);
			}
		}
		return spent;
	}

	/** The unlock items not used yet, one for every locked notch, in the order the menu shows them. */
	public static List<Item> remainingNotchItems(Player player) {
		List<Item> spent = spentNotchItems(player);
		return UNLOCK_COSTS.stream().filter(item -> !spent.contains(item)).toList();
	}

	/** Spend one of this unlock item (free in creative) to unlock a notch. Each item works once. Server side. */
	public static boolean tryUnlockNotch(ServerPlayer player, Item cost) {
		if (capacity(player) >= NOTCHES || !remainingNotchItems(player).contains(cost)) {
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
		List<Item> spent = new ArrayList<>(spentNotchItems(player));
		spent.add(cost);
		player.setAttached(NOTCH_ITEMS, List.copyOf(spent));
		player.setAttached(UNLOCKED_NOTCHES, capacity(player) + 1);
		player.level().playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.PLAYER_LEVELUP, SoundSource.PLAYERS, 0.8F, 1.4F);
		DiscordAnnouncer.notch(player, capacity(player));
		return true;
	}

	public static int cost(Item item) {
		return item instanceof CharmItem charm ? charm.notches() : 0;
	}

	/** Notches the charm takes for this player: none if it is Pure. */
	public static int cost(Player player, Item item) {
		return isPure(player, item) ? 0 : cost(item);
	}

	public static int usedNotches(Player player) {
		int used = 0;
		for (CharmItem charm : equipped(player)) {
			used += cost(player, charm);
		}
		return used;
	}

	/** "mining_charm" for the Basic, normal and Super Mining Charms: only one per family can be equipped. */
	public static String family(Item item) {
		String path = BuiltInRegistries.ITEM.getKey(item).getPath();
		// The jump charms are a family too, though their ids don't show it.
		if (path.equals("double_double_jump_charm")) {
			return "wings_charm";
		}
		// So are the hunger charms.
		if (path.equals("satiety_charm")) {
			return "hearth_charm";
		}
		// Summoned and rallied helpers: one kind at a time.
		if (path.equals("wolfpack_charm") || path.equals("necromancer_charm")) {
			return "ironclad_charm";
		}
		// Nobody is both sizes at once.
		if (path.equals("giant_charm")) {
			return "tiny_charm";
		}
		if (path.startsWith("basic_")) {
			return path.substring("basic_".length());
		}
		return path.startsWith("super_") ? path.substring("super_".length()) : path;
	}

	/** Charms and Shrimp Fragments: protected when dropped (never despawn, indestructible, rescued from the void). */
	public static boolean isTreasure(ItemStack stack) {
		return stack.getItem() instanceof RarityItem;
	}

	// ---- Server tick: keep the loadout valid and apply attribute bonuses

	/** How often the loadout is re-checked even if nothing changed (something else may have touched the attributes). */
	private static final int RECHECK_TICKS = 20;

	/** What the loadout looked like when it was last made valid; not saved, so a respawned player starts fresh. */
	private record Checked(List<Item> equipped, List<Item> collection, List<Item> pure, int capacity, long nextCheck) {
	}

	private static final AttachmentType<Checked> CHECKED = AttachmentRegistry.create(RandyWinterClassic26.id("charm_checked"));

	private static void tick(MinecraftServer server) {
		for (ServerPlayer player : server.getPlayerList().getPlayers()) {
			// Most ticks nothing has changed: skip the work unless the loadout, collection or notches differ.
			Checked last = player.getAttached(CHECKED);
			long now = player.level().getGameTime();
			if (last != null && now < last.nextCheck() && last.capacity() == capacity(player)
					&& Objects.equals(last.equipped(), player.getAttached(EQUIPPED)) && Objects.equals(last.collection(), player.getAttached(COLLECTION))
					&& Objects.equals(last.pure(), player.getAttached(PURE))) {
				continue;
			}
			enforceLoadout(player);
			syncModifiers(player);
			player.setAttached(CHECKED, new Checked(player.getAttached(EQUIPPED), player.getAttached(COLLECTION), player.getAttached(PURE), capacity(player), now + RECHECK_TICKS));
		}
	}

	/**
	 * Equipped charms that aren't in the collection (e.g. forgotten by an admin), duplicates of a family, or over the
	 * notch budget come off. They stay in the collection.
	 */
	private static void enforceLoadout(ServerPlayer player) {
		List<Item> raw = player.getAttached(EQUIPPED);
		if (raw == null) {
			return;
		}
		List<Item> valid = new ArrayList<>();
		Set<String> families = new HashSet<>();
		int used = 0;
		int normal = 0;
		int pure = 0;
		int capacity = capacity(player);
		for (CharmItem charm : charms(raw)) {
			boolean isPure = isPure(player, charm);
			if (!owns(player, charm) || !families.add(family(charm))) {
				continue;
			}
			if (isPure ? pure < PURE_SLOTS : normal < SLOTS && used + cost(charm) <= capacity) {
				valid.add(charm);
				if (isPure) {
					pure++;
				} else {
					normal++;
					used += cost(charm);
				}
			} else {
				families.remove(family(charm));
			}
		}
		// The Shroud is the one to give way (saved loadouts from before the rule).
		if (valid.stream().anyMatch(Charm::revealing)) {
			valid.remove(ModItems.SHROUD_CHARM);
		}
		if (!valid.equals(raw)) {
			setOrRemove(player, EQUIPPED, valid);
		}
	}

	/**
	 * Makes the player's attributes match the charms they wear. It compares against the attributes themselves rather
	 * than remembering what was applied: a respawned player is a new object that equals the old one. The modifiers are
	 * permanent, i.e. saved with the player, so that on relog the maximum health is back before health is loaded.
	 */
	private static void syncModifiers(ServerPlayer player) {
		Map<Identifier, AttributeModifier> wanted = new HashMap<>();
		Map<Identifier, Holder<Attribute>> attributes = new HashMap<>();
		for (CharmItem charm : equipped(player)) {
			for (ItemAttributeModifiers.Entry entry : charm.wornModifiers().modifiers()) {
				// A Pure Shrimp has an ordinary body.
				if (charm == ModItems.SHRIMP_CHARM && isPure(player, charm) && PURE_SHRIMP_LACKS.contains(entry.attribute())) {
					continue;
				}
				Identifier id = entry.modifier().id().withSuffix(MODIFIER_SUFFIX);
				wanted.put(id, new AttributeModifier(id, entry.modifier().amount(), entry.modifier().operation()));
				attributes.put(id, entry.attribute());
			}
		}
		for (Holder<Attribute> attribute : charmAttributes()) {
			AttributeInstance instance = player.getAttribute(attribute);
			if (instance == null) {
				continue;
			}
			for (AttributeModifier modifier : List.copyOf(instance.getModifiers())) {
				Identifier id = modifier.id();
				if (id.getNamespace().equals(RandyWinterClassic26.MOD_ID) && id.getPath().endsWith(MODIFIER_SUFFIX) && !wanted.containsKey(id)) {
					instance.removeModifier(id);
				}
			}
		}
		wanted.forEach((id, modifier) -> {
			AttributeInstance instance = player.getAttribute(attributes.get(id));
			if (instance != null && !modifier.equals(instance.getModifier(id))) {
				instance.addOrReplacePermanentModifier(modifier);
			}
		});
	}

	/** Every attribute any charm changes. */
	private static Set<Holder<Attribute>> charmAttributes() {
		if (charmAttributes == null) {
			charmAttributes = ModItems.CHARMS.stream().flatMap(charm -> charm.wornModifiers().modifiers().stream())
					.map(ItemAttributeModifiers.Entry::attribute).collect(Collectors.toSet());
		}
		return charmAttributes;
	}
}
