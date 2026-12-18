package org.roview.randywinterclassic26.emblem;

import java.util.Map;
import java.util.WeakHashMap;

import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentSyncPredicate;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemAttributeModifiers;

import org.roview.randywinterclassic26.RandyWinterClassic26;

/**
 * The emblem slot: one extra per-player slot (next to the offhand) for legendary items, worn on the chest.
 * Stored as a player attachment so it is saved, kept on death with keepInventory, and synced to every client
 * that can see the player (so they can render it).
 */
public final class Emblem {
	public static final AttachmentType<ItemStack> SLOT = AttachmentRegistry.create(RandyWinterClassic26.id("emblem"), builder -> builder
			.persistent(ItemStack.OPTIONAL_CODEC)
			.copyOnDeath()
			.syncWith(ItemStack.OPTIONAL_STREAM_CODEC, AttachmentSyncPredicate.all()));

	/** Attribute bonuses currently applied from each player's emblem. Keyed by entity, so respawns start clean. */
	private static final Map<ServerPlayer, ItemStack> APPLIED = new WeakHashMap<>();

	private Emblem() {
	}

	public static void init() {
		ServerTickEvents.END_SERVER_TICK.register(Emblem::tick);
	}

	public static ItemStack get(Player player) {
		return player.getAttachedOrElse(SLOT, ItemStack.EMPTY);
	}

	public static void set(Player player, ItemStack stack) {
		if (stack.isEmpty()) {
			player.removeAttached(SLOT);
		} else {
			player.setAttached(SLOT, stack);
		}
	}

	public static boolean isEmblem(ItemStack stack) {
		return stack.getItem() instanceof EmblemItem;
	}

	public static boolean isWearing(Player player, Item item) {
		return get(player).is(item);
	}

	/** Worn emblems apply their attribute bonuses (and only while worn). */
	private static void tick(MinecraftServer server) {
		for (ServerPlayer player : server.getPlayerList().getPlayers()) {
			ItemStack current = get(player);
			ItemStack applied = APPLIED.getOrDefault(player, ItemStack.EMPTY);
			if (ItemStack.matches(current, applied)) {
				continue;
			}
			applyModifiers(player, applied, false);
			applyModifiers(player, current, true);
			if (current.isEmpty()) {
				APPLIED.remove(player);
			} else {
				APPLIED.put(player, current.copy());
			}
		}
	}

	private static void applyModifiers(ServerPlayer player, ItemStack stack, boolean add) {
		if (!(stack.getItem() instanceof EmblemItem emblem)) {
			return;
		}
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
