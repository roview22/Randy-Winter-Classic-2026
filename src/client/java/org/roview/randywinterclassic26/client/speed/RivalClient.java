package org.roview.randywinterclassic26.client.speed;

import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.player.Input;
import net.minecraft.world.phys.Vec3;
import net.minecraft.util.Mth;

import org.roview.randywinterclassic26.client.CharmKeys;
import org.roview.randywinterclassic26.RandyWinterClassic26;
import org.roview.randywinterclassic26.network.RivalPayload;
import org.roview.randywinterclassic26.power.RivalPower;

/**
 * The Rival's running and keys. Hold Sprint and forward: three gears, straight up walls, over water and lava.
 * H: Flashtime. Hold J: phase through walls. Movement is client-authoritative, so the running lives here.
 */
public final class RivalClient {
	/** Blocks per tick in each gear (18, 38 and 70 blocks a second). */
	public static final double[] GEAR_SPEEDS = {0.9, 1.9, 3.5};
	public static final int SECOND_GEAR_AFTER = 15;
	public static final int THIRD_GEAR_AFTER = 40;
	private static final double RESPONSE = 0.25;
	private static final double CLIMB_SPEED = 1.0;
	private static final double PHASE_SPEED = 0.35;
	private static final double JUMP_SPEED = 0.55;

	private static KeyMapping flashtimeKey;
	private static KeyMapping phaseKey;
	private static boolean phaseHeld;
	private static int runTicks;
	private static double runSpeed;
	private static boolean climbing;

	private RivalClient() {
	}

	public static void init() {
		flashtimeKey = key("key.randywinterclassic26.flashtime", InputConstants.KEY_H);
		phaseKey = key("key.randywinterclassic26.phase", InputConstants.KEY_J);
		ClientTickEvents.END_CLIENT_TICK.register(RivalClient::tick);
		HudElementRegistry.attachElementAfter(VanillaHudElements.BOSS_BAR, RandyWinterClassic26.id("rival"), RivalClient::draw);
	}

	private static KeyMapping key(String name, int code) {
		return KeyMappingHelper.registerKeyMapping(new KeyMapping(name, InputConstants.Type.KEYBOARD, code, CharmKeys.CATEGORY));
	}

	/** 0 when not running, otherwise the gear (1 to 3). */
	public static int gear() {
		return runTicks == 0 ? 0 : runTicks > THIRD_GEAR_AFTER ? 3 : runTicks > SECOND_GEAR_AFTER ? 2 : 1;
	}

	/** Blocks per tick the speedster is running at. */
	public static double runSpeed() {
		return runSpeed;
	}

	private static void tick(Minecraft client) {
		LocalPlayer player = client.player;
		boolean active = player != null && client.gui.screen() == null && RivalPower.wears(player);
		while (flashtimeKey.consumeClick()) {
			if (active) {
				ClientPlayNetworking.send(new RivalPayload(RivalPayload.FLASHTIME));
			}
		}
		boolean held = active && phaseKey.isDown();
		if (held != phaseHeld) {
			phaseHeld = held;
			if (player != null) {
				ClientPlayNetworking.send(new RivalPayload(held ? RivalPayload.PHASE_ON : RivalPayload.PHASE_OFF));
			}
		}
	}

	/** @return true if this replaced vanilla travel. */
	public static boolean travel(LocalPlayer player, Vec3 input) {
		if (!RivalPower.wears(player) || player.isSpectator() || player.isPassenger() || player.getAbilities().flying || player.isFallFlying()) {
			runTicks = 0;
			runSpeed = 0;
			return false;
		}
		float yaw = player.getYRot() * Mth.DEG_TO_RAD;
		Vec3 wish = new Vec3(input.x * Mth.cos(yaw) - input.z * Mth.sin(yaw), 0, input.z * Mth.cos(yaw) + input.x * Mth.sin(yaw));
		Vec3 direction = wish.lengthSqr() > 1.0E-4 ? wish.normalize() : Vec3.ZERO;

		if (RivalPower.isPhasing(player)) {
			// Level, through whatever is ahead: no floor to stand on inside a wall, so no falling either.
			runTicks = 0;
			runSpeed = 0;
			player.noPhysics = true;
			player.setDeltaMovement(direction.scale(PHASE_SPEED));
			player.move(MoverType.SELF, player.getDeltaMovement());
			return true;
		}

		Input keys = player.input.keyPresses;
		// Already at speed and running into shallow water from the side: skim up onto the surface.
		boolean wading = player.isInWater() || player.isInLava();
		BlockPos feet = player.blockPosition();
		boolean surface = wading && runTicks > 0 && !player.level().getFluidState(feet).isEmpty()
				&& player.level().getFluidState(feet.above()).isEmpty();
		boolean running = keys.sprint() && input.z > 0 && (!wading || surface) && !player.isShiftKeyDown();
		Vec3 velocity = player.getDeltaMovement();
		if (!running) {
			if (runTicks > 0) {
				// Stop on a dime.
				player.setDeltaMovement(velocity.x * 0.15, Math.min(velocity.y, 0.2), velocity.z * 0.15);
				runTicks = 0;
				runSpeed = 0;
				climbing = false;
			}
			return false;
		}

		runTicks++;
		runSpeed = Mth.lerp(RESPONSE, runSpeed, GEAR_SPEEDS[gear() - 1]);
		player.setSprinting(true);
		double vertical = (velocity.y - 0.08) * 0.98;
		if (surface) {
			vertical = feet.getY() + 1.001 - player.getY();
		} else if (climbing) {
			vertical = Math.min(runSpeed, CLIMB_SPEED);
		} else if (keys.jump() && player.onGround()) {
			vertical = JUMP_SPEED;
		}
		player.setDeltaMovement(direction.x * runSpeed, vertical, direction.z * runSpeed);
		player.move(MoverType.SELF, player.getDeltaMovement());
		// Running into a wall runs up it.
		boolean wall = player.horizontalCollision && !player.minorHorizontalCollision;
		if (climbing && !wall) {
			vertical = 0.3; // over the top
		}
		climbing = wall;
		player.setDeltaMovement(direction.x * runSpeed, player.verticalCollision ? 0.0 : vertical, direction.z * runSpeed);
		return true;
	}

	/** The gear under the crosshair. */
	private static void draw(GuiGraphicsExtractor graphics) {
		int gear = gear();
		if (gear < 2) {
			return;
		}
		Minecraft client = Minecraft.getInstance();
		Component text = Component.translatable(gear == 2 ? "hud.randywinterclassic26.speed_force" : "hud.randywinterclassic26.light_speed");
		graphics.text(client.font, text, (graphics.guiWidth() - client.font.width(text)) / 2, graphics.guiHeight() / 2 + 14, 0xFFFFC040, true);
	}
}
