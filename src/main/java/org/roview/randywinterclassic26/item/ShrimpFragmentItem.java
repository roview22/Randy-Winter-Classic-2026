package org.roview.randywinterclassic26.item;

import java.util.function.Consumer;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;

import org.roview.randywinterclassic26.emblem.EmblemRarity;
import org.roview.randywinterclassic26.emblem.RarityItem;

/** One of the four pieces of The Shrimp Totem. Does nothing on its own; it is a crafting ingredient. */
public class ShrimpFragmentItem extends Item implements RarityItem {
	private final int number;

	public ShrimpFragmentItem(Properties properties, int number) {
		super(properties.stacksTo(1).fireResistant());
		this.number = number;
	}

	@Override
	public EmblemRarity rarity() {
		return EmblemRarity.MYTHIC;
	}

	@Override
	public Component getName(ItemStack itemStack) {
		return super.getName(itemStack).copy().withColor(EmblemRarity.MYTHIC.color()).withStyle(ChatFormatting.BOLD);
	}

	@Override
	public boolean isFoil(ItemStack itemStack) {
		return true;
	}

	@SuppressWarnings("deprecation")
	@Override
	public void appendHoverText(ItemStack itemStack, TooltipContext context, TooltipDisplay display, Consumer<Component> builder, TooltipFlag tooltipFlag) {
		builder.accept(Component.translatable("tooltip.randywinterclassic26.fragment_rarity", Component.translatable(EmblemRarity.MYTHIC.translationKey()))
				.withColor(EmblemRarity.MYTHIC.color()).withStyle(ChatFormatting.BOLD));
		builder.accept(Component.translatable("tooltip.randywinterclassic26.fragment_number", this.number).withStyle(ChatFormatting.GRAY));
		builder.accept(Component.translatable("tooltip.randywinterclassic26.fragment_hint").withStyle(ChatFormatting.DARK_GRAY));
	}
}
