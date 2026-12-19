package org.roview.randywinterclassic26.client.charms;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.core.Holder;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Util;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.ShapedRecipePattern;
import org.jspecify.annotations.Nullable;

import org.roview.randywinterclassic26.RandyWinterClassic26;
import org.roview.randywinterclassic26.charm.Charm;
import org.roview.randywinterclassic26.charm.CharmItem;
import org.roview.randywinterclassic26.charm.CharmMenu;
import org.roview.randywinterclassic26.charm.ShrimpFragments;
import org.roview.randywinterclassic26.item.ModItems;
import org.roview.randywinterclassic26.recipe.CharmRecipe;

/**
 * Charms screen (Hollow Knight style): the equipped charms across the top, the notch meter (one pip per notch,
 * colored by the charm using it; locked notches are dark, and clicking the next one unlocks it), and the whole
 * collection below. Click a charm to equip or take it off. Charms not crafted yet are dimmed; hovering any charm
 * shows its recipe beside the window. The background is pieced together from vanilla's chest texture.
 */
public class CharmScreen extends AbstractContainerScreen<CharmMenu> {
	private static final Identifier CHEST = Identifier.withDefaultNamespace("textures/gui/container/generic_54.png");
	private static final Identifier EMPTY_SLOT = RandyWinterClassic26.id("container/slot/charm");
	private static final int PANEL = 0xFFC6C6C6;
	private static final int COLUMNS = 9;
	private static final int TOOLTIP_WIDTH = 190;
	private static final int EQUIPPED_Y = 18;
	private static final int PIP_Y = 40;
	private static final int PIP_WIDTH = 16;
	private static final int PIP_HEIGHT = 7;
	private static final int COLLECTION_LABEL_Y = 53;
	private static final int COLLECTION_Y = 64;
	/** The collection grid holds every charm but the last, the Shrimp Charm, which sits with its fragments. */
	private static final int GRID = ModItems.CHARMS.size() - 1;
	private static final int ROWS = (GRID + COLUMNS - 1) / COLUMNS;
	/** Below the collection: the label, the four Shrimp Fragments, an arrow and the Shrimp Charm they make. */
	private static final int FRAGMENT_Y = COLLECTION_Y + ROWS * 18 + 4;
	private static final int FRAGMENT_ROW = 22;

	private final Player player;

	public CharmScreen(CharmMenu menu, Inventory inventory, Component title) {
		super(menu, inventory, title, 176, COLLECTION_Y - 1 + ROWS * 18 + FRAGMENT_ROW + 7);
		this.player = inventory.player;
	}

	private static int slotX(int index) {
		return 8 + (index % COLUMNS) * 18;
	}

	/** Where the charm ModItems.CHARMS.get(index) is drawn, within the window. */
	private static int charmX(int index) {
		return slotX(index < GRID ? index : COLUMNS - 1);
	}

	private static int charmY(int index) {
		return index < GRID ? COLLECTION_Y + (index / COLUMNS) * 18 : FRAGMENT_Y;
	}

