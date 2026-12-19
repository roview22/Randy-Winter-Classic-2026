package org.roview.randywinterclassic26.power;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.HashSet;
import java.util.Set;

import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;
import net.fabricmc.fabric.api.tag.convention.v2.ConventionalBlockTags;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

import org.roview.randywinterclassic26.charm.Charm;
import org.roview.randywinterclassic26.item.ModItems;

/** Veinminer Charm: sneak while mining an ore or log to take the whole vein or tree with it. */
public final class VeinminerPower {
	/** Including the block mined by hand. */
	public static final int MAX_BLOCKS = 64;

	private static boolean mining;

	private VeinminerPower() {
	}

	public static void init() {
		PlayerBlockBreakEvents.AFTER.register((level, player, pos, state, blockEntity) -> {
			if (!mining && player instanceof ServerPlayer serverPlayer && serverPlayer.isShiftKeyDown()
					&& Charm.isWearing(player, ModItems.VEINMINER_CHARM) && isVein(state) && player.hasCorrectToolForDrops(state)) {
				mining = true;
				try {
					mine(serverPlayer, pos, state.getBlock());
				} finally {
					mining = false;
				}
			}
		});
	}

	private static boolean isVein(BlockState state) {
		return state.is(ConventionalBlockTags.ORES) || state.is(Blocks.ANCIENT_DEBRIS) || state.is(BlockTags.LOGS);
	}

	private static void mine(ServerPlayer player, BlockPos start, Block block) {
		Deque<BlockPos> queue = new ArrayDeque<>();
		Set<BlockPos> seen = new HashSet<>();
		queue.add(start);
		seen.add(start);
		int mined = 1;
		while (!queue.isEmpty()) {
			BlockPos from = queue.poll();
			// Diagonals count: ore veins and tree branches often only touch at corners.
			for (BlockPos near : BlockPos.betweenClosed(from.offset(-1, -1, -1), from.offset(1, 1, 1))) {
				if (mined >= MAX_BLOCKS) {
					return;
				}
				if (!seen.add(near.immutable()) || !player.level().getBlockState(near).is(block) || !player.level().mayInteract(player, near)) {
					continue;
				}
				ItemStack tool = player.getMainHandItem();
				// Never the tool's last point of durability.
				if (tool.isDamageableItem() && tool.getDamageValue() >= tool.getMaxDamage() - 1) {
					return;
				}
				BlockPos next = near.immutable();
				if (player.gameMode.destroyBlock(next)) {
					mined++;
					queue.add(next);
				}
			}
		}
	}
}
