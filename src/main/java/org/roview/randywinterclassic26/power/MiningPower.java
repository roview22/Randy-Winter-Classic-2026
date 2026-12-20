package org.roview.randywinterclassic26.power;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantments;

import org.roview.randywinterclassic26.charm.Charm;
import org.roview.randywinterclassic26.item.ModItems;

/**
 * Super Mining Charm: while worn, every breakable block breaks instantly and drops as if mined with the right tool and
 * Silk Touch. Hooks: PlayerMiningMixin (speed, harvest) and ServerPlayerGameModeMixin (silk touch).
 */
public final class MiningPower {
	private MiningPower() {
	}

	/** Speed that breaks every breakable block in one tick, even mid-air or underwater (obsidian needs 1500). */
	public static final float INSTANT_SPEED = 1.0E7F;

	/** Super Mining Charm: everything breaks instantly. */
	public static boolean isInstaMiner(Player player) {
		return Charm.isWearing(player, ModItems.SUPER_MINING_CHARM);
	}

	/** The tool the drops are calculated with: the held item (or a stone pickaxe for a bare hand) plus Silk Touch. */
	public static ItemStack withSilkTouch(ServerPlayer player, ItemStack tool) {
		return CharmTools.withEnchantment(player, tool, Enchantments.SILK_TOUCH, 1);
	}
}
