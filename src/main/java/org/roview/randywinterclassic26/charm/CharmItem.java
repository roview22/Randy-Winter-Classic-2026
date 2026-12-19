package org.roview.randywinterclassic26.charm;

import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;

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
 * A charm. Charms live in the player's collection (Charm), not the inventory: the item exists so charms have a name,
 * icon and tooltip. If one does turn up as an item (creative, /give), using it adds it to the collection.
 * Its attribute bonuses are deliberately NOT the vanilla attribute component, so holding it gives nothing.
 */
public class CharmItem extends Item implements RarityItem {
	private final CharmRarity rarity;
	private final ItemAttributeModifiers wornModifiers;
	/** Translation keys of extra powers to list in the tooltip (e.g. flight); keys ending in ".hint" are usage hints. */
	private final List<String> perks;

	public CharmItem(Properties properties, CharmRarity rarity, ItemAttributeModifiers wornModifiers, List<String> perks) {
		super(properties.stacksTo(1).fireResistant());
		this.rarity = rarity;
		this.wornModifiers = wornModifiers;
		this.perks = perks;
	}

	@Override
	public InteractionResult use(Level level, Player player, InteractionHand hand) {
		if (!level.isClientSide()) {
			if (Charm.learn(player, this)) {
				player.getItemInHand(hand).consume(1, player);
				player.sendOverlayMessage(Component.translatable("gui.randywinterclassic26.learned", this.getName(new ItemStack(this))));
				level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 1.5F, 1.0F);
			} else {
				player.sendOverlayMessage(Component.translatable("gui.randywinterclassic26.already_known", this.getName(new ItemStack(this))));
			}
		}
		return InteractionResult.SUCCESS;
	}

	@Override
	public CharmRarity rarity() {
		return this.rarity;
	}

	public ItemAttributeModifiers wornModifiers() {
		return this.wornModifiers;
	}

	@Override
	public Component getName(ItemStack itemStack) {
		MutableComponent name = super.getName(itemStack).copy().withColor(this.rarity.color());
		return this.rarity.atLeast(CharmRarity.LEGENDARY) ? name.withStyle(ChatFormatting.BOLD) : name;
	}

	@Override
	public boolean isFoil(ItemStack itemStack) {
		return this.rarity.atLeast(CharmRarity.LEGENDARY) || super.isFoil(itemStack);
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
