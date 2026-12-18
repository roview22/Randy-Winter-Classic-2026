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
import net.minecraft.util.LightCoordsUtil;

/** Draws the worn emblem flat on the front of the chest, just outside a chestplate. */
public class EmblemLayer extends RenderLayer<AvatarRenderState, PlayerModel> {
	public static final RenderStateDataKey<ItemStackRenderState> EMBLEM = RenderStateDataKey.create(() -> "randywinterclassic26:emblem");

	/** Model units are pixels / 16. Body box spans y 0..12, z -2..2; a chestplate adds 1 pixel all round. */
	private static final float CHEST_Y = 4.5F / 16.0F;
	private static final float IN_FRONT_OF_ARMOR_Z = -3.3F / 16.0F;
	/** Fixed-context items are 16 pixels wide; the emblem is 6. */
	private static final float SCALE = 6.0F / 16.0F;

	public EmblemLayer(RenderLayerParent<AvatarRenderState, PlayerModel> renderer) {
		super(renderer);
	}

	@SuppressWarnings("unchecked")
	public static void register() {
		LivingEntityRenderLayerRegistrationCallback.EVENT.register((entityType, renderer, helper, context) -> {
			if (renderer instanceof AvatarRenderer<?> avatarRenderer) {
				helper.register(new EmblemLayer((RenderLayerParent<AvatarRenderState, PlayerModel>) (Object) avatarRenderer));
			}
		});
	}

	@Override
	public void submit(PoseStack poseStack, SubmitNodeCollector submitNodeCollector, int lightCoords, AvatarRenderState state, float yRot, float xRot) {
		ItemStackRenderState emblem = ((FabricRenderState) state).getData(EMBLEM);
		if (emblem == null || emblem.isEmpty() || state.isInvisible) {
			return;
		}
		poseStack.pushPose();
		this.getParentModel().root().translateAndRotate(poseStack);
		this.getParentModel().body.translateAndRotate(poseStack);
		poseStack.translate(0.0F, CHEST_Y, IN_FRONT_OF_ARMOR_Z);
		// Model space is Y-down and faces -Z; turn the upright item to face outwards the right way up.
		poseStack.rotateDegrees(Axis.ZP, 180.0F);
		poseStack.scale(SCALE, SCALE, SCALE);
		// Emblems glow: always drawn at full brightness.
		emblem.submit(poseStack, submitNodeCollector, LightCoordsUtil.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, state.outlineColor);
		poseStack.popPose();
	}
}
