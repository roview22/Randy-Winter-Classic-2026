package org.roview.randywinterclassic26.client.mixin;

import net.fabricmc.fabric.api.client.rendering.v1.FabricRenderState;
import net.minecraft.client.renderer.entity.player.AvatarRenderer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.world.entity.Avatar;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import org.roview.randywinterclassic26.client.flight.SupermanPose;
import org.roview.randywinterclassic26.client.render.CharmLayer;
import org.roview.randywinterclassic26.client.render.IcarusWingsLayer;
import org.roview.randywinterclassic26.item.ModItems;
import org.roview.randywinterclassic26.power.IcarusPower;
import org.roview.randywinterclassic26.charm.Charm;
import org.roview.randywinterclassic26.client.MorphClient;
import org.roview.randywinterclassic26.power.MorphPower;

@Mixin(AvatarRenderer.class)
abstract class AvatarRendererMixin {
	/** X-Ray Charm: a morphed player's name is shown even when a Prop is invisible, so it can say what they are. */
	@Inject(method = "shouldShowName(Lnet/minecraft/world/entity/Avatar;D)Z", at = @At("RETURN"), cancellable = true)
	private void randywinterclassic26$nameMorphs(Avatar entity, double distanceSq, CallbackInfoReturnable<Boolean> cir) {
		if (!cir.getReturnValueZ() && entity instanceof Player player && MorphPower.morph(player) != null && MorphClient.seesThrough(player)) {
			cir.setReturnValue(true);
		}
	}

	@Inject(
			method = "extractRenderState(Lnet/minecraft/world/entity/Avatar;Lnet/minecraft/client/renderer/entity/state/AvatarRenderState;F)V",
			at = @At("TAIL"))
	private void randywinterclassic26$extractViltrumiteState(Avatar entity, AvatarRenderState state, float partialTicks, CallbackInfo ci) {
		// Shrimp Charm: the armor is switched off, so it isn't drawn (an elytra isn't armor and stays).
		if (org.roview.randywinterclassic26.power.ViltrumitePower.armorOff(entity)) {
			state.headEquipment = ItemStack.EMPTY;
			state.legsEquipment = ItemStack.EMPTY;
			state.feetEquipment = ItemStack.EMPTY;
			if (!state.chestEquipment.has(net.minecraft.core.component.DataComponents.GLIDER)) {
				state.chestEquipment = ItemStack.EMPTY;
			}
		}
		FabricRenderState data = (FabricRenderState) state;
		ItemStackRenderState charm = data.getData(CharmLayer.CHARM);
		// A Mimic must not give itself away by its chest charm or wings (X-Ray wearers see the truth).
		boolean disguised = entity instanceof Player p && MorphPower.morph(p) != null && !MorphClient.seesThrough(p);
		ItemStack charmStack = entity instanceof Player player && !disguised ? Charm.displayed(player) : ItemStack.EMPTY;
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

		boolean wingsWorn = !disguised && entity instanceof Player player && Charm.isWearing(player, ModItems.ICARUS_CHARM);
		data.setData(IcarusWingsLayer.WINGS, wingsWorn
				? new IcarusWingsLayer.Wings(!entity.onGround() && !entity.isInWater(), IcarusPower.state((Player) entity) != IcarusPower.WHOLE)
				: null);

		data.setData(org.roview.randywinterclassic26.client.render.HatLayer.HAT,
				!disguised && entity instanceof Player hatted && Charm.isWearing(hatted, ModItems.HAT_CHARM) ? Boolean.TRUE : null);

		if (entity instanceof Player player && MorphPower.morph(player) != null && state.nameTag != null) {
			var morph = MorphPower.morph(player);
			state.nameTag = MorphClient.seesThrough(player)
					? Component.literal(player.getName().getString() + " (morphed as ").append(morph.label()).append(")").withStyle(ChatFormatting.RED)
					: morph.player().isPresent() ? Component.literal(morph.name()) : state.nameTag;
		}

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
