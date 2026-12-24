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
import org.roview.randywinterclassic26.charm.CharmRarity;
import org.roview.randywinterclassic26.power.CombatLock;
import org.roview.randywinterclassic26.charm.ShrimpFragments;
import org.roview.randywinterclassic26.charm.ShrimpThrone;
import org.roview.randywinterclassic26.item.ModItems;
import org.roview.randywinterclassic26.recipe.CharmRecipe;

/**
 * Charms screen (Hollow Knight style), top to bottom: the equipped charms (nine slots, so you see how many are left),
 * the notch bar (a bright pip per free notch, a pip in the rarity colour of the charm using it, and dark locked ones;
 * each locked one shows an unlock item not used yet, and clicking it spends that item), then the collection in a scrolling list with a section per rarity, each
 * charm showing its notch cost. Click a charm to equip it or take it off (not while in combat), or to craft one you
 * don't have yet. Hovering a charm shows its recipe beside the window. The Shrimp Charm sits apart with its fragments.
 */
public class CharmScreen extends AbstractContainerScreen<CharmMenu> {
	private static final Identifier CHEST = Identifier.withDefaultNamespace("textures/gui/container/generic_54.png");
	private static final Identifier EMPTY_SLOT = RandyWinterClassic26.id("container/slot/charm");
	private static final int PANEL = 0xFFC6C6C6;
	private static final int COLUMNS = 9;
	private static final int TOOLTIP_WIDTH = 190;
	private static final int EQUIPPED_LABEL_Y = 17;
	private static final int EQUIPPED_Y = 27;
	/** The row of pure-only slots under the equipped row: the label at the left, five slots at the right. */
	private static final int PURE_Y = 46;
	private static final int PURE_FIRST_COLUMN = COLUMNS - Charm.PURE_SLOTS;
	private static final int NOTCH_LABEL_Y = 68;
	private static final int PIP_Y = 76;
	private static final int PIP_WIDTH = 16;
	private static final int PIP_HEIGHT = 7;
	/** Every locked notch is a full slot showing an item that would unlock it, so the row is a slot tall. */
	private static final int PIP_SLOT = 16;
	private static final int DIVIDER_Y = 96;
	/** The scrolling collection: a window onto the sections below. */
	private static final int VIEW_TOP = 100;
	private static final int VIEW_HEIGHT = 90;
	private static final int HEADING_HEIGHT = 11;
	private static final int SECTION_GAP = 3;
	private static final int SCROLL_STEP = 18;
	/** Below the collection: the label, the four Shrimp Fragments, an arrow and the Shrimp Charm they make. */
	private static final int FRAGMENT_Y = VIEW_TOP + VIEW_HEIGHT + 5;
	private static final int HEIGHT = FRAGMENT_Y + 16 + 5 + 7;

	/** Every charm shown in the scrolling collection: all but the Shrimp Charm, which is drawn with its fragments. */
	private static final List<CharmItem> GRID = ModItems.CHARMS.stream().filter(charm -> charm != ModItems.SHRIMP_CHARM).toList();
	/** One heading per rarity, at its height within the scrolling content. */
	private record Section(CharmRarity rarity, int y, int count) {
	}

	private static final List<Section> SECTIONS = new ArrayList<>();
	/** Where each GRID charm sits within the scrolling content (x is within the window). */
	private static final int[] CONTENT_X = new int[GRID.size()];
	private static final int[] CONTENT_Y = new int[GRID.size()];
	private static final int CONTENT_HEIGHT;

	static {
		int y = 0;
		for (CharmRarity rarity : CharmRarity.values()) {
			List<CharmItem> group = GRID.stream().filter(charm -> charm.rarity() == rarity).toList();
			if (group.isEmpty()) {
				continue;
			}
			SECTIONS.add(new Section(rarity, y, group.size()));
			y += HEADING_HEIGHT;
			for (int k = 0; k < group.size(); k++) {
				int index = GRID.indexOf(group.get(k));
				CONTENT_X[index] = slotX(k % COLUMNS);
				CONTENT_Y[index] = y + (k / COLUMNS) * 18;
			}
			y += (group.size() + COLUMNS - 1) / COLUMNS * 18 + SECTION_GAP;
		}
		CONTENT_HEIGHT = y - SECTION_GAP;
	}