	@Override
	public void extractBackground(GuiGraphicsExtractor graphics) {
		super.extractBackground(graphics);
		int x = this.leftPos;
		int y = this.topPos;
		// Title bar and one slot row (equipped).
		graphics.blit(GuiPipeline.TEXTURED, CHEST, x, y, 0.0F, 0.0F, this.imageWidth, 35, 256, 256);
		// Notch meter strip: chest side borders, plain panel inside.
		graphics.blit(GuiPipeline.TEXTURED, CHEST, x, y + 35, 0.0F, 17.0F, this.imageWidth, COLLECTION_Y - 1 - 35, 256, 256);
		graphics.fill(x + 7, y + 35, x + 169, y + COLLECTION_Y - 1, PANEL);
		// Collection rows and the bottom edge.
		graphics.blit(GuiPipeline.TEXTURED, CHEST, x, y + COLLECTION_Y - 1, 0.0F, 17.0F, this.imageWidth, ROWS * 18, 256, 256);
		int below = y + COLLECTION_Y - 1 + ROWS * 18;
		graphics.blit(GuiPipeline.TEXTURED, CHEST, x, below, 0.0F, 17.0F, this.imageWidth, FRAGMENT_ROW, 256, 256);
		graphics.fill(x + 7, below, x + 169, below + FRAGMENT_ROW, PANEL);
		graphics.blit(GuiPipeline.TEXTURED, CHEST, x, below + FRAGMENT_ROW, 0.0F, 215.0F, this.imageWidth, 7, 256, 256);
		// Cover collection slots past the last charm.
		for (int i = GRID; i < ROWS * COLUMNS; i++) {
			int cx = x + slotX(i) - 1;
			int cy = y + COLLECTION_Y + (i / COLUMNS) * 18 - 1;
			graphics.fill(cx, cy, cx + 18, cy + 18, PANEL);
		}
		// The Shrimp Charm's slot, down with the fragments.
		int shrimpX = x + charmX(GRID);
		graphics.fill(shrimpX - 1, y + FRAGMENT_Y - 1, shrimpX + 17, y + FRAGMENT_Y + 17, 0xFF8B8B8B);

		this.extractPips(graphics, x, y);

		List<CharmItem> equipped = Charm.equipped(this.player);
		for (int i = 0; i < Charm.SLOTS; i++) {
			if (i < equipped.size()) {
				graphics.item(new ItemStack(equipped.get(i)), x + slotX(i), y + EQUIPPED_Y);
			} else {
				graphics.blitSprite(GuiPipeline.TEXTURED, EMPTY_SLOT, x + slotX(i), y + EQUIPPED_Y, 16, 16);
			}
		}
		for (int i = 0; i < ModItems.CHARMS.size(); i++) {
			graphics.item(new ItemStack(ModItems.CHARMS.get(i)), x + charmX(i), y + charmY(i));
		}

		for (int i = 0; i < ShrimpFragments.ALL.size(); i++) {
			int sx = x + fragmentX(i);
			graphics.fill(sx - 1, y + FRAGMENT_Y - 1, sx + 17, y + FRAGMENT_Y + 17, 0xFF8B8B8B);
			graphics.item(new ItemStack(ShrimpFragments.ALL.get(i)), sx, y + FRAGMENT_Y);
		}

		// Over the icons: dim charms not crafted yet, mark equipped ones, highlight the hovered one.
		graphics.nextStratum();
		double mouseX = this.mouseX();
		double mouseY = this.mouseY();
		for (int i = 0; i < ModItems.CHARMS.size(); i++) {
			CharmItem charm = ModItems.CHARMS.get(i);
			int sx = x + charmX(i);
			int sy = y + charmY(i);
			if (!Charm.owns(this.player, charm)) {
				graphics.fill(sx, sy, sx + 16, sy + 16, 0xC08B8B8B);
			} else if (equipped.contains(charm)) {
				// Equipped: a gold frame.
				graphics.fill(sx - 1, sy - 1, sx + 17, sy, 0xFFFFD34A);
				graphics.fill(sx - 1, sy + 16, sx + 17, sy + 17, 0xFFFFD34A);
				graphics.fill(sx - 1, sy, sx, sy + 16, 0xFFFFD34A);
				graphics.fill(sx + 16, sy, sx + 17, sy + 16, 0xFFFFD34A);
			}
		}
		for (int i = 0; i < ShrimpFragments.ALL.size(); i++) {
			if (!ShrimpFragments.has(this.player, ShrimpFragments.ALL.get(i))) {
				graphics.fill(x + fragmentX(i), y + FRAGMENT_Y, x + fragmentX(i) + 16, y + FRAGMENT_Y + 16, 0xC08B8B8B);
			}
		}
		Item hovered = this.charmAt(mouseX, mouseY);
		if (hovered != null) {
			int[] pos = this.hoveredSlot(mouseX, mouseY);
			graphics.fill(pos[0], pos[1], pos[0] + 16, pos[1] + 16, 0x80FFFFFF);
		}
	}

