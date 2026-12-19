package org.roview.randywinterclassic26.mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.RespawnAnchorBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import org.spongepowered.asm.mixin.Mixin;

import org.roview.randywinterclassic26.charm.ShrimpFragments;

/** The same as BedBlockMixin, for a respawn anchor used outside the Nether. */
@Mixin(RespawnAnchorBlock.class)
abstract class RespawnAnchorBlockMixin {
	@WrapMethod(method = "useWithoutItem")
	private InteractionResult randywinterclassic26$creditBlast(BlockState state, Level level, BlockPos pos, Player player,
			BlockHitResult hitResult, Operation<InteractionResult> original) {
		return ShrimpFragments.detonating(player, () -> original.call(state, level, pos, player, hitResult));
	}
}
