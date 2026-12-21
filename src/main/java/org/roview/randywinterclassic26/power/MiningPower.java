package org.roview.randywinterclassic26.power;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.jspecify.annotations.Nullable;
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

	/** Fortune counts as "mattering" if it clearly beats the plain tool in this many samples of the drops. */
	private static final int FORTUNE_SAMPLES = 4;

	/**
	 * The tool this block's drops are calculated with. Super Mining alone adds Silk Touch; a Luck Charm alone adds
	 * Fortune. With both, Fortune applies wherever it changes the drop (ores, gravel, crops, leaves) and Silk Touch
	 * everywhere else (stone, glass, ice, grass...).
	 */
	public static ItemStack dropTool(ServerPlayer player, ItemStack tool, ServerLevel level, BlockPos pos, BlockState state,
			@Nullable BlockEntity blockEntity) {
		boolean silk = isInstaMiner(player);
		int luck = LuckPower.luckLevel(player);
		if (luck <= 0) {
			return silk ? withSilkTouch(player, tool) : tool;
		}
		ItemStack fortune = LuckPower.withFortune(player, tool, luck);
		if (!silk || fortuneMatters(player, level, pos, state, blockEntity, tool, fortune)) {
			return fortune;
		}
		return withSilkTouch(player, tool);
	}

	private static boolean fortuneMatters(ServerPlayer player, ServerLevel level, BlockPos pos, BlockState state,
			@Nullable BlockEntity blockEntity, ItemStack plainTool, ItemStack fortuneTool) {
		ItemStack plain = plainTool.isEmpty() ? new ItemStack(Items.STONE_PICKAXE) : plainTool;
		int base = count(Block.getDrops(state, level, pos, blockEntity, player, plain));
		for (int i = 0; i < FORTUNE_SAMPLES; i++) {
			if (count(Block.getDrops(state, level, pos, blockEntity, player, fortuneTool)) > base) {
				return true;
			}
		}
		return false;
	}

	private static int count(List<ItemStack> drops) {
		return drops.stream().mapToInt(ItemStack::getCount).sum();
	}
}
