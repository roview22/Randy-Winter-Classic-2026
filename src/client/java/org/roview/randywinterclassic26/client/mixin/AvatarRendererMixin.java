package org.roview.randywinterclassic26.client.mixin;

import net.fabricmc.fabric.api.client.rendering.v1.FabricRenderState;
import net.minecraft.client.renderer.entity.player.AvatarRenderer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.world.entity.Avatar;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import org.roview.randywinterclassic26.client.flight.SupermanPose;
import org.roview.randywinterclassic26.client.render.CharmLayer;
import org.roview.randywinterclassic26.client.render.IcarusWingsLayer;
import org.roview.randywinterclassic26.item.ModItems;
import org.roview.randywinterclassic26.power.IcarusPower;
import org.roview.randywinterclassic26.charm.Charm;

@Mixin(AvatarRenderer.class)
abstract class AvatarRendererMixin {
	@Inject(
			method = "extractRenderState(Lnet/minecraft/world/entity/Avatar;Lnet/minecraft/client/renderer/entity/state/AvatarRenderState;F)V",
			at = @At("TAIL"))
	private void randywinterclassic26$extractViltrumiteState(Avatar entity, AvatarRenderState state, float partialTicks, CallbackInfo ci) {
		FabricRenderState data = (FabricRenderState) state;
		ItemStackRenderState charm = data.getData(CharmLayer.CHARM);
		ItemStack charmStack = entity instanceof Player player ? Charm.displayed(player) : ItemStack.EMPTY;
		if (charmStack.isEmpty()) {
			if (charm != null) {
				charm.clear();
			}
		} else {
			if (charm == null) {
				charm = new ItemStackRenderState();
				data.setData(CharmLayer.CHARM, charm);
			}
			((LivingEntityRendererAccessor) this).randywinterclassic26$getItemModelResolver()
					.updateForLiving(charm, charmStack, ItemDisplayContext.FIXED, entity);
		}

		boolean wingsWorn = entity instanceof Player player && Charm.isWearing(player, ModItems.ICARUS_CHARM);
		data.setData(IcarusWingsLayer.WINGS, wingsWorn
				? new IcarusWingsLayer.Wings(!entity.onGround() && !entity.isInWater(), IcarusPower.state((Player) entity) != IcarusPower.WHOLE)
				: null);

		// Fast-flying Viltrumites render body-first along their look direction, like elytra flight (visual only).
		if (entity instanceof Player player) {
			if (SupermanPose.limbsStill(player)) {
				state.walkAnimationSpeed = 0.0F;
			}
			float ticks = SupermanPose.poseTicks(player, partialTicks);
			if (ticks > 0) {
				state.isFallFlying = true;
				state.fallFlyingTimeInTicks = ticks;
			}
		}
	}
}
