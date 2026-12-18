package org.roview.randywinterclassic26.emblem;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;

/** Emblem tiers, weakest to strongest. Colors are used for the item name, tooltip and dropped-item particles. */
public enum EmblemRarity {
	COMMON(0xFFFFFF),
	UNCOMMON(0x55FF55),
	RARE(0x55CCFF),
	EPIC(0xC04BFF),
	LEGENDARY(0xFFAA00),
	MYTHIC(0xFF2E4D);

	private final int color;

	EmblemRarity(int color) {
		this.color = color;
	}

	public int color() {
		return this.color;
	}

	public boolean atLeast(EmblemRarity other) {
		return this.ordinal() >= other.ordinal();
	}

	public String translationKey() {
		return "rarity.randywinterclassic26." + this.name().toLowerCase();
	}

	/** e.g. "✦ MYTHIC EMBLEM ✦" */
	public MutableComponent label() {
		MutableComponent label = Component.translatable("tooltip.randywinterclassic26.emblem_rarity", Component.translatable(this.translationKey()))
				.withColor(this.color);
		return this.atLeast(LEGENDARY) ? label.withStyle(ChatFormatting.BOLD) : label;
	}
}
