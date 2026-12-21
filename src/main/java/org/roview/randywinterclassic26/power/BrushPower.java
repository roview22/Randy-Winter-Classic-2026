package org.roview.randywinterclassic26.power;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.phys.Vec3;

import org.roview.randywinterclassic26.charm.Charm;
import org.roview.randywinterclassic26.item.ModItems;
import org.roview.randywinterclassic26.network.BrushPayload;

/**
 * Toothbrush Charm: hold the key for three seconds to brush your teeth. Finishing removes every active potion effect
 * (good ones too), then the charm needs 30 seconds. Letting go, taking the charm off or dying stops it, with no
 * cooldown. Effects the charms themselves give are put back on the next tick, as they always are.
 */
public final class BrushPower {
	public static final int BRUSH_TICKS = 60;
	public static final int COOLDOWN_TICKS = 600;
	private static final Map<UUID, Integer> BRUSHING = new HashMap<>();

	private BrushPower() {
	}

	/** Ticks brushed so far, or 0. */
	public static int progress(ServerPlayer player) {
		return BRUSHING.getOrDefault(player.getUUID(), 0);
	}

	public static void init() {
		PayloadTypeRegistry.serverboundPlay().register(BrushPayload.TYPE, BrushPayload.CODEC);
		ServerPlayNetworking.registerGlobalReceiver(BrushPayload.TYPE, (payload, context) -> hold(context.player(), payload.holding()));
		ServerTickEvents.END_SERVER_TICK.register(BrushPower::tick);
		ServerPlayerEvents.LEAVE.register(player -> BRUSHING.remove(player.getUUID()));
		ServerLivingEntityEvents.AFTER_DEATH.register((entity, source) -> BRUSHING.remove(entity.getUUID()));
		ServerLifecycleEvents.SERVER_STOPPING.register(server -> BRUSHING.clear());
	}

	/** The key went down or up. */
	public static void hold(ServerPlayer player, boolean holding) {
		if (!holding) {
			BRUSHING.remove(player.getUUID());
		} else if (!BRUSHING.containsKey(player.getUUID()) && canBrush(player)) {
			BRUSHING.put(player.getUUID(), 0);
		}
	}

	private static boolean canBrush(ServerPlayer player) {
		return Charm.isWearing(player, ModItems.TOOTHBRUSH_CHARM) && player.isAlive() && !player.isSpectator()
				&& Cooldowns.remainingTicks(player, Cooldowns.TOOTHBRUSH) == 0;
	}

	private static void tick(MinecraftServer server) {
		for (Map.Entry<UUID, Integer> entry : new HashMap<>(BRUSHING).entrySet()) {
			ServerPlayer player = server.getPlayerList().getPlayer(entry.getKey());
			if (player == null || !canBrush(player)) {
				BRUSHING.remove(entry.getKey());
				continue;
			}
			int done = entry.getValue() + 1;
			BRUSHING.put(entry.getKey(), done);
			var level = player.level();
			if (done % 5 == 0) {
				level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.BRUSH_GENERIC, SoundSource.PLAYERS, 0.7F, 1.4F);
				Vec3 mouth = player.getEyePosition().add(player.getViewVector(1.0F).scale(0.35)).add(0.0, -0.15, 0.0);
				level.sendParticles(ParticleTypes.BUBBLE_POP, mouth.x, mouth.y, mouth.z, 3, 0.08, 0.05, 0.08, 0.01);
			}
			if (done % 10 == 0 && done < BRUSH_TICKS) {
				player.sendOverlayMessage(Component.translatable("gui.randywinterclassic26.brushing", done * 100 / BRUSH_TICKS));
			}
			if (done >= BRUSH_TICKS) {
				BRUSHING.remove(entry.getKey());
				player.removeAllEffects();
				level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.BRUSH_SAND_COMPLETED, SoundSource.PLAYERS, 1.0F, 1.3F);
				level.sendParticles(ParticleTypes.HAPPY_VILLAGER, player.getX(), player.getY() + 1.0, player.getZ(), 12, 0.4, 0.6, 0.4, 0.0);
				player.sendOverlayMessage(Component.translatable("gui.randywinterclassic26.brushed"));
				Cooldowns.start(player, ModItems.TOOTHBRUSH_CHARM, Cooldowns.TOOTHBRUSH, COOLDOWN_TICKS);
			}
		}
	}
}
