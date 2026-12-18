package org.roview.randywinterclassic26.power;

import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;

/** Builds the "virtual" tool that block drops are calculated with, so emblems can add enchantments without touching the real tool. */
public final class EmblemTools {
	private EmblemTools() {
	}

	/** The held item (or a stone pickaxe for a bare hand, which can't carry enchantments) with the enchantment at least at {@code level}. */
	public static ItemStack withEnchantment(ServerPlayer player, ItemStack tool, ResourceKey<Enchantment> key, int level) {
		ItemStack virtual = tool.isEmpty() ? new ItemStack(Items.STONE_PICKAXE) : tool.copy();
		Holder<Enchantment> enchantment = player.level().registryAccess().lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(key);
		if (EnchantmentHelper.getItemEnchantmentLevel(enchantment, virtual) < level) {
			virtual.enchant(enchantment, level);
		}
		return virtual;
	}
}
