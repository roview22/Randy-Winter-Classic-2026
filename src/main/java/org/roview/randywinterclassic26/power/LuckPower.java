package org.roview.randywinterclassic26.power;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantments;

import org.roview.randywinterclassic26.emblem.Emblem;
import org.roview.randywinterclassic26.item.ModItems;

/**
 * Luck Totems: while worn, mob drops get Looting and every block's drops are calculated with Fortune, whatever you hold:
 * level V (Basic), X (Luck Totem) or XX (Super) (vanilla max is III).
 * Applies to everything vanilla Fortune affects: ores, crops, gravel, leaves, glowstone, melons, nether wart...
 * Blocks that drop themselves (logs, dirt) are not multiplied, so placing and re-breaking can't duplicate items.
 * Hook: ServerPlayerGameModeMixin. The +Luck stat (better fishing) is an emblem attribute in ModItems.
 */
public final class LuckPower {
	/** Fortune and Looting level of the Basic Luck Totem (vanilla max is III). */
	public static final int BASIC_LUCK_LEVEL = 5;
	/** Fortune and Looting level of the Luck Totem. */
	public static final int LUCK_LEVEL = 10;
	/** Fortune and Looting level of the Super Luck Totem. */
	public static final int SUPER_LUCK_LEVEL = 20;

	private LuckPower() {
	}

	/** Fortune/Looting level granted by the worn emblem, or 0. */
	public static int luckLevel(Player player) {
		if (Emblem.isWearing(player, ModItems.SUPER_LUCK_TOTEM)) {
			return SUPER_LUCK_LEVEL;
		}
		if (Emblem.isWearing(player, ModItems.LUCK_TOTEM)) {
			return LUCK_LEVEL;
		}
		return Emblem.isWearing(player, ModItems.BASIC_LUCK_TOTEM) ? BASIC_LUCK_LEVEL : 0;
	}

	public static ItemStack withFortune(ServerPlayer player, ItemStack tool, int level) {
		return EmblemTools.withEnchantment(player, tool, Enchantments.FORTUNE, level);
	}
}
