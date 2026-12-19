package org.roview.randywinterclassic26.power;

import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.inventory.ChestMenu;

import org.roview.randywinterclassic26.charm.Charm;
import org.roview.randywinterclassic26.item.ModItems;
import org.roview.randywinterclassic26.network.OpenEnderChestPayload;

/** Ender Chest Charm: your ender chest, from a button on the inventory screen. */
public final class EnderChestPower {
	private EnderChestPower() {
	}

	public static void init() {
		PayloadTypeRegistry.serverboundPlay().register(OpenEnderChestPayload.TYPE, OpenEnderChestPayload.CODEC);
		ServerPlayNetworking.registerGlobalReceiver(OpenEnderChestPayload.TYPE, (payload, context) -> open(context.player()));
	}

	public static boolean open(ServerPlayer player) {
		if (!Charm.isWearing(player, ModItems.ENDER_CHEST_CHARM) || !player.isAlive() || player.isSpectator()) {
			return false;
		}
		player.openMenu(new SimpleMenuProvider((id, inventory, p) -> ChestMenu.threeRows(id, inventory, p.getEnderChestInventory()),
				Component.translatable("container.enderchest")));
		return true;
	}
}
