package org.roview.randywinterclassic26.power;

import java.util.List;

import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.core.NonNullList;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.EnchantmentEffectComponents;
import net.minecraft.world.item.enchantment.EnchantmentHelper;

import org.roview.randywinterclassic26.RandyWinterClassic26;
import org.roview.randywinterclassic26.charm.Charm;
import org.roview.randywinterclassic26.item.ModItems;

/**
 * Satchel charms: extra inventory slots beside the inventory screen (InventoryMenuMixin). What's in them drops when
 * the charm comes off, and on death like the rest of the inventory.
 */
public final class SatchelPower {
	public static final int BASIC_SLOTS = 18;
	public static final int SLOTS = 36;
	public static final int SUPER_SLOTS = 54;
	public static final int COLUMNS = 6;
	/** Where the first slot sits, relative to the inventory screen's corner. */
	public static final int SLOT_X = 184;
	public static final int SLOT_Y = 8;

	private static final AttachmentType<NonNullList<ItemStack>> CONTENTS = AttachmentRegistry.create(RandyWinterClassic26.id("satchel"),
			builder -> builder.persistent(ItemStack.OPTIONAL_CODEC.listOf().xmap(SatchelPower::pad, list -> list)).copyOnDeath());

	private SatchelPower() {
	}

	private static NonNullList<ItemStack> pad(List<ItemStack> saved) {
		NonNullList<ItemStack> list = NonNullList.withSize(SUPER_SLOTS, ItemStack.EMPTY);
		for (int i = 0; i < Math.min(saved.size(), SUPER_SLOTS); i++) {
			list.set(i, saved.get(i));
		}
		return list;
	}

	/** The player's satchel, all 54 places; only the first {@link #size} are usable. */
	public static NonNullList<ItemStack> contents(Player player) {
		return player.getAttachedOrCreate(CONTENTS, () -> NonNullList.withSize(SUPER_SLOTS, ItemStack.EMPTY));
	}

	public static int size(Player player) {
		return Charm.isWearing(player, ModItems.SUPER_SATCHEL_CHARM) ? SUPER_SLOTS
				: Charm.isWearing(player, ModItems.SATCHEL_CHARM) ? SLOTS
				: Charm.isWearing(player, ModItems.BASIC_SATCHEL_CHARM) ? BASIC_SLOTS : 0;
	}

	/** Puts as much of the stack as fits into the satchel, shrinking it. Returns whether anything went in. */
	public static boolean insert(Player player, ItemStack stack) {
		int size = player.hasInfiniteMaterials() ? 0 : size(player);
		if (size == 0 || stack.isEmpty()) {
			return false;
		}
		NonNullList<ItemStack> contents = contents(player);
		int before = stack.getCount();
		// Top up matching stacks first, then use empty places.
		for (int i = 0; i < size && !stack.isEmpty(); i++) {
			ItemStack there = contents.get(i);
			if (!there.isEmpty() && ItemStack.isSameItemSameComponents(there, stack)) {
				int moved = Math.min(stack.getCount(), there.getMaxStackSize() - there.getCount());
				if (moved > 0) {
					there.grow(moved);
					stack.shrink(moved);
				}
			}
		}
		for (int i = 0; i < size && !stack.isEmpty(); i++) {
			if (contents.get(i).isEmpty()) {
				contents.set(i, stack.split(stack.getMaxStackSize()));
			}
		}
		return stack.getCount() < before;
	}

	/** Death without keepInventory: everything falls out. */
	public static void dropAll(Player player) {
		drop(player, 0, true);
	}

	private static void drop(Player player, int from, boolean died) {
		NonNullList<ItemStack> contents = contents(player);
		for (int i = from; i < contents.size(); i++) {
			ItemStack stack = contents.get(i);
			if (stack.isEmpty()) {
				continue;
			}
			contents.set(i, ItemStack.EMPTY);
			if (died && EnchantmentHelper.has(stack, EnchantmentEffectComponents.PREVENT_EQUIPMENT_DROP)) {
				continue; // Curse of Vanishing
			}
			ItemEntity item = player.createItemStackToDrop(stack, died, false);
			if (item != null) {
				player.level().addFreshEntity(item);
			}
		}
	}

	public static void init() {
		ServerTickEvents.END_SERVER_TICK.register(server -> {
			for (ServerPlayer player : server.getPlayerList().getPlayers()) {
				if (player.isAlive() && player.hasAttached(CONTENTS)) {
					drop(player, size(player), false);
				}
			}
		});
	}
}
