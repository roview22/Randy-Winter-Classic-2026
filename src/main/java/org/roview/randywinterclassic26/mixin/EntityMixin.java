package org.roview.randywinterclassic26.mixin;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import org.roview.randywinterclassic26.emblem.Emblem;
import org.roview.randywinterclassic26.power.ResistancePower;

/** An emblem dropped into the void is rescued onto solid ground instead of being deleted; fireproof totem. */
@Mixin(Entity.class)
abstract class EntityMixin {
	@Inject(method = "onBelowWorld", at = @At("HEAD"), cancellable = true)
	private void randywinterclassic26$rescueEmblemFromVoid(CallbackInfo ci) {
		if (!((Object) this instanceof ItemEntity item) || !Emblem.isTreasure(item.getItem()) || !(item.level() instanceof ServerLevel level)) {
			return;
		}
		int x = item.getBlockX();
		int z = item.getBlockZ();
		int y = level.getHeight(Heightmap.Types.MOTION_BLOCKING, x, z);
		if (y <= level.getMinY()) {
			// Nothing below (e.g. End void): fall back to the world origin, which always has ground in the End.
			x = 0;
			z = 0;
			y = level.getHeight(Heightmap.Types.MOTION_BLOCKING, x, z);
			if (y <= level.getMinY()) {
				BlockPos spawn = level.getRespawnData().pos();
				x = spawn.getX();
				y = spawn.getY();
				z = spawn.getZ();
			}
		}
		item.setDeltaMovement(Vec3.ZERO);
		item.teleportTo(x + 0.5, y + 1.0, z + 0.5);
		ci.cancel();
	}

	/** Super Resistance Totem: fireproof (no fire or lava damage, never burning). */
	@Inject(method = "fireImmune", at = @At("HEAD"), cancellable = true)
	private void randywinterclassic26$fireproofTotem(CallbackInfoReturnable<Boolean> cir) {
		if ((Object) this instanceof Player player && ResistancePower.isFireproof(player)) {
			cir.setReturnValue(true);
		}
	}
}
