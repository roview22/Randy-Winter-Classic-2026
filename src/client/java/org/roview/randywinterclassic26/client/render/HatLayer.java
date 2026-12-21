package org.roview.randywinterclassic26.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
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

import org.roview.randywinterclassic26.RandyWinterClassic26;

/** Hat Charm: a black top hat with a red band, drawn on the head of whoever wears the charm. */
public class HatLayer extends RenderLayer<AvatarRenderState, PlayerModel> {
	/** Set (to true) only while the player wears the charm. */
	public static final RenderStateDataKey<Boolean> HAT = RenderStateDataKey.create(() -> "randywinterclassic26:hat");
	private static final Identifier TEXTURE = RandyWinterClassic26.id("textures/entity/top_hat.png");
	/** The texture is black on its left half and red on its right. */
	private static final float BLACK_U = 0.25F;
	private static final float RED_U = 0.75F;

	public HatLayer(RenderLayerParent<AvatarRenderState, PlayerModel> renderer) {
		super(renderer);
	}

	@SuppressWarnings("unchecked")
	public static void register() {
		LivingEntityRenderLayerRegistrationCallback.EVENT.register((entityType, renderer, helper, context) -> {
			if (renderer instanceof AvatarRenderer<?> avatarRenderer) {
				helper.register(new HatLayer((RenderLayerParent<AvatarRenderState, PlayerModel>) (Object) avatarRenderer));
			}
		});
	}

	@Override
	public void submit(PoseStack poseStack, SubmitNodeCollector submitNodeCollector, int lightCoords, AvatarRenderState state, float yRot, float xRot) {
		if (((FabricRenderState) state).getData(HAT) == null || state.isInvisible) {
			return;
		}
		poseStack.pushPose();
		this.getParentModel().head.translateAndRotate(poseStack);
		// Model space is in pixels / 16 with y pointing down; the top of the head is at y = -8. A helmet sits a little higher.
		float lift = state.headEquipment.isEmpty() ? 0.0F : -1.0F;
		submitNodeCollector.submitCustomGeometry(poseStack, RenderTypes.entityCutout(TEXTURE), (pose, buffer) -> {
			box(buffer, pose, -5, -9 + lift, -5, 5, -8 + lift, 5, BLACK_U, lightCoords);       // brim
			box(buffer, pose, -3, -12 + lift, -3, 3, -9 + lift, 3, RED_U, lightCoords);        // band
			box(buffer, pose, -3, -17 + lift, -3, 3, -12 + lift, 3, BLACK_U, lightCoords);     // crown
		});
		poseStack.popPose();
	}

	/** A box between two corners given in pixels, all six faces in one flat colour of the texture. */
	private static void box(VertexConsumer b, PoseStack.Pose pose, float x0, float y0, float z0, float x1, float y1, float z1, float u, int light) {
		x0 /= 16; y0 /= 16; z0 /= 16; x1 /= 16; y1 /= 16; z1 /= 16;
		face(b, pose, u, light, 0, 0, -1, x0, y0, z0, x1, y0, z0, x1, y1, z0, x0, y1, z0);
		face(b, pose, u, light, 0, 0, 1, x1, y0, z1, x0, y0, z1, x0, y1, z1, x1, y1, z1);
		face(b, pose, u, light, -1, 0, 0, x0, y0, z1, x0, y0, z0, x0, y1, z0, x0, y1, z1);
		face(b, pose, u, light, 1, 0, 0, x1, y0, z0, x1, y0, z1, x1, y1, z1, x1, y1, z0);
		face(b, pose, u, light, 0, -1, 0, x0, y0, z1, x1, y0, z1, x1, y0, z0, x0, y0, z0);
		face(b, pose, u, light, 0, 1, 0, x0, y1, z0, x1, y1, z0, x1, y1, z1, x0, y1, z1);
	}

	private static void face(VertexConsumer b, PoseStack.Pose pose, float u, int light, float nx, float ny, float nz, float... p) {
		for (int i = 0; i < 4; i++) {
			b.addVertex(pose, p[i * 3], p[i * 3 + 1], p[i * 3 + 2])
					.setColor(0xFFFFFFFF)
					.setUv(u, 0.5F)
					.setOverlay(OverlayTexture.NO_OVERLAY)
					.setLight(light)
					.setNormal(pose, nx, ny, nz);
		}
	}
}
