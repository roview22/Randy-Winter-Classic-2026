package org.roview.randywinterclassic26.power;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantments;

import org.roview.randywinterclassic26.charm.Charm;
import org.roview.randywinterclassic26.item.ModItems;

/**
 * Mining Charm: while worn, every breakable block mines fast and drops as if mined with the right tool and Silk Touch.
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

	/** Speed that breaks every breakable block in one tick, even mid-air or underwater (obsidian needs 1500). */
	public static final float INSTANT_SPEED = 1.0E7F;

	/** Mining Charm or Super Mining Charm: harvest anything, Silk Touch. */
	public static boolean isMiner(Player player) {
		return Charm.isWearing(player, ModItems.MINING_CHARM) || isInstaMiner(player);
	}

	/** Super Mining Charm: everything breaks instantly. */
	public static boolean isInstaMiner(Player player) {
		return Charm.isWearing(player, ModItems.SUPER_MINING_CHARM);
	}

	/** The tool the drops are calculated with: the held item (or a stone pickaxe for a bare hand) plus Silk Touch. */
	public static ItemStack withSilkTouch(ServerPlayer player, ItemStack tool) {
		return CharmTools.withEnchantment(player, tool, Enchantments.SILK_TOUCH, 1);
	}
}
