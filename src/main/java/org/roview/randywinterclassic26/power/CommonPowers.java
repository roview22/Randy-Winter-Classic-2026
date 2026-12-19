package org.roview.randywinterclassic26.power;

import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;

import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LightBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

import org.roview.randywinterclassic26.emblem.Emblem;
import org.roview.randywinterclassic26.item.ModItems;
import org.roview.randywinterclassic26.network.HomePayload;

/**
 * Common (1-notch) totems with behaviour beyond plain stats. Feather and Gill are pure attributes (ModItems).
 * Hooks: ProjectileWeaponItemMixin (Quiver), FishingRodItemMixin (Angler), VillagerMixin (Trader),
 * PlayerCommonTotemsMixin (Hearth, Sprinter, Wisdom). Homeward's on-screen pointer is HomewardHud (client).
 */
public final class CommonPowers {
	/** Quiver Totem: chance a shot doesn't use up an arrow. */
	public static final float QUIVER_SAVE_CHANCE = 0.25F;
	/** Angler Totem: Lure II, in hook wait-time ticks (Lure removes 5 seconds per level). */
	public static final int ANGLER_LURE_TICKS = 2 * 5 * 20;
	/** Trader Totem: villager price cut. */
	public static final double TRADER_DISCOUNT = 0.10;
	/** Hearth Totem: hunger drain multiplier. */
	public static final float HEARTH_EXHAUSTION = 0.7F;
	/** Sprinter Totem: hunger drain multiplier while sprinting. */
	public static final float SPRINTER_EXHAUSTION = 0.5F;
	/** Wisdom Totem: XP multiplier. */
	public static final float WISDOM_XP = 1.25F;

	private static final double MAGNET_RANGE = 6.0;
	private static final double MAGNET_PULL = 0.3;
	private static final int NIGHT_VISION_TICKS = 400;
	private static final int LANTERN_LIGHT = 14;

	/** Light block each Lantern Totem wearer has placed, so it can be removed when they move. */
	private static final Map<ServerPlayer, GlobalPos> LIGHTS = new HashMap<>();

	private CommonPowers() {
	}

