package org.roview.randywinterclassic26.power;

import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.UseOnContext;

import org.roview.randywinterclassic26.emblem.Emblem;
import org.roview.randywinterclassic26.item.ModItems;

/**
 * Growth Totem: while worn, right-clicking with an empty hand works like bone meal that never runs out.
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
					|| !Emblem.isWearing(player, ModItems.GROWTH_TOTEM)) {
				return InteractionResult.PASS;
			}
			// Vanilla bone meal logic (growth, particles, sounds) on a throwaway stack, so nothing is consumed.
			return Items.BONE_MEAL.useOn(new UseOnContext(level, player, hand, new ItemStack(Items.BONE_MEAL), hitResult));
		});
	}
}
