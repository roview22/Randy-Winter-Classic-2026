package org.roview.randywinterclassic26.emblem;

import java.util.List;
import java.util.function.Consumer;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.ItemAttributeModifiers;
import net.minecraft.world.item.component.TooltipDisplay;

/**
 * An item that only does anything while worn in the emblem slot.
 * Its attribute bonuses are deliberately NOT the vanilla attribute component, so holding it gives nothing.
 */
public class EmblemItem extends Item implements RarityItem {
	private final EmblemRarity rarity;
	private final ItemAttributeModifiers wornModifiers;
	/** Translation keys of extra powers to list in the tooltip (e.g. flight); keys ending in ".hint" are usage hints. */
	private final List<String> perks;

	public EmblemItem(Properties properties, EmblemRarity rarity, ItemAttributeModifiers wornModifiers, List<String> perks) {
		super(properties.stacksTo(1).fireResistant());
		this.rarity = rarity;
		this.wornModifiers = wornModifiers;
		this.perks = perks;
	}

	@Override
	public EmblemRarity rarity() {
		return this.rarity;
	}

	public ItemAttributeModifiers wornModifiers() {
		return this.wornModifiers;
	}

	@Override
	public Component getName(ItemStack itemStack) {
		MutableComponent name = super.getName(itemStack).copy().withColor(this.rarity.color());
		return this.rarity.atLeast(EmblemRarity.LEGENDARY) ? name.withStyle(ChatFormatting.BOLD) : name;
	}

	@Override
	public boolean isFoil(ItemStack itemStack) {
		return this.rarity.atLeast(EmblemRarity.LEGENDARY) || super.isFoil(itemStack);
	}

	@SuppressWarnings("deprecation")
	@Override
	public void appendHoverText(ItemStack itemStack, TooltipContext context, TooltipDisplay display, Consumer<Component> builder, TooltipFlag tooltipFlag) {
		builder.accept(this.rarity.label());
		int notches = this.rarity.notches();
		builder.accept(Component.translatable(notches == 1 ? "tooltip.randywinterclassic26.notch_cost.one" : "tooltip.randywinterclassic26.notch_cost", notches)
				.withStyle(ChatFormatting.GRAY));
		builder.accept(Component.translatable(this.getDescriptionId() + ".desc").withStyle(ChatFormatting.GRAY, ChatFormatting.ITALIC));
		builder.accept(CommonComponents.EMPTY);
		builder.accept(Component.translatable("tooltip.randywinterclassic26.when_worn").withStyle(ChatFormatting.GRAY));
		for (ItemAttributeModifiers.Entry entry : this.wornModifiers.modifiers()) {
			entry.display().apply(builder, null, entry.attribute(), entry.modifier());
		}
		for (String perk : this.perks) {
			// Keys ending in ".hint" are usage hints, shown subdued.
			builder.accept(perk.endsWith(".hint")
					? Component.translatable(perk).withStyle(ChatFormatting.DARK_GRAY)
					: Component.translatable(perk).withColor(this.rarity.color()));
		}
	}
}