	private final Player player;
	/** How far the collection is scrolled, in pixels. */
	private int scroll;
	/** The Shrimp Charm was clicked once and, as it can't be taken off again, waits for a second click. */
	private boolean confirmShrimp;

	/** How far the collection is scrolled, in pixels (for tests). */
	public int scrollAmount() {
		return this.scroll;
	}

	public CharmScreen(CharmMenu menu, Inventory inventory, Component title) {
		super(menu, inventory, title, 176, HEIGHT);
		this.player = inventory.player;
	}

	private static int slotX(int column) {
		return 8 + column * 18;
	}

	private static int pureX(int index) {
		return slotX(PURE_FIRST_COLUMN + index);
	}

	/** The centre of pure slot index on the screen, in GUI units (for tests). */
	public double[] pureSlotCentre(int index) {
		return new double[] {this.leftPos + pureX(index) + 8, this.topPos + PURE_Y + 8};
	}

	private static int maxScroll() {
		return Math.max(0, CONTENT_HEIGHT - VIEW_HEIGHT);
	}

	/** Where ModItems.CHARMS.get(index) is drawn, within the window: {x, y}. The grid charms scroll. */
	private int[] charmPos(int index) {
		CharmItem charm = ModItems.CHARMS.get(index);
		if (charm == ModItems.SHRIMP_CHARM) {
			return new int[] {slotX(COLUMNS - 1), FRAGMENT_Y};
		}
		int g = GRID.indexOf(charm);
		return new int[] {CONTENT_X[g], VIEW_TOP + CONTENT_Y[g] - this.scroll};
	}

	/** Whether a grid charm's slot is inside the collection window. The Shrimp Charm is always shown. */
	private boolean visible(int index) {
		int[] pos = this.charmPos(index);
		return ModItems.CHARMS.get(index) == ModItems.SHRIMP_CHARM || (pos[1] + 17 > VIEW_TOP && pos[1] - 1 < VIEW_TOP + VIEW_HEIGHT);
	}

	/** Scrolls the collection so this charm is in view and returns where its centre is on the screen, in GUI units. */
	public double[] centreOf(Item charm) {
		int index = ModItems.CHARMS.indexOf(charm);
		int[] pos = this.charmPos(index);
		if (charm != ModItems.SHRIMP_CHARM && (pos[1] < VIEW_TOP || pos[1] + 16 > VIEW_TOP + VIEW_HEIGHT)) {
			this.scroll = Math.clamp(this.scroll + pos[1] - VIEW_TOP - 18, 0, maxScroll());
			pos = this.charmPos(index);
		}
		return new double[] {this.leftPos + pos[0] + 8, this.topPos + pos[1] + 8};
	}

	/** The centre of a notch pip on the screen, in GUI units. */
	public double[] pipCentre(int index) {
		return new double[] {this.leftPos + pipX(index) + PIP_WIDTH / 2.0, this.topPos + PIP_Y + PIP_SLOT / 2.0};
	}

	/** A recessed inventory-style slot at x, y (the 16 by 16 item area). */
	private static void slotBackground(GuiGraphicsExtractor graphics, int x, int y) {
		graphics.fill(x - 1, y - 1, x + 17, y + 17, 0xFF373737);
		graphics.fill(x, y, x + 18, y + 18, 0xFFFFFFFF);
		graphics.fill(x, y, x + 17, y + 17, 0xFF8B8B8B);
	}

