package org.roview.randywinterclassic26.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import net.minecraft.server.level.ServerPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import org.roview.randywinterclassic26.charm.Charm;
import org.roview.randywinterclassic26.item.ModItems;

/** Keepsake Charm: the respawned player takes back what the old one kept. */
@Mixin(ServerPlayer.class)
abstract class KeepsakeRespawnMixin {
	@ModifyExpressionValue(method = "restoreFrom",
			at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/gamerules/GameRules;get(Lnet/minecraft/world/level/gamerules/GameRule;)Ljava/lang/Object;"))
	private Object randywinterclassic26$keepsake(Object keepInventory, ServerPlayer oldPlayer, boolean restoreAll) {
		return Charm.isWearing(oldPlayer, ModItems.KEEPSAKE_CHARM) ? Boolean.TRUE : keepInventory;
	}
}
