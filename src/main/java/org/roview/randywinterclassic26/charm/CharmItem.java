package org.roview.randywinterclassic26.charm;

import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;

import java.util.List;
import java.util.Map;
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
	private static final int MAX_STAT_LINES = 4;
	/** Perk line to the key bindings it names; a bare name is one of the mod's. */
	private static final Map<String, List<String>> PERK_KEYS = Map.ofEntries(
			Map.entry("veinminer.hint", List.of("key.sneak")),
			Map.entry("flight.hint", List.of("key.sprint")),
			Map.entry("moves.hint", List.of("slam", "grab", "key.attack")),
			Map.entry("rival.hint", List.of("key.sprint", "phase")),
			Map.entry("zoom", List.of("zoom")),
			Map.entry("heartbeam.hint", List.of("heartbeam")),
			Map.entry("enderman.hint", List.of("teleport")),
			Map.entry("mimic.hint", List.of("morph")),
			Map.entry("prop.hint", List.of("morph")),
			Map.entry("portal.hint", List.of("portal_blue", "portal_orange")),
			Map.entry("toothbrush.hint", List.of("brush")));
	private final List<String> perks;
	private int notches;

	public CharmItem(Properties properties, CharmRarity rarity, ItemAttributeModifiers wornModifiers, List<String> perks) {
		super(properties.stacksTo(1).fireResistant());
		this.rarity = rarity;
		this.wornModifiers = wornModifiers;
		this.perks = perks;
		this.notches = rarity.notches();
	}

	/** Notches it takes up: its rarity's, unless the charm is an exception (see {@link #withNotches}). */
	public int notches() {
		return this.notches;
	}

	/** Makes this charm cost other than its rarity's notches. */
	public CharmItem withNotches(int notches) {
		this.notches = notches;
		return this;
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

	/** The keys a perk line mentions, shown as whatever the player has bound. */
	private static Object[] keys(String perk) {
		return PERK_KEYS.getOrDefault(perk.substring("tooltip.randywinterclassic26.perk.".length()), List.of()).stream()
				.map(key -> Component.keybind(key.contains(".") ? key : "key.randywinterclassic26." + key))
				.toArray();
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
		int notches = this.notches;
		builder.accept(Component.translatable(notches == 1 ? "tooltip.randywinterclassic26.notch_cost.one" : "tooltip.randywinterclassic26.notch_cost", notches)
				.withStyle(ChatFormatting.GRAY));
		if (Charm.isPurifiable(this)) {
			builder.accept(Component.translatable("tooltip.randywinterclassic26.can_be_pure").withStyle(ChatFormatting.AQUA));
		}
		builder.accept(Component.translatable(this.getDescriptionId() + ".desc").withStyle(ChatFormatting.GRAY, ChatFormatting.ITALIC));
		builder.accept(CommonComponents.EMPTY);
		builder.accept(Component.translatable("tooltip.randywinterclassic26.when_worn").withStyle(ChatFormatting.GRAY));
		// A long stat list runs off the screen; such charms describe themselves in perk lines instead.
		if (this.wornModifiers.modifiers().size() <= MAX_STAT_LINES) {
			for (ItemAttributeModifiers.Entry entry : this.wornModifiers.modifiers()) {
				entry.display().apply(builder, null, entry.attribute(), entry.modifier());
			}
		}
		for (String perk : this.perks) {
			// Keys ending in ".hint" are usage hints, shown subdued.
			builder.accept(perk.endsWith(".hint")
					? Component.translatable(perk, keys(perk)).withStyle(ChatFormatting.DARK_GRAY)
					: Component.translatable(perk, keys(perk)).withColor(this.rarity.color()));
		}
	}
}