	@Override
	public void extractBackground(GuiGraphicsExtractor graphics) {
		super.extractBackground(graphics);
		int x = this.leftPos;
		int y = this.topPos;
		// The frame from the chest texture: title bar, plain side borders all the way down, bottom edge.
		graphics.blit(GuiPipeline.TEXTURED, CHEST, x, y, 0.0F, 0.0F, this.imageWidth, 17, 256, 256);
		for (int done = 17; done < HEIGHT - 7; done += 90) {
			graphics.blit(GuiPipeline.TEXTURED, CHEST, x, y + done, 0.0F, 17.0F, this.imageWidth, Math.min(90, HEIGHT - 7 - done), 256, 256);
		}
		graphics.fill(x + 7, y + 17, x + 169, y + HEIGHT - 7, PANEL);
		graphics.blit(GuiPipeline.TEXTURED, CHEST, x, y + HEIGHT - 7, 0.0F, 215.0F, this.imageWidth, 7, 256, 256);
		graphics.fill(x + 8, y + DIVIDER_Y, x + 168, y + DIVIDER_Y + 1, 0xFF8B8B8B);
		graphics.fill(x + 8, y + DIVIDER_Y + 1, x + 168, y + DIVIDER_Y + 2, 0xFFFFFFFF);

		this.extractPips(graphics, x, y);

		List<CharmItem> equipped = Charm.equipped(this.player);
		List<CharmItem> normal = Charm.equippedNormal(this.player);
		for (int i = 0; i < Charm.SLOTS; i++) {
			slotBackground(graphics, x + slotX(i), y + EQUIPPED_Y);
			if (i < normal.size()) {
				graphics.item(new ItemStack(normal.get(i)), x + slotX(i), y + EQUIPPED_Y);
			} else {
				graphics.blitSprite(GuiPipeline.TEXTURED, EMPTY_SLOT, x + slotX(i), y + EQUIPPED_Y, 16, 16);
			}
		}
		List<CharmItem> pure = Charm.equippedPure(this.player);
		for (int i = 0; i < Charm.PURE_SLOTS; i++) {
			int px = x + pureX(i);
			slotBackground(graphics, px, y + PURE_Y);
			if (i < pure.size()) {
				graphics.item(new ItemStack(pure.get(i)), px, y + PURE_Y);
			} else {
				graphics.blitSprite(GuiPipeline.TEXTURED, EMPTY_SLOT, px, y + PURE_Y, 16, 16);
			}
		}

		// The collection, clipped to its window.
		graphics.enableScissor(x + 7, y + VIEW_TOP, x + 169, y + VIEW_TOP + VIEW_HEIGHT);
		for (Section section : SECTIONS) {
			int hy = y + VIEW_TOP + section.y() - this.scroll;
			graphics.fill(x + 8, hy + 1, x + 15, hy + 8, 0xFF373737);
			graphics.fill(x + 9, hy + 2, x + 14, hy + 7, 0xFF000000 | section.rarity().color());
			Component title = Component.translatable(section.rarity().translationKey()).append(" (" + section.count() + ")");
			graphics.text(this.font, title, x + 19, hy, 0xFF404040, false);
			int lineStart = x + 19 + this.font.width(title) + 4;
			graphics.fill(lineStart, hy + 4, x + 168, hy + 5, 0xFF8B8B8B);
		}
		for (int i = 0; i < ModItems.CHARMS.size(); i++) {
			if (!this.visible(i)) {
				continue;
			}
			int[] pos = this.charmPos(i);
			slotBackground(graphics, x + pos[0], y + pos[1]);
			graphics.item(new ItemStack(ModItems.CHARMS.get(i)), x + pos[0], y + pos[1]);
		}
		graphics.disableScissor();
		this.extractScrollbar(graphics, x, y);

		for (int i = 0; i < ShrimpFragments.ALL.size(); i++) {
			int sx = x + fragmentX(i);
			slotBackground(graphics, sx, y + FRAGMENT_Y);
			graphics.item(new ItemStack(ShrimpFragments.ALL.get(i)), sx, y + FRAGMENT_Y);
		}
		// The Shrimp Charm itself: it sits below the scrolling window, so the loop above (clipped to it) never draws it.
		slotBackground(graphics, x + slotX(COLUMNS - 1), y + FRAGMENT_Y);
		graphics.item(new ItemStack(ModItems.SHRIMP_CHARM), x + slotX(COLUMNS - 1), y + FRAGMENT_Y);

		// Over the icons: dim charms not crafted yet, mark equipped ones, show each cost, highlight the hovered one.
		graphics.nextStratum();
		graphics.enableScissor(x + 7, y + VIEW_TOP, x + 169, y + VIEW_TOP + VIEW_HEIGHT);
		for (int i = 0; i < ModItems.CHARMS.size(); i++) {
			CharmItem charm = ModItems.CHARMS.get(i);
			if (charm == ModItems.SHRIMP_CHARM || !this.visible(i)) {
				continue;
			}
			int[] pos = this.charmPos(i);
			this.extractCharmOverlay(graphics, charm, x + pos[0], y + pos[1], equipped);
		}
		graphics.disableScissor();
		for (int i = 0; i < pure.size(); i++) {
			this.paleWash(graphics, x + pureX(i), y + PURE_Y);
		}
		this.extractCharmOverlay(graphics, (CharmItem) ModItems.SHRIMP_CHARM, x + slotX(COLUMNS - 1), y + FRAGMENT_Y, equipped);
		for (int i = 0; i < ShrimpFragments.ALL.size(); i++) {
			if (!ShrimpFragments.has(this.player, ShrimpFragments.ALL.get(i))) {
				graphics.fill(x + fragmentX(i), y + FRAGMENT_Y, x + fragmentX(i) + 16, y + FRAGMENT_Y + 16, 0xC08B8B8B);
			} else if (this.player.getAttachedOrElse(ShrimpThrone.STATE, -1) == ShrimpThrone.PURE_ERA) {
				this.paleWash(graphics, x + fragmentX(i), y + FRAGMENT_Y);
			}
		}
		double mouseX = this.mouseX();
		double mouseY = this.mouseY();
		if (this.charmAt(mouseX, mouseY) != null) {
			int[] pos = this.hoveredSlot(mouseX, mouseY);
			graphics.fill(pos[0], pos[1], pos[0] + 16, pos[1] + 16, 0x80FFFFFF);
		}
	}

