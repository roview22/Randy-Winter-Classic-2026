package org.roview.randywinterclassic26.charm;

import java.util.Optional;

import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.flag.FeatureFlags;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.DataSlot;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.inventory.TransientCraftingContainer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.RecipeHolder;
import org.jspecify.annotations.Nullable;

import org.roview.randywinterclassic26.RandyWinterClassic26;
import org.roview.randywinterclassic26.block.ModBlocks;
import org.roview.randywinterclassic26.recipe.CharmRecipe;

/**
 * Charm Workstation: a 3x3 grid like a crafting table. The result slot shows the charm a pattern makes; clicking it
 * crafts the charm into the player's collection (it never becomes an item). Each charm can only be crafted once,
 * and upgrades need the lower tier in the collection (it isn't used up).
 */
public class CharmWorkstationMenu extends AbstractContainerMenu {
	public static final MenuType<CharmWorkstationMenu> TYPE = Registry.register(BuiltInRegistries.MENU,
			RandyWinterClassic26.id("charm_workstation"), new MenuType<>(CharmWorkstationMenu::new, FeatureFlags.VANILLA_SET));

	public static final int RESULT_SLOT = 0;
	private static final int GRID_START = 1;
	private static final int GRID_END = 10;
	private static final int INVENTORY_END = 46;

	/** No recipe matches the grid. */
	public static final int STATUS_NONE = 0;
	/** Click the result to craft. */
	public static final int STATUS_READY = 1;
	/** The player already has this charm. */
	public static final int STATUS_OWNED = 2;
	/** The recipe needs a charm the player doesn't have yet (see missingCharm). */
	public static final int STATUS_MISSING = 3;

	private final ContainerLevelAccess access;
	private final Player player;
	private final TransientCraftingContainer grid = new TransientCraftingContainer(this, 3, 3);
	private final SimpleContainer result = new SimpleContainer(1);
	private final DataSlot status = this.addDataSlot(DataSlot.standalone());
	private final DataSlot missing = this.addDataSlot(DataSlot.standalone());

	public CharmWorkstationMenu(int containerId, Inventory inventory) {
		this(containerId, inventory, ContainerLevelAccess.NULL);
	}

	public CharmWorkstationMenu(int containerId, Inventory inventory, ContainerLevelAccess access) {
		super(TYPE, containerId);
		this.access = access;
		this.player = inventory.player;
		// Same layout as the crafting table texture.
		this.addSlot(new Slot(this.result, 0, 124, 35, Slot.Section.RESULT) {
			@Override
			public boolean mayPlace(ItemStack stack) {
				return false;
			}

			@Override
			public boolean mayPickup(Player player) {
				return false;
			}
		});
		for (int y = 0; y < 3; y++) {
			for (int x = 0; x < 3; x++) {
				this.addSlot(new Slot(this.grid, x + y * 3, 30 + x * 18, 17 + y * 18, Slot.Section.INPUT));
			}
		}
		this.addStandardInventorySlots(inventory, 8, 84);
		this.missing.set(-1);
	}

	public static void init() {
		// Loading the class registers TYPE.
	}

	public int status() {
		return this.status.get();
	}

	/** The charm the current recipe still needs, when status() is STATUS_MISSING. */
	public @Nullable Item missingCharm() {
		int id = this.missing.get();
		return id < 0 ? null : BuiltInRegistries.ITEM.byId(id);
	}

	private Optional<RecipeHolder<CharmRecipe>> recipe(ServerLevel level) {
		CraftingInput input = this.grid.asCraftInput();
		return level.getServer().getRecipeManager().getRecipeFor(CharmRecipe.TYPE, input, level);
	}

	@Override
	public void slotsChanged(Container container) {
		if (this.player.level() instanceof ServerLevel level) {
			this.update(level);
		}
	}

	private void update(ServerLevel level) {
		Optional<RecipeHolder<CharmRecipe>> found = this.recipe(level);
		int status = STATUS_NONE;
		int missing = -1;
		ItemStack shown = ItemStack.EMPTY;
		if (found.isPresent()) {
			CharmRecipe recipe = found.get().value();
			shown = new ItemStack(recipe.result());
			if (Charm.owns(this.player, recipe.result())) {
				status = STATUS_OWNED;
			} else {
				status = STATUS_READY;
				for (Item required : recipe.requires()) {
					if (!Charm.owns(this.player, required)) {
						status = STATUS_MISSING;
						missing = BuiltInRegistries.ITEM.getId(required);
						break;
					}
				}
			}
		}
		this.result.setItem(0, shown);
		this.status.set(status);
		this.missing.set(missing);
		this.broadcastChanges();
	}

	/** Craft the charm shown in the result slot into the player's collection. Server side. */
	public boolean craft(ServerPlayer player) {
		ServerLevel level = player.level();
		Optional<RecipeHolder<CharmRecipe>> found = this.recipe(level);
		this.update(level);
		if (found.isEmpty() || this.status.get() != STATUS_READY) {
			return false;
		}
		Item charm = found.get().value().result();
		for (int i = 0; i < this.grid.getContainerSize(); i++) {
			if (!this.grid.getItem(i).isEmpty()) {
				this.grid.removeItem(i, 1);
			}
		}
		Charm.learn(player, charm);
		level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 1.5F, 1.0F);
		level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.PLAYER_LEVELUP, SoundSource.PLAYERS, 0.6F, 1.6F);
		player.sendOverlayMessage(Component.translatable("gui.randywinterclassic26.crafted", charm.getName(new ItemStack(charm))));
		this.update(level);
		return true;
	}

	@Override
	public void clicked(int slotIndex, int buttonNum, ContainerInput input, Player player) {
		if (slotIndex == RESULT_SLOT) {
			// The result is a charm for the collection, never an item on the cursor.
			if (player instanceof ServerPlayer serverPlayer) {
				this.craft(serverPlayer);
			}
			return;
		}
		super.clicked(slotIndex, buttonNum, input, player);
	}

	@Override
	public ItemStack quickMoveStack(Player player, int slotIndex) {
		Slot slot = this.slots.get(slotIndex);
		if (slotIndex == RESULT_SLOT || !slot.hasItem()) {
			return ItemStack.EMPTY;
		}
		ItemStack stack = slot.getItem();
		ItemStack original = stack.copy();
		boolean moved = slotIndex < GRID_END
				? this.moveItemStackTo(stack, GRID_END, INVENTORY_END, true)
				: this.moveItemStackTo(stack, GRID_START, GRID_END, false);
		if (!moved) {
			return ItemStack.EMPTY;
		}
		if (stack.isEmpty()) {
			slot.setByPlayer(ItemStack.EMPTY, original);
		} else {
			slot.setChanged();
		}
		return original;
	}

	@Override
	public boolean canTakeItemForPickAll(ItemStack carried, Slot target) {
		return target.container != this.result && super.canTakeItemForPickAll(carried, target);
	}

	@Override
	public void removed(Player player) {
		super.removed(player);
		this.access.execute((level, pos) -> this.clearContainer(player, this.grid));
	}

	@Override
	public boolean stillValid(Player player) {
		return stillValid(this.access, player, ModBlocks.CHARM_WORKSTATION);
	}
}
