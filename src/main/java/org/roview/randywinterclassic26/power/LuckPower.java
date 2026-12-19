package org.roview.randywinterclassic26.power;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantments;

import org.roview.randywinterclassic26.charm.Charm;
import org.roview.randywinterclassic26.item.ModItems;

/**
 * Luck Charms: while worn, mob drops get Looting and every block's drops are calculated with Fortune, whatever you hold:
 * level V (Basic), X (Luck Charm) or XX (Super) (vanilla max is III).
 * Applies to everything vanilla Fortune affects: ores, crops, gravel, leaves, glowstone, melons, nether wart...
 * Blocks that drop themselves (logs, dirt) are not multiplied, so placing and re-breaking can't duplicate items.
 * Hook: ServerPlayerGameModeMixin. The +Luck stat (better fishing) is an charm attribute in ModItems.
 */
public final class LuckPower {
	/** Fortune and Looting level of the Basic Luck Charm (vanilla max is III). */
	public static final int BASIC_LUCK_LEVEL = 5;
	/** Fortune and Looting level of the Luck Charm. */
	public static final int LUCK_LEVEL = 10;
	/** Fortune and Looting level of the Super Luck Charm. */
	public static final int SUPER_LUCK_LEVEL = 20;

	private LuckPower() {
	}

	/** Fortune/Looting level granted by the worn charm, or 0. */
	public static int luckLevel(Player player) {
		if (Charm.isWearing(player, ModItems.SUPER_LUCK_CHARM)) {
			return SUPER_LUCK_LEVEL;
		}
		if (Charm.isWearing(player, ModItems.LUCK_CHARM)) {
			return LUCK_LEVEL;
		}
		return Charm.isWearing(player, ModItems.BASIC_LUCK_CHARM) ? BASIC_LUCK_LEVEL : 0;
	}

	public static ItemStack withFortune(ServerPlayer player, ItemStack tool, int level) {
		return CharmTools.withEnchantment(player, tool, Enchantments.FORTUNE, level);
	}
}