	private void extractCharmOverlay(GuiGraphicsExtractor graphics, CharmItem charm, int sx, int sy, List<CharmItem> equipped) {
		if (!Charm.owns(this.player, charm)) {
			graphics.fill(sx, sy, sx + 16, sy + 16, 0xC08B8B8B);
		} else if (equipped.contains(charm)) {
			// Equipped: a gold frame.
			graphics.fill(sx - 1, sy - 1, sx + 17, sy, 0xFFFFD34A);
			graphics.fill(sx - 1, sy + 16, sx + 17, sy + 17, 0xFFFFD34A);
			graphics.fill(sx - 1, sy, sx, sy + 16, 0xFFFFD34A);
			graphics.fill(sx + 16, sy, sx + 17, sy + 16, 0xFFFFD34A);
		}
		if (Charm.isPure(this.player, charm)) {
			this.paleWash(graphics, sx, sy);
		}
		// The notch cost, small in the corner.
		graphics.text(this.font, String.valueOf(Charm.cost(this.player, charm)), sx + 11, sy + 8, 0xFFFFFFFF, true);
	}

	/** A Pure charm is drawn pale white: its icon washed out with a translucent white layer. */
	private void paleWash(GuiGraphicsExtractor graphics, int sx, int sy) {
		graphics.fill(sx, sy, sx + 16, sy + 16, 0xB0F4F8FF);
	}

	private void extractScrollbar(GuiGraphicsExtractor graphics, int x, int y) {
		if (maxScroll() == 0) {
			return;
		}
		int top = y + VIEW_TOP;
		graphics.fill(x + 170, top, x + 173, top + VIEW_HEIGHT, 0xFF555555);
		int thumb = Math.max(10, VIEW_HEIGHT * VIEW_HEIGHT / CONTENT_HEIGHT);
		int offset = (VIEW_HEIGHT - thumb) * this.scroll / maxScroll();
		graphics.fill(x + 170, top + offset, x + 173, top + offset + thumb, 0xFFE0E0E0);
	}

