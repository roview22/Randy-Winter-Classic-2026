package org.roview.randywinterclassic26.client.render;

import java.util.ArrayList;
import java.util.List;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderEvents;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelSubmitContext;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.blockentity.BeaconRenderer;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.util.ARGB;
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import org.roview.randywinterclassic26.charm.ShrimpFall;
import org.roview.randywinterclassic26.network.FallShowPayload;

/**
 * The light of the Viltrumite's fall, drawn as vanilla draws it: the Ender Dragon's death rays (bright at the heart,
 * fading to nothing at their wide ends) and a beacon beam. The charm and fragments are the server's (ShrimpFall).
 */
public final class FallShowRenderer {
	private static final int PINK = 0xFF5FC8;
	private static final int WHITE = 0xFFFFFF;
	private static final int GREY = 0x9A9A9A;
	private static final int RAYS = 90;
	private static final float HALF_SQRT_3 = (float) (Math.sqrt(3.0) / 2.0);

	private static final class Show {
		final ClientLevel level;
		final Vec3 at;
		int age;

		Show(ClientLevel level, Vec3 at) {
			this.level = level;
			this.at = at;
		}
	}

	private static final List<Show> SHOWS = new ArrayList<>();

	private FallShowRenderer() {
	}

	public static void init() {
		ClientPlayNetworking.registerGlobalReceiver(FallShowPayload.TYPE, (payload, context) -> {
			if (!payload.running()) {
				SHOWS.clear();
			} else if (context.client().level != null) {
				SHOWS.add(new Show(context.client().level, payload.at()));
			}
		});
		ClientTickEvents.END_CLIENT_TICK.register(client -> {
			if (!client.isPaused()) {
				SHOWS.removeIf(show -> show.level != client.level || ++show.age >= ShrimpFall.END);
			}
		});
		LevelRenderEvents.COLLECT_SUBMITS.register(FallShowRenderer::draw);
	}

	private static void draw(LevelSubmitContext context) {
		float partial = Minecraft.getInstance().getDeltaTracker().getGameTimeDeltaPartialTick(false);
		Vec3 camera = context.levelState().cameraRenderState.pos;
		for (Show show : SHOWS) {
			float age = show.age + partial;
			if (age < ShrimpFall.RAYS_AT || age >= ShrimpFall.DROP_AT) {
				continue;
			}
			float height = ShrimpFall.heart(age);
			Vec3 heart = show.at.add(0.0, 2.0 + height, 0.0);
			beam(context, show, camera, heart, age);
			if (age < ShrimpFall.SCATTER_AT + 30) {
				rays(context, heart.subtract(camera), age);
			}
		}
	}

	/** From the bottom of the world: up to the charm while it holds, and on into the sky once it has broken. */
	private static void beam(LevelSubmitContext context, Show show, Vec3 camera, Vec3 heart, float age) {
		int bottom = show.level.getMinY();
		double top = age < ShrimpFall.BREAK_AT ? heart.y - 6.0 : bottom + 2048.0;
		// Swells as it starts and thins away at the end.
		float width = Math.min(1.0F, (age - ShrimpFall.RAYS_AT) / 40.0F) * Math.min(1.0F, (ShrimpFall.DROP_AT - age) / 40.0F);
		PoseStack pose = context.poseStack();
		pose.pushPose();
		// The beacon's beam is drawn from the middle of a block, so step back half a block.
		pose.translate(show.at.x - 0.5 - camera.x, bottom - camera.y, show.at.z - 0.5 - camera.z);
		BeaconRenderer.submitBeaconBeam(pose, context.submitNodeCollector(), BeaconRenderer.BEAM_LOCATION, 1.0F, age, 0,
				(int) Math.max(1.0, top - bottom), 0xFF000000 | colour(age), 1.1F * width, 2.2F * width);
		pose.popPose();
	}

	/** A few rays at first, then more, longer and turning faster, until the break; afterwards they die away. */
	private static void rays(LevelSubmitContext context, Vec3 from, float age) {
		float wild = Math.clamp((age - ShrimpFall.RAYS_AT) / (float) (ShrimpFall.BREAK_AT - ShrimpFall.RAYS_AT), 0.0F, 1.0F);
		float fade = 1.0F - Math.clamp((age - ShrimpFall.BREAK_AT) / (float) (ShrimpFall.SCATTER_AT + 30 - ShrimpFall.BREAK_AT), 0.0F, 1.0F);
		int count = 5 + (int) (wild * wild * (RAYS - 5));
		int inner = ARGB.color((int) (255 * fade), WHITE);
		int outer = ARGB.color(0, colour(age));
		float turned = wild * wild * 2.5F + age * 0.004F;
		PoseStack poseStack = context.poseStack();
		poseStack.pushPose();
		poseStack.translate(from.x, from.y, from.z);
		context.submitNodeCollector().submitCustomGeometry(poseStack, RenderTypes.dragonRays(), (pose, buffer) -> {
			// The same seed every frame, so each ray keeps its place.
			RandomSource random = RandomSource.createThreadLocalInstance(432L);
			Quaternionf rotation = new Quaternionf();
			Vector3f centre = new Vector3f();
			Vector3f left = new Vector3f();
			Vector3f right = new Vector3f();
			Vector3f back = new Vector3f();
			for (int i = 0; i < count; i++) {
				rotation.rotationXYZ(random.nextFloat() * 6.2832F, random.nextFloat() * 6.2832F, random.nextFloat() * 6.2832F)
						.rotateXYZ(0.0F, 0.0F, i % 2 == 0 ? turned : -turned);
				float length = 14.0F + random.nextFloat() * 20.0F + wild * 45.0F;
				float width = 1.0F + random.nextFloat() * 2.0F + wild * 4.0F;
				rotation.transform(left.set(-HALF_SQRT_3 * width, length, -0.5F * width));
				rotation.transform(right.set(HALF_SQRT_3 * width, length, -0.5F * width));
				rotation.transform(back.set(0.0F, length, width));
				triangle(pose, buffer, centre, left, right, inner, outer);
				triangle(pose, buffer, centre, right, back, inner, outer);
				triangle(pose, buffer, centre, back, left, inner, outer);
			}
		});
		poseStack.popPose();
	}

	private static void triangle(PoseStack.Pose pose, VertexConsumer buffer, Vector3f centre, Vector3f a, Vector3f b, int inner, int outer) {
		buffer.addVertex(pose, centre).setColor(inner);
		buffer.addVertex(pose, a).setColor(outer);
		buffer.addVertex(pose, b).setColor(outer);
	}

	/** Pink, then white, then grey, along with the fragments. */
	private static int colour(float age) {
		if (age < ShrimpFall.BREAK_AT + 50) {
			return PINK;
		}
		return age < ShrimpFall.WHITE_AT
				? ARGB.srgbLerp((age - ShrimpFall.BREAK_AT - 50) / (ShrimpFall.WHITE_AT - ShrimpFall.BREAK_AT - 50), 0xFF000000 | PINK, 0xFF000000 | WHITE) & 0xFFFFFF
				: ARGB.srgbLerp(Math.min(1.0F, (age - ShrimpFall.WHITE_AT) / (ShrimpFall.PURE_AT - ShrimpFall.WHITE_AT)), 0xFF000000 | WHITE, 0xFF000000 | GREY) & 0xFFFFFF;
	}
}
