package org.roview.randywinterclassic26.mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;

import org.roview.randywinterclassic26.charm.ShrimpFragments;

/** A bed blowing up in the End or Nether: its damage to bosses is the doing of whoever used it. */
@Mixin(BedBlock.class)
abstract class BedBlockMixin {
	@WrapMethod(method = "destroyOnUse")
	private InteractionResult randywinterclassic26$creditBlast(BlockState state, Level level, BlockPos pos, Player player,
			Operation<InteractionResult> original) {
		return ShrimpFragments.detonating(player, () -> original.call(state, level, pos, player));
	}
}