	private void extractPips(GuiGraphicsExtractor graphics, int x, int y) {
		// One pip per notch, aligned under the slot columns: used ones in the rarity colour of the charm using them
		// (in equip order), free ones bright, locked ones dark.
		int[] colors = new int[Charm.NOTCHES];
		int filled = 0;
		for (CharmItem charm : Charm.equipped(this.player)) {
			for (int n = 0; n < Charm.cost(this.player, charm) && filled < colors.length; n++) {
				colors[filled++] = 0xFF000000 | charm.rarity().color();
			}
		}
		int capacity = Charm.capacity(this.player);
		for (int i = 0; i < Charm.NOTCHES; i++) {
			int px = x + pipX(i);
			int py = y + PIP_Y + (PIP_SLOT - PIP_HEIGHT) / 2;
			if (i < capacity) {
				graphics.fill(px, py, px + PIP_WIDTH, py + PIP_HEIGHT, 0xFF373737);
				if (i < filled) {
					graphics.fill(px + 1, py + 1, px + PIP_WIDTH - 1, py + PIP_HEIGHT - 1, colors[i]);
				} else {
					// Free: an empty, bright-rimmed notch. A used Common notch is solid white, so a free one can't be white too.
					graphics.fill(px, py, px + PIP_WIDTH, py + PIP_HEIGHT, 0xFFF4F4F4);
					graphics.fill(px + 2, py + 2, px + PIP_WIDTH - 2, py + PIP_HEIGHT - 2, 0xFF3C3C3C);
				}
			} else {
				// A locked notch: a slot holding an item that unlocks it, green if you have it, red if not.
				this.extractUnlockSlot(graphics, i, px, y + PIP_Y);
			}
		}
	}

	/** The item the locked notch at this pip shows: those not used yet, in order. */
	private Item unlockItem(int index) {
		return Charm.remainingNotchItems(this.player).get(index - Charm.capacity(this.player));
	}

	private void extractUnlockSlot(GuiGraphicsExtractor graphics, int index, int ix, int iy) {
		Item cost = this.unlockItem(index);
		boolean affordable = this.canAfford(cost);
		boolean hovered = this.isOverPip(index, this.mouseX(), this.mouseY());
		graphics.fill(ix, iy, ix + PIP_SLOT, iy + PIP_SLOT, hovered ? 0xFFFFFFFF : affordable ? 0xFF2E7D32 : 0xFF7A2A2A);
		graphics.fill(ix + 1, iy + 1, ix + PIP_SLOT - 1, iy + PIP_SLOT - 1, 0xFF373737);
		graphics.item(new ItemStack(cost), ix, iy);
	}

	private boolean canAfford(Item cost) {
		return this.player.hasInfiniteMaterials() || this.player.getInventory().hasAnyOf(Set.of(cost));
	}

	/** The locked notch (index into the pips) the mouse is over; -1 if none. */
	private int lockedNotchAt(double mouseX, double mouseY) {
		for (int i = Charm.capacity(this.player); i < Charm.NOTCHES; i++) {
			if (this.isOverPip(i, mouseX, mouseY)) {
				return i;
			}
		}
		return -1;
	}

	/** What this locked notch costs, then every unlock item, the used ones dimmed, so players can plan. */
	private List<Component> unlockTooltip(int index) {
		Item cost = this.unlockItem(index);
		List<Item> spent = Charm.spentNotchItems(this.player);
		List<Component> lines = new ArrayList<>();
		lines.add(Component.translatable("gui.randywinterclassic26.unlock_notch").withStyle(ChatFormatting.GOLD));
		lines.add(Component.translatable("gui.randywinterclassic26.unlock_cost", cost.getName(cost.getDefaultInstance())).withStyle(ChatFormatting.GRAY));
		lines.add(this.canAfford(cost)
				? Component.translatable("gui.randywinterclassic26.unlock_click").withStyle(ChatFormatting.GREEN)
				: Component.translatable("gui.randywinterclassic26.unlock_missing").withStyle(ChatFormatting.RED));
		lines.add(Component.empty());
		lines.add(Component.translatable("gui.randywinterclassic26.unlock_list").withStyle(ChatFormatting.GRAY));
		for (Item item : Charm.UNLOCK_COSTS) {
			boolean used = spent.contains(item);
			ChatFormatting colour = used ? ChatFormatting.DARK_GRAY : item == cost ? ChatFormatting.YELLOW : ChatFormatting.GRAY;
			Component name = item.getName(item.getDefaultInstance());
			lines.add(Component.literal(used ? "\u2714 " : "  ").append(name).withStyle(colour));
		}
		return lines;
	}

