package org.roview.randywinterclassic26.power;

import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.UseOnContext;

import org.roview.randywinterclassic26.charm.Charm;
import org.roview.randywinterclassic26.item.ModItems;

/**
 * Growth Charm: while worn, right-clicking with an empty hand works like bone meal that never runs out.
 * Blocks that can't be bonemealed (doors, chests, ...) are used normally.
 */
public final class GrowthPower {
	private GrowthPower() {
	}

	public static void init() {
		UseBlockCallback.EVENT.register((player, level, hand, hitResult) -> {
			if (hand != InteractionHand.MAIN_HAND
					|| !player.getMainHandItem().isEmpty()
					|| player.isSpectator()
					// Adventure mode: the callback skips vanilla's own check.
					|| !player.mayBuild()
					|| !Charm.isWearing(player, ModItems.GROWTH_CHARM)) {
				return InteractionResult.PASS;
			}
			// Vanilla bone meal logic (growth, particles, sounds) on a throwaway stack, so nothing is consumed.
			return Items.BONE_MEAL.useOn(new UseOnContext(level, player, hand, new ItemStack(Items.BONE_MEAL), hitResult));
		});
	}
}
