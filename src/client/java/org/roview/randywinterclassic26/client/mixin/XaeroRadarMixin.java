package org.roview.randywinterclassic26.client.mixin;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import org.roview.randywinterclassic26.charm.Charm;
import org.roview.randywinterclassic26.item.ModItems;
import org.roview.randywinterclassic26.power.InvisibilityPower;
import org.roview.randywinterclassic26.power.MorphPower;

/**
 * Shroud and Invisibility Charms: leave the wearer off Xaero's radar. Targeted by name (Xaero isn't compiled against); if an update
 * moves this method, the client fails to start instead of silently showing wearers.
 */
@Pseudo
@Mixin(targets = "xaero.hud.minimap.radar.state.RadarStateUpdater", remap = false)
public abstract class XaeroRadarMixin {
	@Inject(method = "isInvisibleTo", at = @At("HEAD"), cancellable = true, require = 1)
	private void randywinterclassic26$shroud(Entity entity, Player viewer, CallbackInfoReturnable<Boolean> cir) {
		if (entity != viewer && entity instanceof Player other && (Charm.isWearing(other, ModItems.SHROUD_CHARM) || InvisibilityPower.isHidden(other) || MorphPower.morph(other) != null)) {
			cir.setReturnValue(true);
		}
	}
}