	public static void init() {
		PayloadTypeRegistry.clientboundPlay().register(HomePayload.TYPE, HomePayload.CODEC);
		ServerTickEvents.END_SERVER_TICK.register(CommonPowers::tick);
		ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> removeLight(server, handler.player));
		ServerLifecycleEvents.SERVER_STOPPING.register(server -> {
			for (ServerPlayer player : LIGHTS.keySet().toArray(ServerPlayer[]::new)) {
				removeLight(server, player);
			}
		});
	}

	public static boolean wears(Player player, net.minecraft.world.item.Item totem) {
		return Emblem.isWearing(player, totem);
	}

	private static void tick(MinecraftServer server) {
		// Lights left by players who died, left the world or were replaced on respawn.
		for (Iterator<ServerPlayer> it = LIGHTS.keySet().iterator(); it.hasNext(); ) {
			ServerPlayer player = it.next();
			if (player.isRemoved() || !player.isAlive()) {
				clearLightBlock(server, LIGHTS.get(player));
				it.remove();
			}
		}
		for (ServerPlayer player : server.getPlayerList().getPlayers()) {
			if (player.isSpectator() || !player.isAlive()) {
				removeLight(server, player);
				continue;
			}
			if (wears(player, ModItems.MAGNET_TOTEM)) {
				magnet(player);
			}
			nightVision(player);
			lantern(server, player);
			if (player.tickCount % 20 == 0 && wears(player, ModItems.HOMEWARD_TOTEM)) {
				ServerPlayNetworking.send(player, new HomePayload(home(server, player)));
			}
		}
	}

	// ---- Magnet

	private static void magnet(ServerPlayer player) {
		ServerLevel level = player.level();
		Vec3 target = player.position().add(0, player.getBbHeight() * 0.5, 0);
		for (Entity entity : level.getEntities(player, player.getBoundingBox().inflate(MAGNET_RANGE),
				e -> (e instanceof ItemEntity item && !item.hasPickUpDelay()) || e instanceof ExperienceOrb)) {
			Vec3 toPlayer = target.subtract(entity.position());
			if (toPlayer.lengthSqr() > MAGNET_RANGE * MAGNET_RANGE || toPlayer.lengthSqr() < 0.25) {
				continue;
			}
			entity.setDeltaMovement(toPlayer.normalize().scale(MAGNET_PULL));
			entity.syncVelocity = true;
		}
	}

	// ---- Night Eye: a hidden, ambient Night Vision we can tell apart from a potion's

	private static void nightVision(ServerPlayer player) {
		MobEffectInstance current = player.getEffect(MobEffects.NIGHT_VISION);
		boolean ours = current != null && current.isAmbient() && !current.isVisible() && !current.showIcon();
		if (wears(player, ModItems.NIGHT_EYE_TOTEM)) {
			// Refresh well above 200 ticks, where vanilla starts flickering the screen.
			if (current == null || (ours && current.getDuration() < NIGHT_VISION_TICKS - 100)) {
				player.addEffect(new MobEffectInstance(MobEffects.NIGHT_VISION, NIGHT_VISION_TICKS, 0, true, false, false));
			}
		} else if (ours) {
			player.removeEffect(MobEffects.NIGHT_VISION);
		}
	}

	// ---- Lantern: an invisible light block that follows the wearer's head

	private static void lantern(MinecraftServer server, ServerPlayer player) {
		GlobalPos current = LIGHTS.get(player);
		if (!wears(player, ModItems.LANTERN_TOTEM)) {
			if (current != null) {
				removeLight(server, player);
			}
			return;
		}
		ServerLevel level = player.level();
		BlockPos head = BlockPos.containing(player.getEyePosition());
		BlockPos feet = player.blockPosition();
		GlobalPos wanted = null;
		for (BlockPos pos : new BlockPos[] {head, feet}) {
			GlobalPos candidate = GlobalPos.of(level.dimension(), pos);
			if (candidate.equals(current) || canHoldLight(level.getBlockState(pos))) {
				wanted = candidate;
				break;
			}
		}
		if (wanted == null || wanted.equals(current)) {
			return;
		}
		removeLight(server, player);
		BlockState there = level.getBlockState(wanted.pos());
		boolean water = there.getFluidState().is(FluidTags.WATER);
		level.setBlock(wanted.pos(), Blocks.LIGHT.defaultBlockState().setValue(LightBlock.LEVEL, LANTERN_LIGHT).setValue(LightBlock.WATERLOGGED, water), 3);
		LIGHTS.put(player, wanted);
	}

	private static boolean canHoldLight(BlockState state) {
		return state.isAir() || (state.is(Blocks.WATER) && state.getFluidState().isSource());
	}

	private static void removeLight(MinecraftServer server, ServerPlayer player) {
		clearLightBlock(server, LIGHTS.remove(player));
	}

	private static void clearLightBlock(MinecraftServer server, GlobalPos light) {
		if (light == null) {
			return;
		}
		ServerLevel level = server.getLevel(light.dimension());
		if (level == null || !level.isLoaded(light.pos())) {
			return;
		}
		BlockState state = level.getBlockState(light.pos());
		if (state.is(Blocks.LIGHT)) {
			level.setBlock(light.pos(), state.getValue(LightBlock.WATERLOGGED) ? Blocks.WATER.defaultBlockState() : Blocks.AIR.defaultBlockState(), 3);
		}
	}

	// ---- Homeward

	private static GlobalPos home(MinecraftServer server, ServerPlayer player) {
		ServerPlayer.RespawnConfig respawn = player.getRespawnConfig();
		return respawn != null ? respawn.respawnData().globalPos() : server.overworld().getRespawnData().globalPos();
	}
}