	private void extractPips(GuiGraphicsExtractor graphics, int x, int y) {
		// One pip per notch, aligned under the slot columns, filled in equip order with each charm's rarity color.
		int[] colors = new int[Charm.NOTCHES];
		int filled = 0;
		for (CharmItem charm : Charm.equipped(this.player)) {
			for (int n = 0; n < charm.rarity().notches() && filled < colors.length; n++) {
				colors[filled++] = 0xFF000000 | charm.rarity().color();
			}
		}
		int capacity = Charm.capacity(this.player);
		for (int i = 0; i < Charm.NOTCHES; i++) {
			int px = x + pipX(i);
			int py = y + PIP_Y;
			if (i < capacity) {
				graphics.fill(px, py, px + PIP_WIDTH, py + PIP_HEIGHT, 0xFF373737);
				graphics.fill(px + 1, py + 1, px + PIP_WIDTH - 1, py + PIP_HEIGHT - 1, i < filled ? colors[i] : 0xFF8B8B8B);
			} else {
				// Locked: a dark recessed pip. The next one to unlock is outlined and clickable.
				boolean next = i == capacity;
				boolean hovered = next && this.isOverPip(i, this.mouseX(), this.mouseY());
				graphics.fill(px, py, px + PIP_WIDTH, py + PIP_HEIGHT, next ? (hovered ? 0xFFFFFFFF : 0xFFFFD34A) : 0xFF555555);
				graphics.fill(px + 1, py + 1, px + PIP_WIDTH - 1, py + PIP_HEIGHT - 1, 0xFF262626);
			}
		}
	}

	@Override
	public void extractRenderState(GuiGraphicsExtractor graphics) {
		super.extractRenderState(graphics);
		double mouseX = this.mouseX();
		double mouseY = this.mouseY();
		int capacity = Charm.capacity(this.player);
		Item cost = Charm.nextUnlockCost(this.player);
		if (cost != null && this.isOverPip(capacity, mouseX, mouseY)) {
			boolean affordable = this.player.hasInfiniteMaterials() || this.player.getInventory().hasAnyOf(Set.of(cost));
			graphics.setTooltipForNextFrame(this.font, List.of(
					Component.translatable("gui.randywinterclassic26.unlock_notch", capacity + 1).withStyle(ChatFormatting.GOLD),
					Component.translatable("gui.randywinterclassic26.unlock_cost", cost.getName(cost.getDefaultInstance())).withStyle(ChatFormatting.GRAY),
					affordable
							? Component.translatable("gui.randywinterclassic26.unlock_click").withStyle(ChatFormatting.GREEN)
							: Component.translatable("gui.randywinterclassic26.unlock_missing").withStyle(ChatFormatting.RED)),
					Optional.empty(), (int) mouseX, (int) mouseY);
			return;
		}
		Item fragment = this.fragmentAt(mouseX, mouseY);
		if (fragment != null) {
			List<Component> lines = new ArrayList<>(Screen.getTooltipFromItem(this.minecraft, new ItemStack(fragment)));
			lines.add(Component.empty());
			lines.add(ShrimpFragments.has(this.player, fragment)
					? Component.translatable("gui.randywinterclassic26.fragment.owned").withStyle(ChatFormatting.GREEN)
					: Component.translatable("gui.randywinterclassic26.fragment.obtained_from", boss(fragment)).withStyle(ChatFormatting.RED));
			graphics.setTooltipForNextFrame(this.font, this.wrap(lines), (int) mouseX, (int) mouseY);
			return;
		}
		Item hovered = this.charmAt(mouseX, mouseY);
		if (hovered == null) {
			return;
		}
		List<Component> lines = new ArrayList<>(Screen.getTooltipFromItem(this.minecraft, new ItemStack(hovered)));
		lines.add(Component.empty());
		lines.add(this.actionLine(hovered));
		graphics.setTooltipForNextFrame(this.font, this.wrap(lines), (int) mouseX, (int) mouseY);
		this.extractRecipe(graphics, hovered);
	}