	@Override
	public void extractRenderState(GuiGraphicsExtractor graphics) {
		super.extractRenderState(graphics);
		double mouseX = this.mouseX();
		double mouseY = this.mouseY();
		int locked = this.lockedNotchAt(mouseX, mouseY);
		if (locked >= 0) {
			graphics.setTooltipForNextFrame(this.font, this.unlockTooltip(locked), Optional.empty(), (int) mouseX, (int) mouseY);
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
		if (hovered != ModItems.SHRIMP_CHARM) {
			this.confirmShrimp = false;
		}
		if (hovered == null) {
			return;
		}
		List<Component> lines = new ArrayList<>(Screen.getTooltipFromItem(this.minecraft, new ItemStack(hovered)));
		if (Charm.isPure(this.player, hovered)) {
			// It already is Pure and costs nothing: drop the lines that say otherwise.
			lines.removeIf(line -> line.getContents() instanceof net.minecraft.network.chat.contents.TranslatableContents translatable
					&& (translatable.getKey().startsWith("tooltip.randywinterclassic26.notch_cost")
					|| translatable.getKey().equals("tooltip.randywinterclassic26.can_be_pure")));
			lines.add(Component.empty());
			lines.add(Component.translatable("gui.randywinterclassic26.pure.is").withStyle(ChatFormatting.WHITE));
			if (hovered == ModItems.SHRIMP_CHARM) {
				// A Pure Shrimp has neither the hearts nor the toughness its perks promise.
				lines.removeIf(line -> line.getContents() instanceof net.minecraft.network.chat.contents.TranslatableContents translatable
						&& translatable.getKey().equals("tooltip.randywinterclassic26.perk.viltrumite_tough"));
				lines.replaceAll(line -> line.getContents() instanceof net.minecraft.network.chat.contents.TranslatableContents translatable
						&& translatable.getKey().equals("tooltip.randywinterclassic26.perk.viltrumite_might")
						? Component.translatable("tooltip.randywinterclassic26.perk.viltrumite_pure_might").withStyle(line.getStyle()) : line);
				lines.add(Component.translatable("gui.randywinterclassic26.pure.shrimp").withStyle(ChatFormatting.GRAY));
			}
		}
		lines.add(Component.empty());
		lines.add(this.actionLine(hovered));
		if (Charm.canPurify(this.player, hovered)) {
			CharmRecipe pureRecipe = CharmRecipesClient.pureRecipeFor(hovered);
			lines.add(pureRecipe != null && pureRecipe.canCraft(this.player)
					? Component.translatable("gui.randywinterclassic26.pure.click").withStyle(ChatFormatting.AQUA)
					: Component.translatable("gui.randywinterclassic26.pure.missing").withStyle(ChatFormatting.GRAY));
		}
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
			if (missing != null && recipe.wantsEveryOtherCharm(this.player) && recipe.requires().stream().allMatch(item -> Charm.has(this.player, item))) {
				int[] counts = recipe.otherCharmsOwned(this.player);
				return Component.translatable("gui.randywinterclassic26.recipe.every_charm_left", counts[1] - counts[0]).withStyle(ChatFormatting.RED);
			}
			if (missing != null) {
				return Component.translatable("gui.randywinterclassic26.recipe.need", Component.literal(missing.getName(new ItemStack(missing)).getString())).withStyle(ChatFormatting.RED);
			}
			return recipe.canCraft(this.player)
					? Component.translatable("gui.randywinterclassic26.charm.click_craft").withStyle(ChatFormatting.GREEN)
					: Component.translatable("gui.randywinterclassic26.charm.missing_items").withStyle(ChatFormatting.RED);
		}
		int locked = CombatLock.remaining(this.player);
		if (locked > 0) {
			return Component.translatable("gui.randywinterclassic26.charm.locked_combat", (locked + 19) / 20).withStyle(ChatFormatting.RED);
		}
		if (charm == ModItems.SHRIMP_CHARM && Charm.isWearing(this.player, charm) && ShrimpThrone.bound(this.player)) {
			return Component.translatable("gui.randywinterclassic26.throne.bound").withStyle(ChatFormatting.LIGHT_PURPLE);
		}
		if (this.wouldCrown(charm)) {
			return Component.translatable(this.confirmShrimp ? "gui.randywinterclassic26.throne.confirm" : "gui.randywinterclassic26.throne.warn")
					.withStyle(ChatFormatting.LIGHT_PURPLE);
		}
		if (Charm.isWearing(this.player, charm)) {
			return Component.translatable("gui.randywinterclassic26.charm.click_remove").withStyle(ChatFormatting.YELLOW);
		}
		Component reason = Charm.checkEquip(this.player, charm).reason();
		return reason == null
				? Component.translatable("gui.randywinterclassic26.charm.click_equip").withStyle(ChatFormatting.GREEN)
				: reason.copy().withStyle(ChatFormatting.RED);
	}

