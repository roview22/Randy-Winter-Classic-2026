package org.roview.randywinterclassic26.charm;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentSyncPredicate;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.core.UUIDUtil;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.minecraft.world.level.storage.LevelData;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.core.Direction;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.util.datafix.DataFixTypes;
import net.minecraft.world.BossEvent;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

import org.roview.randywinterclassic26.RandyWinterClassic26;
import org.roview.randywinterclassic26.item.ModItems;

/**
 * The one Viltrumite. At first only one player at a time can wear the Shrimp Charm: it can't be taken off, and others
 * within {@link #BAR_RANGE} see a boss bar with their health and the way to them. When that player would die they don't:
 * the charm breaks (ShrimpFall), they lose it and their fragments and are set down on the ground, briefly immune, and from then on the Shrimp Charm and fragments are Pure for
 * everyone else, an ordinary Pure charm that many can wear and dying keeps. An admin can start the first stage again.
 */
public final class ShrimpThrone {
	/** What a player's client needs to know; absent when the rules are off. */
	public static final int FREE = 0;
	public static final int TAKEN = 1;
	public static final int HOLDER = 2;
	public static final int PURE_ERA = 3;
	public static final double BAR_RANGE = 1000.0;
	private static final int BAR_PERIOD = 5;
	private static final String[] ARROWS = {"\u2191", "\u2197", "\u2192", "\u2198", "\u2193", "\u2199", "\u2190", "\u2196"};

	public static final AttachmentType<Integer> STATE = AttachmentRegistry.create(RandyWinterClassic26.id("shrimp_state"),
			builder -> builder.syncWith(ByteBufCodecs.VAR_INT, AttachmentSyncPredicate.targetOnly()));

	public static final int IMMUNE_TICKS = 20 * 30;
	/** Game time until which the fallen Viltrumite can't be hurt. */
	private static final AttachmentType<Long> IMMUNE_UNTIL = AttachmentRegistry.create(RandyWinterClassic26.id("viltrumite_immune_until"),
			builder -> builder.persistent(Codec.LONG).copyOnDeath());

	/** Saved with the world. */
	private static final class Data extends SavedData {
		boolean pureEra;
		@Nullable UUID holder;
		/** Offline players whose charm an admin took off: it comes off when they're back. */
		final List<UUID> released = new ArrayList<>();

		static final Codec<Data> CODEC = RecordCodecBuilder.create(i -> i.group(
				Codec.BOOL.fieldOf("pure_era").forGetter(data -> data.pureEra),
				UUIDUtil.STRING_CODEC.optionalFieldOf("holder").forGetter(data -> Optional.ofNullable(data.holder)),
				UUIDUtil.STRING_CODEC.listOf().fieldOf("released").forGetter(data -> data.released)
		).apply(i, (pureEra, holder, released) -> {
			Data data = new Data();
			data.pureEra = pureEra;
			data.holder = holder.orElse(null);
			data.released.addAll(released);
			return data;
		}));
		static final SavedDataType<Data> TYPE = new SavedDataType<>(
				RandyWinterClassic26.id("shrimp_throne"), Data::new, CODEC, DataFixTypes.SAVED_DATA_COMMAND_STORAGE);
	}

	/** Off in the test server, where many tests wear the Shrimp Charm side by side; the throne's own tests turn it on. */
	private static boolean enforced = true;
	private static @Nullable Data data;
	/** One bar per watcher: each sees a different arrow and distance. */
	private static final Map<UUID, ServerBossEvent> BARS = new HashMap<>();

	private ShrimpThrone() {
	}

	public static void setEnforced(boolean on) {
		enforced = on;
	}

	private static Data data(MinecraftServer server) {
		if (data == null) {
			data = server.getDataStorage().computeIfAbsent(Data.TYPE);
		}
		return data;
	}

