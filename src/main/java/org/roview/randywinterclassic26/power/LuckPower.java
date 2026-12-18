package org.roview.randywinterclassic26.power;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantments;

import org.roview.randywinterclassic26.emblem.Emblem;
import org.roview.randywinterclassic26.item.ModItems;

/**
 * Luck Totem: while worn, mob drops get Looting X, and every block's drops are calculated with Fortune X (vanilla max is III), whatever you hold.
 * Applies to everything vanilla Fortune affects: ores, crops, gravel, leaves, glowstone, melons, nether wart...
 * Blocks that drop themselves (logs, dirt) are not multiplied, so placing and re-breaking can't duplicate items.
 * Hook: ServerPlayerGameModeMixin. The +Luck stat (better fishing) is an emblem attribute in ModItems.
 */
public final class LuckPower {
	public static final int FORTUNE_LEVEL = 10;
	/** Mob drops (EnchantmentHelperMixin). Vanilla max is III. */
	public static final int LOOTING_LEVEL = 10;

	private LuckPower() {
	}

	public static boolean isLucky(Player player) {
		return Emblem.isWearing(player, ModItems.LUCK_TOTEM);
	}

	public static ItemStack withFortune(ServerPlayer player, ItemStack tool) {
		return EmblemTools.withEnchantment(player, tool, Enchantments.FORTUNE, FORTUNE_LEVEL);
	}
}