	/** Whether clicking this would make the player the Viltrumite for good. */
	private boolean wouldCrown(Item charm) {
		return charm == ModItems.SHRIMP_CHARM && this.player.getAttachedOrElse(ShrimpThrone.STATE, -1) == ShrimpThrone.FREE
				&& Charm.canEquip(this.player, charm);
	}

	/** The hovered charm's recipe in a small panel beside the window: the 3x3 grid and any charms it needs. */
	private void extractRecipe(GuiGraphicsExtractor graphics, Item charm) {
		// Once a charm that can be Pure is owned, its recipe is the Pure one.
		boolean showPure = Charm.canPurify(this.player, charm) && CharmRecipesClient.pureRecipeFor(charm) != null;
		CharmRecipe recipe = showPure ? CharmRecipesClient.pureRecipeFor(charm) : CharmRecipesClient.recipeFor(charm);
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
						// Plain text: an item's own name carries its rarity colour, which would hide the green or red.
						Component.literal(required.getName(new ItemStack(required)).getString())).withStyle(have ? ChatFormatting.DARK_GREEN : ChatFormatting.DARK_RED));
			}
		}
		if (recipe != null && recipe.wantsEveryOtherCharm(this.player)) {
			int[] counts = recipe.otherCharmsOwned(this.player);
			boolean all = counts[0] == counts[1];
			notes.add(Component.translatable("gui.randywinterclassic26.recipe.every_charm", counts[0], counts[1])
					.withStyle(all ? ChatFormatting.DARK_GREEN : ChatFormatting.DARK_RED));
		}
		List<net.minecraft.util.FormattedCharSequence> wrapped = new ArrayList<>();
		for (Component note : notes) {
			wrapped.addAll(this.font.split(note, width - 8));
		}
		ShapedRecipePattern shape = recipe == null ? null : recipe.shape().orElse(null);
		int gridHeight = shape == null ? 0 : 3 * 18 + 4;
		int height = 16 + gridHeight + wrapped.size() * 10 + (icons.size() + 3) / 4 * 18 + (icons.isEmpty() ? 0 : 2) + 4;
		graphics.fill(px, py, px + width, py + height, 0xFF373737);
		graphics.fill(px + 1, py + 1, px + width - 1, py + height - 1, PANEL);
		graphics.text(this.font, Component.translatable(showPure ? "gui.randywinterclassic26.recipe.title_pure" : "gui.randywinterclassic26.recipe.title"), px + 5, py + 5, 0xFF404040, false);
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
			boolean owned = Charm.owns(this.player, charm) && !showPure;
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
		// The notes go under the icons, not over them.
		ty += (icons.size() + 3) / 4 * 18 + (icons.isEmpty() ? 0 : 2);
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
	public boolean mouseScrolled(double x, double y, double scrollX, double scrollY) {
		if (maxScroll() > 0 && scrollY != 0.0) {
			this.scroll = Math.clamp(this.scroll - (int) Math.signum(scrollY) * SCROLL_STEP, 0, maxScroll());
			return true;
		}
		return super.mouseScrolled(x, y, scrollX, scrollY);
	}

	@Override
	public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
		if (!event.isLeftMouse()) {
			return super.mouseClicked(event, doubleClick);
		}
		int locked = this.lockedNotchAt(event.x(), event.y());
		if (locked >= 0) {
			this.minecraft.gameMode.handleInventoryButtonClick(this.menu.containerId,
					CharmMenu.unlockButton(Charm.UNLOCK_COSTS.indexOf(this.unlockItem(locked))));
			return true;
		}
		Item charm = this.charmAt(event.x(), event.y());
		if (charm != null) {
			int index = ModItems.CHARMS.indexOf(charm);
			if (index >= 0) {
				// Shift + click an owned charm that can be Pure makes it Pure; any other click crafts, equips or removes.
				boolean purify = (event.hasShiftDown() || this.minecraft.hasShiftDown()) && Charm.canPurify(this.player, charm);
				if (!purify && this.wouldCrown(charm) && !this.confirmShrimp) {
					this.confirmShrimp = true;
					return true;
				}
				this.confirmShrimp = false;
				this.minecraft.gameMode.handleInventoryButtonClick(this.menu.containerId,
						purify ? CharmMenu.purifyButton(index) : CharmMenu.toggleButton(index));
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
			List<CharmItem> equipped = Charm.equippedNormal(this.player);
			return slot[2] < equipped.size() ? equipped.get(slot[2]) : null;
		}
		if (slot[3] == 2) {
			List<CharmItem> pure = Charm.equippedPure(this.player);
			return slot[2] < pure.size() ? pure.get(slot[2]) : null;
		}
		return ModItems.CHARMS.get(slot[2]);
	}

	/** {screen x, screen y, index, isEquippedRow} of the charm slot under the mouse, or null. */
	private int @Nullable [] hoveredSlot(double mouseX, double mouseY) {
		for (int i = 0; i < Charm.SLOTS; i++) {
			int sx = this.leftPos + slotX(i);
			int sy = this.topPos + EQUIPPED_Y;
			if (mouseX >= sx - 1 && mouseX < sx + 17 && mouseY >= sy - 1 && mouseY < sy + 17) {
				return i < Charm.equippedNormal(this.player).size() ? new int[] {sx, sy, i, 1} : null;
			}
		}
		for (int i = 0; i < Charm.PURE_SLOTS; i++) {
			int sx = this.leftPos + pureX(i);
			int sy = this.topPos + PURE_Y;
			if (mouseX >= sx - 1 && mouseX < sx + 17 && mouseY >= sy - 1 && mouseY < sy + 17) {
				return i < Charm.equippedPure(this.player).size() ? new int[] {sx, sy, i, 2} : null;
			}
		}
		boolean inView = mouseY >= this.topPos + VIEW_TOP && mouseY < this.topPos + VIEW_TOP + VIEW_HEIGHT;
		for (int i = 0; i < ModItems.CHARMS.size(); i++) {
			boolean shrimp = ModItems.CHARMS.get(i) == ModItems.SHRIMP_CHARM;
			if (!shrimp && !inView) {
				continue;
			}
			int[] pos = this.charmPos(i);
			int sx = this.leftPos + pos[0];
			int sy = this.topPos + pos[1];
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
		return mouseX >= px && mouseX < px + PIP_WIDTH && mouseY >= py && mouseY < py + PIP_SLOT;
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
		int locked = CombatLock.remaining(this.player);
		Component right = locked > 0
				? Component.translatable("gui.randywinterclassic26.combat_locked", (locked + 19) / 20).withStyle(ChatFormatting.DARK_RED)
				: Component.translatable("gui.randywinterclassic26.collection", Charm.collection(this.player).size(), ModItems.CHARMS.size());
		graphics.text(this.font, right, this.imageWidth - 8 - this.font.width(right), this.titleLabelY, 0xFF404040, false);
		graphics.text(this.font, Component.translatable("gui.randywinterclassic26.equipped", Charm.equippedNormal(this.player).size(), Charm.SLOTS),
				8, EQUIPPED_LABEL_Y, 0xFF404040, false);
		graphics.text(this.font, Component.translatable("gui.randywinterclassic26.pure.label", Charm.equippedPure(this.player).size(), Charm.PURE_SLOTS),
				8, PURE_Y + 4, 0xFF404040, false);
		graphics.text(this.font, Component.translatable("gui.randywinterclassic26.notches", Charm.capacity(this.player) - Charm.usedNotches(this.player)),
				8, NOTCH_LABEL_Y, 0xFF404040, false);
		graphics.text(this.font, Component.translatable("gui.randywinterclassic26.fragments"), 8, FRAGMENT_Y + 4, 0xFF404040, false);
		String arrow = "\u2192";
		graphics.text(this.font, arrow, slotX(COLUMNS - 2) + (16 - this.font.width(arrow)) / 2, FRAGMENT_Y + 4, 0xFF404040, false);
	}
}
