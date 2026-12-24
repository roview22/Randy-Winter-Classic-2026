package org.roview.randywinterclassic26.client.beam;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.Map;
import java.util.Set;

import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.particles.ColorParticleOption;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

import org.roview.randywinterclassic26.client.CharmKeys;
import org.roview.randywinterclassic26.charm.Charm;
import org.roview.randywinterclassic26.item.ModItems;
import org.roview.randywinterclassic26.network.BeamPayload;
import org.roview.randywinterclassic26.network.FireBeamPayload;
import org.roview.randywinterclassic26.power.HeartbeamPower;

/** Heartbeam key (V) and the beam visuals: red particles drawn locally from each beaming player's chest. */
public final class HeartbeamClient {
	private static final DustParticleOptions CORE = new DustParticleOptions(0xFF1A1A, 2.0F);
	private static final DustParticleOptions GLOW = new DustParticleOptions(0xFF7070, 1.0F);
	private static final double STEP = 0.35;
	/**
	 * Seen from your own eyes the chest is right under the camera: particles there fill the screen.
	 * In first person, your own beam starts this far out and the charge gathers this far ahead.
	 */
	private static final double FIRST_PERSON_GAP = 3.0;

	/** Ticks since each beaming entity started. */
	private static final Map<Integer, Integer> BEAMS = new HashMap<>();
	/** Beaming entities whose beam destroys blocks. */
	private static final Set<Integer> DESTROYING = new HashSet<>();
	private static KeyMapping fireKey;

	private HeartbeamClient() {
	}

	public static void init() {
		fireKey = CharmKeys.shared(ModItems.HEARTBEAM_CHARM, KeyMappingHelper.registerKeyMapping(new KeyMapping("key.randywinterclassic26.heartbeam",
				InputConstants.Type.KEYBOARD, InputConstants.KEY_V, CharmKeys.CATEGORY)));
		ClientPlayNetworking.registerGlobalReceiver(BeamPayload.TYPE, (payload, context) -> {
			BEAMS.put(payload.entityId(), 0);
			if (payload.destroys()) {
				DESTROYING.add(payload.entityId());
			} else {
				DESTROYING.remove(payload.entityId());
			}
		});
		ClientTickEvents.END_CLIENT_TICK.register(HeartbeamClient::tick);
	}

	/** The wind-up: sparks streaming in, a ring closing around the aim, and an orb that swells until it fires. */
	private static void charge(ClientLevel level, Vec3 centre, Vec3 look, float along) {
		RandomSource random = level.getRandom();
		for (int i = 0; i < 4 + (int) (along * 12); i++) {
			Vec3 offset = new Vec3(random.nextGaussian(), random.nextGaussian(), random.nextGaussian()).normalize().scale(1.6 - along);
			level.addParticle(GLOW, centre.x + offset.x, centre.y + offset.y, centre.z + offset.z, -offset.x * 0.15, -offset.y * 0.15, -offset.z * 0.15);
		}
		Vec3 side = look.cross(Math.abs(look.y) > 0.99 ? new Vec3(1, 0, 0) : new Vec3(0, 1, 0)).normalize();
		Vec3 up = side.cross(look);
		double ring = 1.4 * (1.0F - along) + 0.15;
		for (int i = 0; i < 16; i++) {
			double angle = i * Math.PI / 8 + along * 6;
			Vec3 point = centre.add(side.scale(Math.cos(angle) * ring)).add(up.scale(Math.sin(angle) * ring));
			level.addParticle(GLOW, point.x, point.y, point.z, 0, 0, 0);
		}
		for (int i = 0; i < 2 + (int) (along * 14); i++) {
			double radius = 0.05 + along * 0.3;
			level.addParticle(CORE, centre.x + random.nextGaussian() * radius * 0.5, centre.y + random.nextGaussian() * radius * 0.5,
					centre.z + random.nextGaussian() * radius * 0.5, 0, 0, 0);
		}
	}

	private static void tick(Minecraft client) {
		while (fireKey.consumeClick()) {
			if (client.player != null && client.gui.screen() == null && Charm.isWearing(client.player, ModItems.HEARTBEAM_CHARM)
					&& !CharmKeys.takenByShrimp(client.player, fireKey)) {
				ClientPlayNetworking.send(FireBeamPayload.INSTANCE);
			}
		}
		ClientLevel level = client.level;
		if (level == null || client.isPaused()) {
			if (level == null) {
				BEAMS.clear();
			}
			return;
		}
		RandomSource random = level.getRandom();
		Iterator<Map.Entry<Integer, Integer>> it = BEAMS.entrySet().iterator();
		while (it.hasNext()) {
			Map.Entry<Integer, Integer> beam = it.next();
			int ticks = beam.getValue();
			Entity entity = level.getEntity(beam.getKey());
			if (!(entity instanceof Player player) || ticks >= HeartbeamPower.CHARGE_TICKS + HeartbeamPower.FIRE_TICKS) {
				it.remove();
				continue;
			}
			beam.setValue(ticks + 1);
			Vec3 from = HeartbeamPower.origin(player, 1.0F);
			boolean ownView = player == client.getCameraEntity() && client.options.getCameraType().isFirstPerson();
			if (ticks < HeartbeamPower.CHARGE_TICKS) {
				// In your own first-person view it gathers at a point ahead of you, not against the camera.
				charge(level, ownView ? from.add(player.getViewVector(1.0F).scale(FIRST_PERSON_GAP)) : from,
						player.getViewVector(1.0F), ticks / (float) HeartbeamPower.CHARGE_TICKS);
				continue;
			}
			Vec3 to = HeartbeamPower.end(player, from, 1.0F, DESTROYING.contains(beam.getKey()));
			Vec3 delta = to.subtract(from);
			double length = delta.length();
			Vec3 step = delta.normalize().scale(STEP);
			double start = ownView ? FIRST_PERSON_GAP : 0.0;
			Vec3 point = from;
			for (double d = 0; d < length; d += STEP, point = point.add(step)) {
				if (d < start) {
					continue;
				}
				level.addParticle(CORE, true, false, point.x, point.y, point.z, 0, 0, 0);
				if (random.nextInt(3) == 0) {
					level.addParticle(GLOW, true, false, point.x + random.nextGaussian() * 0.2, point.y + random.nextGaussian() * 0.2,
							point.z + random.nextGaussian() * 0.2, 0, 0, 0);
				}
			}
			// Impact flare.
			level.addParticle(ColorParticleOption.create(ParticleTypes.FLASH, 0xFFFF3030), true, false, to.x, to.y, to.z, 0, 0, 0);
			for (int i = 0; i < 3; i++) {
				level.addParticle(ParticleTypes.SMOKE, to.x, to.y, to.z, random.nextGaussian() * 0.05, 0.05, random.nextGaussian() * 0.05);
			}
		}
	}
}