	private List<FormattedCharSequence> wrap(List<Component> lines) {
		List<FormattedCharSequence> wrapped = new ArrayList<>();
		for (Component line : lines) {
			if (line.getString().isEmpty()) {
				wrapped.add(FormattedCharSequence.EMPTY);
			} else {
				wrapped.addAll(this.font.split(line, TOOLTIP_WIDTH));
			}
		}
		return wrapped;
	}

	private static int fragmentX(int index) {
		// Two columns short of the end, leaving room for the arrow and the Shrimp Charm.
		return slotX(COLUMNS - 2 - ShrimpFragments.ALL.size() + index);
	}

	private @Nullable Item fragmentAt(double mouseX, double mouseY) {
		for (int i = 0; i < ShrimpFragments.ALL.size(); i++) {
			int sx = this.leftPos + fragmentX(i);
			int sy = this.topPos + FRAGMENT_Y;
			if (mouseX >= sx - 1 && mouseX < sx + 17 && mouseY >= sy - 1 && mouseY < sy + 17) {
				return ShrimpFragments.ALL.get(i);
			}
		}
		return null;
	}

	private static Component boss(Item fragment) {
		return ShrimpFragments.BOSSES.entrySet().stream().filter(entry -> entry.getValue() == fragment)
				.map(entry -> entry.getKey().getDescription()).findFirst().orElse(Component.empty());
	}

	private Component actionLine(Item charm) {
		if (!Charm.owns(this.player, charm)) {
			CharmRecipe recipe = CharmRecipesClient.recipeFor(charm);
			if (recipe == null) {
				return Component.translatable("gui.randywinterclassic26.recipe.none").withStyle(ChatFormatting.GRAY);
			}
			Item missing = recipe.missingCharm(this.player);
			if (missing != null) {
				return Component.translatable("gui.randywinterclassic26.recipe.need", missing.getName(new ItemStack(missing))).withStyle(ChatFormatting.RED);
			}
			return recipe.canCraft(this.player)
					? Component.translatable("gui.randywinterclassic26.charm.click_craft").withStyle(ChatFormatting.GREEN)
					: Component.translatable("gui.randywinterclassic26.charm.missing_items").withStyle(ChatFormatting.RED);
		}
		if (Charm.isWearing(this.player, charm)) {
			return Component.translatable("gui.randywinterclassic26.charm.click_remove").withStyle(ChatFormatting.YELLOW);
		}
		Component reason = Charm.checkEquip(this.player, charm).reason();
		return reason == null
				? Component.translatable("gui.randywinterclassic26.charm.click_equip").withStyle(ChatFormatting.GREEN)
				: reason.copy().withStyle(ChatFormatting.RED);
	}

