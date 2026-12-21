package org.roview.randywinterclassic26.client.mixin;

import java.util.Set;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.effect.MobEffect;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import org.roview.randywinterclassic26.power.MapPower;

/**
 * Xaero's Minimap refuses to open its waypoint screens while the "No Waypoints" effect is on (the Map Charms put it
 * on everyone without the Super Map Charm), by swapping the screen for null inside its own {@code Gui.setScreen}
 * hook. That hook casts the Gui to a Minecraft in that case and crashes the game (seen on 26.4.1 with Xaero's
 * Minimap 26.6.4: pressing B or U without the Super Map). So the locked screens are stopped here, first (low
 * priority number = earlier than Xaero's mixin), with a message instead.
 */
@Mixin(value = Gui.class, priority = 500)
public abstract class XaeroLockedScreenMixin {
	/** Screens Xaero replaces when waypoints are locked (found by name: nothing here compiles against Xaero). */
	private static final Set<String> WAYPOINT_SCREENS = Set.of("xaero.common.gui.GuiAddWaypoint", "xaero.common.gui.GuiWaypoints");

	@Inject(method = "setScreen", at = @At("HEAD"), cancellable = true)
	private void randywinterclassic26$keepLockedWaypointScreensShut(Screen screen, CallbackInfo ci) {
		if (screen == null || !WAYPOINT_SCREENS.contains(screen.getClass().getName())) {
			return;
		}
		Minecraft minecraft = Minecraft.getInstance();
		if (minecraft.player == null) {
			return;
		}
		Holder<MobEffect> locked = MapPower.Feature.WAYPOINTS.lock();
		boolean lockedNow = minecraft.player.hasEffect(locked);
		// Xaero's potion version of the same lock.
		Holder<MobEffect> harmful = BuiltInRegistries.MOB_EFFECT.get(Identifier.parse("xaerominimap:no_waypoints_harmful")).orElse(null);
		if (lockedNow || (harmful != null && minecraft.player.hasEffect(harmful))) {
			minecraft.player.sendOverlayMessage(Component.translatable("gui.randywinterclassic26.waypoints_locked"));
			ci.cancel();
		}
	}
}
