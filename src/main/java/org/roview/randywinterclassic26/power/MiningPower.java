package org.roview.randywinterclassic26.power;

import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.Enchantments;

import org.roview.randywinterclassic26.emblem.Emblem;
import org.roview.randywinterclassic26.item.ModItems;

/**
 * Mining Totem: while worn, every breakable block mines fast and drops as if mined with the right tool and Silk Touch.
 * Hooks: PlayerMiningMixin (speed, harvest) and ServerPlayerGameModeMixin (silk touch).
 */
public final class MiningPower {
	/**
	 * Base tool speed used when the held item is slower (netherite pickaxe is 9).
	 * Ticks to break = hardness * 30 / speed: stone ~2 ticks, deepslate ~3, obsidian ~2 seconds.
	 */
	public static final float MINING_SPEED = 40.0F;

	private MiningPower() {
	}

	public static boolean isMiner(Player player) {
		return Emblem.isWearing(player, ModItems.MINING_TOTEM);
	}

	/** The tool the drops are calculated with: the held item (or a stone pickaxe for a bare hand) plus Silk Touch. */
	public static ItemStack withSilkTouch(ServerPlayer player, ItemStack tool) {
		ItemStack virtual = tool.isEmpty() ? new ItemStack(Items.STONE_PICKAXE) : tool.copy();
		var silkTouch = player.level().registryAccess().lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(Enchantments.SILK_TOUCH);
		if (EnchantmentHelper.getItemEnchantmentLevel(silkTouch, virtual) <= 0) {
			virtual.enchant(silkTouch, 1);
		}
		return virtual;
	}
}