	/** The hovered charm's recipe in a small panel beside the window: the 3x3 grid and any charms it needs. */
	private void extractRecipe(GuiGraphicsExtractor graphics, Item charm) {
		CharmRecipe recipe = CharmRecipesClient.recipeFor(charm);
		int px = this.leftPos + this.imageWidth + 4;
		int py = this.topPos;
		int width = 78;
		List<Component> notes = new ArrayList<>();
		// A long list of requirements (the Shrimp Charm) is shown as icons, green when had, or it won't fit.
		List<Item> icons = recipe != null && recipe.requires().size() > 2 ? recipe.requires() : List.of();
		if (recipe == null) {
			notes.add(Component.translatable("gui.randywinterclassic26.recipe.none").withStyle(ChatFormatting.GRAY));
		} else {
			for (Item required : icons.isEmpty() ? recipe.requires() : List.<Item>of()) {
				boolean have = Charm.has(this.player, required);
				notes.add(Component.translatable(have ? "gui.randywinterclassic26.recipe.have" : "gui.randywinterclassic26.recipe.need",
						required.getName(new ItemStack(required))).withStyle(have ? ChatFormatting.DARK_GREEN : ChatFormatting.DARK_RED));
			}
		}
		List<net.minecraft.util.FormattedCharSequence> wrapped = new ArrayList<>();
		for (Component note : notes) {
			wrapped.addAll(this.font.split(note, width - 8));
		}
		ShapedRecipePattern shape = recipe == null ? null : recipe.shape().orElse(null);
		int gridHeight = shape == null ? 0 : 3 * 18 + 4;
		int height = 16 + gridHeight + wrapped.size() * 10 + (icons.size() + 3) / 4 * 18 + 4;
		graphics.fill(px, py, px + width, py + height, 0xFF373737);
		graphics.fill(px + 1, py + 1, px + width - 1, py + height - 1, PANEL);
		graphics.text(this.font, Component.translatable("gui.randywinterclassic26.recipe.title"), px + 5, py + 5, 0xFF404040, false);
		int ty = py + 16;
		if (shape != null) {
			int gx = px + (width - 54) / 2;
			int pw = shape.width();
			int ph = shape.height();
			// Centre smaller patterns in the 3x3 grid, as a crafting table would accept them anywhere.
			int ox = (3 - pw) / 2;
			int oy = (3 - ph) / 2;
			List<Optional<Ingredient>> ingredients = shape.ingredients();
			// Cells whose item isn't in the inventory get a red background (unless the charm is already owned).
			boolean owned = Charm.owns(this.player, charm);
			int[] found = recipe.findIngredients(this.player.getInventory().getNonEquipmentItems());
			for (int row = 0; row < 3; row++) {
				for (int col = 0; col < 3; col++) {
					int sx = gx + col * 18;
					int sy = ty + row * 18;
					graphics.fill(sx, sy, sx + 18, sy + 18, 0xFF8B8B8B);
					int c = col - ox;
					int r = row - oy;
					boolean inPattern = c >= 0 && c < pw && r >= 0 && r < ph;
					boolean missing = inPattern && !owned && found[c + r * pw] == CharmRecipe.MISSING;
					graphics.fill(sx + 1, sy + 1, sx + 17, sy + 17, missing ? 0xFF8B3A3A : 0xFF555555);
					if (inPattern) {
						ingredients.get(c + r * pw).ifPresent(ingredient -> {
							ItemStack shown = cycle(ingredient);
							if (!shown.isEmpty()) {
								graphics.item(shown, sx + 1, sy + 1);
							}
						});
					}
				}
			}
			ty += gridHeight;
		}
		for (int i = 0; i < icons.size(); i++) {
			int ix = px + 3 + (i % 4) * 18;
			int iy = ty + (i / 4) * 18;
			graphics.fill(ix, iy, ix + 18, iy + 18, 0xFF8B8B8B);
			graphics.fill(ix + 1, iy + 1, ix + 17, iy + 17, Charm.has(this.player, icons.get(i)) ? 0xFF3A7A3A : 0xFF8B3A3A);
			graphics.item(new ItemStack(icons.get(i)), ix + 1, iy + 1);
		}
		for (net.minecraft.util.FormattedCharSequence line : wrapped) {
			graphics.text(this.font, line, px + 5, ty, 0xFFFFFFFF, false);
			ty += 10;
		}
	}

	/** One of the ingredient's items, changing every second (e.g. the different saplings). */
	private static ItemStack cycle(Ingredient ingredient) {
		List<Holder<Item>> items = ingredient.items().toList();
		if (items.isEmpty()) {
			return ItemStack.EMPTY;
		}
		return new ItemStack(items.get((int) (Util.getMillis() / 1000L % items.size())));
	}

