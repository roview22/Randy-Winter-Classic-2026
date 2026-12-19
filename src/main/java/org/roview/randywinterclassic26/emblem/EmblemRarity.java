package org.roview.randywinterclassic26.emblem;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;

/** Emblem tiers, weakest to strongest. Colors are used for the item name, tooltip, notch meter and dropped-item particles. */
public enum EmblemRarity {
	COMMON(0xFFFFFF, 1),
	UNCOMMON(0x55FF55, 2),
	RARE(0x55CCFF, 3),
	EPIC(0xC04BFF, 4),
	LEGENDARY(0xFFAA00, 6),
	MYTHIC(0xFF2E4D, 9);

	private final int color;
	/** Notches this tier costs out of the nine available (Emblem.NOTCHES). */
	private final int notches;

	EmblemRarity(int color, int notches) {
		this.color = color;
		this.notches = notches;
	}

	public int notches() {
		return this.notches;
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
