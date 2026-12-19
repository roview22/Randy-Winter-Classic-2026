package org.roview.randywinterclassic26.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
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
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;

import org.roview.randywinterclassic26.RandyWinterClassic26;

/** Icarus' Charm: a pair of feather-and-wax wings on the back. Folded on the ground, beating in the air. */
public class IcarusWingsLayer extends RenderLayer<AvatarRenderState, PlayerModel> {
	/** Present only while the player wears the charm. */
	public record Wings(boolean airborne, boolean charred) {
	}

	public static final RenderStateDataKey<Wings> WINGS = RenderStateDataKey.create(() -> "randywinterclassic26:icarus_wings");
	private static final Identifier TEXTURE = RandyWinterClassic26.id("textures/entity/icarus_wings.png");
	/** Model units are pixels / 16. */
	private static final float WIDTH = 22.0F / 16.0F;
	private static final float HEIGHT = 24.0F / 16.0F;

	public IcarusWingsLayer(RenderLayerParent<AvatarRenderState, PlayerModel> renderer) {
		super(renderer);
	}

	@SuppressWarnings("unchecked")
	public static void register() {
		LivingEntityRenderLayerRegistrationCallback.EVENT.register((entityType, renderer, helper, context) -> {
			if (renderer instanceof AvatarRenderer<?> avatarRenderer) {
				helper.register(new IcarusWingsLayer((RenderLayerParent<AvatarRenderState, PlayerModel>) (Object) avatarRenderer));
			}
		});
	}

	@Override
	public void submit(PoseStack poseStack, SubmitNodeCollector submitNodeCollector, int lightCoords, AvatarRenderState state, float yRot, float xRot) {
		Wings wings = ((FabricRenderState) state).getData(WINGS);
		if (wings == null || state.isInvisible) {
			return;
		}
		// How far the wings are swept back: nearly closed on the ground, beating in the air.
		float sweep = wings.airborne() && !wings.charred() ? 30.0F + 28.0F * Mth.sin(state.ageInTicks * 0.3F) : 68.0F;
		int color = wings.charred() ? 0xFF4A362C : 0xFFFFFFFF;
		for (int side = -1; side <= 1; side += 2) {
			poseStack.pushPose();
			this.getParentModel().root().translateAndRotate(poseStack);
			this.getParentModel().body.translateAndRotate(poseStack);
			poseStack.scale(side, 1.0F, 1.0F);
			poseStack.translate(1.0F / 16.0F, -4.0F / 16.0F, 3.2F / 16.0F);
			poseStack.rotateDegrees(Axis.YP, -sweep);
			submitNodeCollector.submitCustomGeometry(poseStack, RenderTypes.entityCutout(TEXTURE), (pose, buffer) -> {
				vertex(buffer, pose, 0.0F, HEIGHT, 0.0F, 1.0F, color, lightCoords);
				vertex(buffer, pose, WIDTH, HEIGHT, 1.0F, 1.0F, color, lightCoords);
				vertex(buffer, pose, WIDTH, 0.0F, 1.0F, 0.0F, color, lightCoords);
				vertex(buffer, pose, 0.0F, 0.0F, 0.0F, 0.0F, color, lightCoords);
			});
			poseStack.popPose();
		}
	}

	private static void vertex(VertexConsumer buffer, PoseStack.Pose pose, float x, float y, float u, float v, int color, int lightCoords) {
		buffer.addVertex(pose, x, y, 0.0F)
				.setColor(color)
				.setUv(u, v)
				.setOverlay(OverlayTexture.NO_OVERLAY)
				.setLight(lightCoords)
				.setNormal(pose, 0.0F, 0.0F, 1.0F);
	}
}