	static void init() {
		ShrimpFall.init();
		ServerTickEvents.END_SERVER_TICK.register(ShrimpThrone::tick);
		// After a held Totem of Undying has had its chance: the Viltrumite falls instead of dying.
		ServerLivingEntityEvents.ALLOW_DEATH.register((entity, source, amount) ->
				!(entity instanceof ServerPlayer player && fall(player)));
		ServerLivingEntityEvents.ALLOW_DAMAGE.register((entity, source, amount) -> {
			// Admin /kill still works, and so does the void, or someone immune could fall for ever.
			return !(entity instanceof ServerPlayer player && immune(player))
					|| source.is(DamageTypes.GENERIC_KILL) || source.is(DamageTypes.FELL_OUT_OF_WORLD);
		});
		ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> removeBar(handler.player.getUUID()));
		ServerLifecycleEvents.SERVER_STOPPING.register(server -> {
			removeBars();
			data = null;
		});
	}

	// ---- Rules

	/** Whether someone else holds the only Shrimp Charm that may be worn. */
	static boolean takenFor(Player player) {
		if (player instanceof ServerPlayer serverPlayer) {
			if (!enforced) {
				return false;
			}
			Data saved = data(serverPlayer.level().getServer());
			return !saved.pureEra && saved.holder != null && !saved.holder.equals(player.getUUID());
		}
		return player.getAttachedOrElse(STATE, -1) == TAKEN;
	}

	/** Whether this player is the Viltrumite and so can't take the charm off. */
	public static boolean bound(Player player) {
		if (player instanceof ServerPlayer serverPlayer) {
			return enforced && !data(serverPlayer.level().getServer()).pureEra
					&& player.getUUID().equals(data(serverPlayer.level().getServer()).holder);
		}
		return player.getAttachedOrElse(STATE, -1) == HOLDER;
	}

	/** The Shrimp Charm was just put on. */
	static void claim(ServerPlayer player) {
		if (!enforced) {
			return;
		}
		Data saved = data(player.level().getServer());
		if (!saved.pureEra && saved.holder == null) {
			saved.holder = player.getUUID();
			saved.setDirty();
		}
	}

	public static boolean isPureEra(MinecraftServer server) {
		return data(server).pureEra;
	}

	public static @Nullable UUID holder(MinecraftServer server) {
		return data(server).holder;
	}

	/** Admin: back to a single Viltrumite. Everyone's Shrimp Charm is ordinary again and unworn. */
	public static void reset(MinecraftServer server) {
		Data saved = data(server);
		saved.pureEra = false;
		saved.holder = null;
		saved.released.clear();
		saved.setDirty();
	}

	/** Admin: take the charm off the current Viltrumite (now, or when they're next on), freeing it for another. */
	public static boolean release(MinecraftServer server) {
		Data saved = data(server);
		if (saved.holder == null) {
			return false;
		}
		ServerPlayer player = server.getPlayerList().getPlayer(saved.holder);
		if (player != null) {
			Charm.unequip(player, ModItems.SHRIMP_CHARM);
		} else {
			saved.released.add(saved.holder);
		}
		saved.holder = null;
		saved.setDirty();
		return true;
	}

	// ---- The fall

	/** If this is the Viltrumite of the first stage, breaks the charm instead of letting them die. */
	private static boolean fall(ServerPlayer player) {
		if (!enforced) {
			return false;
		}
		MinecraftServer server = player.level().getServer();
		Data saved = data(server);
		if (saved.pureEra || !player.getUUID().equals(saved.holder)) {
			return false;
		}
		Vec3 where = player.position();
		Charm.forget(player, ModItems.SHRIMP_CHARM);
		player.removeAttached(ShrimpFragments.FRAGMENTS);
		saved.pureEra = true;
		saved.holder = null;
		saved.released.clear();
		saved.setDirty();
		removeBars();
		ShrimpFall.start(player.level(), where);
		player.setHealth(player.getMaxHealth());
		player.clearFire();
		player.setAttached(IMMUNE_UNTIL, player.level().getGameTime() + IMMUNE_TICKS);
		ground(player);
		player.sendOverlayMessage(Component.translatable("gui.randywinterclassic26.viltrumite_immune", IMMUNE_TICKS / 20));
		server.getPlayerList().broadcastSystemMessage(
				Component.translatable("gui.randywinterclassic26.viltrumite_fallen", player.getDisplayName()), false);
		return true;
	}

	/** Whether this player is still protected after falling. */
	public static boolean immune(ServerPlayer player) {
		return player.getAttachedOrElse(IMMUNE_UNTIL, 0L) > player.level().getGameTime();
	}

	/** Sets the player on the first ground below them, or at the world's spawn point when there's only void. */
	private static void ground(ServerPlayer player) {
		ServerLevel level = player.level();
		player.stopRiding();
		player.setDeltaMovement(Vec3.ZERO);
		BlockPos.MutableBlockPos pos = player.blockPosition().mutable();
		for (; pos.getY() >= level.getMinY(); pos.move(Direction.DOWN)) {
			VoxelShape shape = level.getBlockState(pos).getCollisionShape(level, pos);
			// The top of whatever is solid, or the surface of a fluid.
			double top = !shape.isEmpty() ? shape.max(Direction.Axis.Y) : level.getFluidState(pos).isEmpty() ? -1.0 : 1.0;
			if (top >= 0.0 && pos.getY() + top <= player.getY() + 1.0E-4) {
				player.teleportTo(player.getX(), pos.getY() + top, player.getZ());
				player.resetFallDistance();
				return;
			}
		}
		LevelData.RespawnData spawn = level.getRespawnData();
		ServerLevel home = level.getServer().getLevel(spawn.dimension());
		if (home != null) {
			BlockPos at = spawn.pos();
			player.teleportTo(home, at.getX() + 0.5, at.getY(), at.getZ() + 0.5, Set.of(), player.getYRot(), player.getXRot(), true);
		}
		player.resetFallDistance();
	}

	// ---- Each tick

	private static void tick(MinecraftServer server) {
		if (!enforced) {
			removeBars();
			return;
		}
		Data saved = data(server);
		for (ServerPlayer player : server.getPlayerList().getPlayers()) {
			keep(player, saved);
		}
		if (server.getTickCount() % BAR_PERIOD == 0) {
			bars(server, saved);
		}
	}

	/** Makes one player's Shrimp Charm match the stage the server is in. */
	private static void keep(ServerPlayer player, Data saved) {
		UUID id = player.getUUID();
		Item shrimp = ModItems.SHRIMP_CHARM;
		if (saved.pureEra) {
			if (Charm.owns(player, shrimp) && !Charm.isPure(player, shrimp)) {
				Charm.setPure(player, shrimp, true);
			}
		} else {
			if (Charm.isPure(player, shrimp)) {
				Charm.unequip(player, shrimp);
				Charm.setPure(player, shrimp, false);
			}
			if (Charm.isWearing(player, shrimp)) {
				if (saved.released.remove(id) || saved.holder != null && !saved.holder.equals(id)) {
					Charm.unequip(player, shrimp);
					saved.setDirty();
				} else if (saved.holder == null) {
					saved.holder = id;
					saved.setDirty();
				}
			} else if (id.equals(saved.holder) && player.isAlive()) {
				// Taken away by an admin.
				saved.holder = null;
				saved.setDirty();
			}
		}
		int state = saved.pureEra ? PURE_ERA : saved.holder == null ? FREE : saved.holder.equals(id) ? HOLDER : TAKEN;
		if (player.getAttachedOrElse(STATE, -1) != state) {
			player.setAttached(STATE, state);
		}
	}

	// ---- Boss bar

	private static void bars(MinecraftServer server, Data saved) {
		ServerPlayer holder = saved.holder == null ? null : server.getPlayerList().getPlayer(saved.holder);
		if (holder == null || !holder.isAlive()) {
			removeBars();
			return;
		}
		for (ServerPlayer viewer : server.getPlayerList().getPlayers()) {
			if (viewer == holder || viewer.level() != holder.level() || viewer.distanceToSqr(holder) > BAR_RANGE * BAR_RANGE) {
				removeBar(viewer.getUUID());
				continue;
			}
			Component name = barName(viewer, holder);
			ServerBossEvent bar = BARS.computeIfAbsent(viewer.getUUID(),
					id -> new ServerBossEvent(UUID.randomUUID(), name, BossEvent.BossBarColor.PINK, BossEvent.BossBarOverlay.PROGRESS));
			bar.setName(name);
			bar.setProgress(Math.clamp(holder.getHealth() / holder.getMaxHealth(), 0.0F, 1.0F));
			bar.addPlayer(viewer);
		}
	}

	/** "Viltrumite Name ↗ 214 m", the arrow as seen by someone looking where the viewer looks. */
	public static Component barName(ServerPlayer viewer, ServerPlayer holder) {
		return Component.translatable("bossbar.randywinterclassic26.viltrumite", holder.getName(),
				arrow(viewer.position(), viewer.getYRot(), holder.position()), Math.round(viewer.distanceTo(holder)));
	}

	public static String arrow(Vec3 from, float yaw, Vec3 to) {
		// Yaw 0 looks south (+z) and grows clockwise.
		float bearing = (float) (Mth.atan2(-(to.x - from.x), to.z - from.z) * Mth.RAD_TO_DEG);
		return ARROWS[Math.floorMod(Math.round(Mth.wrapDegrees(bearing - yaw) / 45.0F), 8)];
	}

	/** Who currently sees the bar (for tests). */
	public static boolean sees(ServerPlayer viewer) {
		ServerBossEvent bar = BARS.get(viewer.getUUID());
		return bar != null && bar.getPlayers().contains(viewer);
	}

	private static void removeBar(UUID viewer) {
		ServerBossEvent bar = BARS.remove(viewer);
		if (bar != null) {
			bar.removeAllPlayers();
		}
	}

	private static void removeBars() {
		List.copyOf(BARS.keySet()).forEach(ShrimpThrone::removeBar);
	}
}