	@Override
	public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
		if (!event.isLeftMouse()) {
			return super.mouseClicked(event, doubleClick);
		}
		if (Charm.nextUnlockCost(this.player) != null && this.isOverPip(Charm.capacity(this.player), event.x(), event.y())) {
			this.minecraft.gameMode.handleInventoryButtonClick(this.menu.containerId, CharmMenu.UNLOCK_BUTTON);
			return true;
		}
		Item charm = this.charmAt(event.x(), event.y());
		if (charm != null) {
			int index = ModItems.CHARMS.indexOf(charm);
			if (index >= 0) {
				this.minecraft.gameMode.handleInventoryButtonClick(this.menu.containerId, CharmMenu.toggleButton(index));
			}
			return true;
		}
		return super.mouseClicked(event, doubleClick);
	}

	/** The charm under the mouse, in the equipped row or the collection. */
	private @Nullable Item charmAt(double mouseX, double mouseY) {
		int[] slot = this.hoveredSlot(mouseX, mouseY);
		return slot == null ? null : this.slotCharm(slot);
	}

	private @Nullable Item slotCharm(int[] slot) {
		if (slot[3] == 1) {
			List<CharmItem> equipped = Charm.equipped(this.player);
			return slot[2] < equipped.size() ? equipped.get(slot[2]) : null;
		}
		return ModItems.CHARMS.get(slot[2]);
	}

	/** {screen x, screen y, index, isEquippedRow} of the charm slot under the mouse, or null. */
	private int @Nullable [] hoveredSlot(double mouseX, double mouseY) {
		for (int i = 0; i < Charm.SLOTS; i++) {
			int sx = this.leftPos + slotX(i);
			int sy = this.topPos + EQUIPPED_Y;
			if (mouseX >= sx - 1 && mouseX < sx + 17 && mouseY >= sy - 1 && mouseY < sy + 17) {
				return i < Charm.equipped(this.player).size() ? new int[] {sx, sy, i, 1} : null;
			}
		}
		for (int i = 0; i < ModItems.CHARMS.size(); i++) {
			int sx = this.leftPos + charmX(i);
			int sy = this.topPos + charmY(i);
			if (mouseX >= sx - 1 && mouseX < sx + 17 && mouseY >= sy - 1 && mouseY < sy + 17) {
				return new int[] {sx, sy, i, 0};
			}
		}
		return null;
	}

	private static int pipX(int index) {
		return 8 + index * 18 + 1;
	}

	private boolean isOverPip(int index, double mouseX, double mouseY) {
		double px = this.leftPos + pipX(index);
		double py = this.topPos + PIP_Y;
		return mouseX >= px && mouseX < px + PIP_WIDTH && mouseY >= py - 2 && mouseY < py + PIP_HEIGHT + 2;
	}

	private double mouseX() {
		return this.minecraft.mouseHandler.getScaledXPos(this.minecraft.getWindow());
	}

	private double mouseY() {
		return this.minecraft.mouseHandler.getScaledYPos(this.minecraft.getWindow());
	}

	@Override
	protected void extractLabels(GuiGraphicsExtractor graphics) {
		graphics.text(this.font, this.title, this.titleLabelX, this.titleLabelY, 0xFF404040, false);
		Component notches = Component.translatable("gui.randywinterclassic26.notches", Charm.usedNotches(this.player), Charm.capacity(this.player));
		graphics.text(this.font, notches, this.imageWidth - 8 - this.font.width(notches), this.titleLabelY, 0xFF404040, false);
		Component collection = Component.translatable("gui.randywinterclassic26.collection",
				Charm.collection(this.player).size(), ModItems.CHARMS.size());
		graphics.text(this.font, collection, 8, COLLECTION_LABEL_Y, 0xFF404040, false);
		graphics.text(this.font, Component.translatable("gui.randywinterclassic26.fragments"), 8, FRAGMENT_Y + 4, 0xFF404040, false);
		String arrow = "\u2192";
		graphics.text(this.font, arrow, slotX(COLUMNS - 2) + (16 - this.font.width(arrow)) / 2, FRAGMENT_Y + 4, 0xFF404040, false);
	}
}
