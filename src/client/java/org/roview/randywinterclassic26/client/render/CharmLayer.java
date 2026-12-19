package org.roview.randywinterclassic26.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.fabricmc.fabric.api.client.rendering.v1.FabricRenderState;
import net.fabricmc.fabric.api.client.rendering.v1.LivingEntityRenderLayerRegistrationCallback;
import net.fabricmc.fabric.api.client.rendering.v1.RenderStateDataKey;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.player.AvatarRenderer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.component.DataComponents;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.equipment.Equippable;

/** Draws the worn charm flat on the front of the chest: on the chestplate if there is one, else on the shirt. */
public class CharmLayer extends RenderLayer<AvatarRenderState, PlayerModel> {
	public static final RenderStateDataKey<ItemStackRenderState> CHARM = RenderStateDataKey.create(() -> "randywinterclassic26:charm");

	/** Model units are pixels / 16. Body box spans y 0..12, z -2..2; the jacket adds 1/4 pixel, a chestplate 1. */
	private static final float CHEST_Y = 4.5F / 16.0F;
	private static final float IN_FRONT_OF_ARMOR_Z = -3.3F / 16.0F;
	private static final float ON_SHIRT_Z = -2.5F / 16.0F;
	/** Fixed-context items are 16 pixels wide; the charm is 6. */
	private static final float SCALE = 6.0F / 16.0F;

	public CharmLayer(RenderLayerParent<AvatarRenderState, PlayerModel> renderer) {
		super(renderer);
	}

	@SuppressWarnings("unchecked")
	public static void register() {
		LivingEntityRenderLayerRegistrationCallback.EVENT.register((entityType, renderer, helper, context) -> {
			if (renderer instanceof AvatarRenderer<?> avatarRenderer) {
				helper.register(new CharmLayer((RenderLayerParent<AvatarRenderState, PlayerModel>) (Object) avatarRenderer));
			}
		});
	}

	/** An elytra takes the chest slot but covers nothing in front. */
	private static boolean wearsChestArmor(ItemStack chest) {
		Equippable equippable = chest.get(DataComponents.EQUIPPABLE);
		return equippable != null && equippable.assetId().isPresent() && !chest.has(DataComponents.GLIDER);
	}

	@Override
	public void submit(PoseStack poseStack, SubmitNodeCollector submitNodeCollector, int lightCoords, AvatarRenderState state, float yRot, float xRot) {
		ItemStackRenderState charm = ((FabricRenderState) state).getData(CHARM);
		if (charm == null || charm.isEmpty() || state.isInvisible) {
			return;
		}
		poseStack.pushPose();
		this.getParentModel().root().translateAndRotate(poseStack);
		this.getParentModel().body.translateAndRotate(poseStack);
		poseStack.translate(0.0F, CHEST_Y, wearsChestArmor(state.chestEquipment) ? IN_FRONT_OF_ARMOR_Z : ON_SHIRT_Z);
		// Model space is Y-down and faces -Z; turn the upright item to face outwards the right way up.
		poseStack.rotateDegrees(Axis.ZP, 180.0F);
		poseStack.scale(SCALE, SCALE, SCALE);
		// Charms glow: always drawn at full brightness.
		charm.submit(poseStack, submitNodeCollector, LightCoordsUtil.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, state.outlineColor);
		poseStack.popPose();
	}
}
