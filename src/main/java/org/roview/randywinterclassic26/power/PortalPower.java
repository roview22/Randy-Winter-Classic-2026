package org.roview.randywinterclassic26.power;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.portal.TeleportTransition;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

import org.roview.randywinterclassic26.charm.Charm;
import org.roview.randywinterclassic26.item.ModItems;
import org.roview.randywinterclassic26.network.PortalPayload;

/**
 * Portal Charm: two keys put a blue and an orange portal on the blocks you look at, and anything that walks (or
 * falls, or flies) into one comes out of the other, in any dimension, with its speed turned to match. Everyone and
 * everything can use them. A player owns at most one of each colour: a new one replaces the old, and they are
 * saved with the world, so they stay through relogs, deaths and restarts and work while the owner is offline; a new
 * portal of the same colour, a broken wall, or the owner taking the charm off removes them. Portals are drawn with particles (no blocks or
 * entities are placed). A portal is one block wide and two high on a wall, one block on a floor or ceiling.
 */
public final class PortalPower {
	public static final double REACH = 96.0;
	public static final int BLUE = 0;
	public static final int ORANGE = 1;
	private static final int[] COLOURS = {0x2A8CFF, 0xFF8A1F};
	/** How close to the wall (centre to surface) before something goes in. */
	private static final double ENTRY_DEPTH = 0.5;
	/** Least speed away from the exit portal, so nothing sticks to it. */
	public static final double MIN_EXIT_SPEED = 0.3;
	/** A traveller can't use a portal again for this long. */
	public static final int REENTRY_TICKS = 10;
	private static final int PARTICLE_PERIOD = 5;
	private static final String PROP_TAG = "randywinterclassic26_prop";

	/** A portal: the wall it is on is {@code first.relative(face.getOpposite())}; {@code first} is its lowest open cell. */
	public record Portal(ResourceKey<Level> dimension, BlockPos first, Direction face, int height) {
		public static final Codec<Portal> CODEC = RecordCodecBuilder.create(i -> i.group(
				Level.RESOURCE_KEY_CODEC.fieldOf("dimension").forGetter(Portal::dimension),
				BlockPos.CODEC.fieldOf("first").forGetter(Portal::first),
				Direction.CODEC.fieldOf("face").forGetter(Portal::face),
				Codec.INT.fieldOf("height").forGetter(Portal::height)
		).apply(i, Portal::new));

		AABB zone() {
			return new AABB(this.first).expandTowards(0.0, this.height - 1, 0.0);
		}

		Vec3 centre() {
			return Vec3.atCenterOf(this.first).add(0.0, (this.height - 1) / 2.0, 0.0);
		}

		/** The blocks the portal is on. */
		List<BlockPos> wall() {
			List<BlockPos> cells = new ArrayList<>();
			for (int i = 0; i < this.height; i++) {
				cells.add(this.first.above(i).relative(this.face.getOpposite()));
			}
			return cells;
		}

		List<BlockPos> openCells() {
			List<BlockPos> cells = new ArrayList<>();
			for (int i = 0; i < this.height; i++) {
				cells.add(this.first.above(i));
			}
			return cells;
		}
	}

	/** The saved portals of every player, loaded when the server starts (or at first use). */
	private static @Nullable PortalData data;
	private static final Map<UUID, Long> LAST_USE = new HashMap<>();
	private static Map<UUID, Vec3> lastSeen = new HashMap<>();

	private PortalPower() {
	}

	private static PortalData data(MinecraftServer server) {
		if (data == null) {
			data = server.getDataStorage().computeIfAbsent(PortalData.TYPE);
		}
		return data;
	}

	public static @Nullable Portal portal(UUID owner, int colour) {
		Portal[] pair = data == null ? null : data.portals.get(owner);
		return pair == null ? null : pair[colour];
	}

	/**
	 * For tests: registers a portal as the saved data holds it after a restart, without looking at its blocks, so its
	 * chunk may well not be loaded.
	 */
	public static void restore(MinecraftServer server, UUID owner, int colour, Portal portal) {
		PortalData saved = data(server);
		saved.portals.computeIfAbsent(owner, id -> new Portal[2])[colour] = portal;
		saved.setDirty();
	}

	/** Removes both of an owner's portals. */
	public static void clear(UUID owner) {
		if (data != null && data.portals.remove(owner) != null) {
			data.setDirty();
		}
	}

	public static void init() {
		PayloadTypeRegistry.serverboundPlay().register(PortalPayload.TYPE, PortalPayload.CODEC);
		ServerPlayNetworking.registerGlobalReceiver(PortalPayload.TYPE, (payload, context) -> {
			if (payload.colour() == BLUE || payload.colour() == ORANGE) {
				place(context.player(), payload.colour());
			}
		});
		ServerTickEvents.END_SERVER_TICK.register(PortalPower::tick);
		ServerLifecycleEvents.SERVER_STOPPING.register(server -> {
			data = null;
			LAST_USE.clear();
			lastSeen = new HashMap<>();
		});
	}

	// ---- Placing

	/** Puts a portal of this colour where the player looks. Returns whether it went on. */
	public static boolean place(ServerPlayer player, int colour) {
		if (!Charm.isWearing(player, ModItems.PORTAL_CHARM) || !player.isAlive() || player.isSpectator()) {
			return false;
		}
		ServerLevel level = player.level();
		Vec3 eye = player.getEyePosition();
		Vec3 end = eye.add(player.getViewVector(1.0F).scale(REACH));
		BlockHitResult hit = level.clip(new ClipContext(eye, end, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player));
		if (hit.getType() != HitResult.Type.BLOCK) {
			player.sendOverlayMessage(Component.translatable("gui.randywinterclassic26.portal_nothing"));
			return false;
		}
		Portal portal = fit(level, hit);
		if (portal == null) {
			player.sendOverlayMessage(Component.translatable("gui.randywinterclassic26.portal_blocked"));
			return false;
		}
		PortalData saved = data(level.getServer());
		Portal[] pair = saved.portals.computeIfAbsent(player.getUUID(), id -> new Portal[2]);
		Portal other = pair[1 - colour];
		if (other != null && other.dimension().equals(portal.dimension()) && overlaps(other, portal)) {
			player.sendOverlayMessage(Component.translatable("gui.randywinterclassic26.portal_blocked"));
			return false;
		}
		pair[colour] = portal;
		saved.setDirty();
		level.playSound(null, portal.centre().x, portal.centre().y, portal.centre().z, SoundEvents.ENDERMAN_TELEPORT, SoundSource.PLAYERS, 0.6F, colour == BLUE ? 1.4F : 1.1F);
		return true;
	}

	private static boolean overlaps(Portal a, Portal b) {
		return a.zone().intersects(b.zone());
	}

	/** A portal that fits where the ray hit, or null: the surface must be full, breakable blocks with room in front. */
	private static @Nullable Portal fit(ServerLevel level, BlockHitResult hit) {
		BlockPos block = hit.getBlockPos();
		Direction face = hit.getDirection();
		if (face.getAxis() == Direction.Axis.Y) {
			Portal single = new Portal(level.dimension(), block.relative(face), face, 1);
			return valid(level, single) && roomAbove(level, single) ? single : null;
		}
		// A wall: two blocks high. Aim at the middle by preferring the lower block when the ray hit the top half.
		boolean upperHalf = hit.getLocation().y - block.getY() >= 0.5;
		BlockPos[] lowers = upperHalf ? new BlockPos[] {block.below(), block} : new BlockPos[] {block, block.below()};
		for (BlockPos lower : lowers) {
			Portal candidate = new Portal(level.dimension(), lower.relative(face), face, 2);
			if (valid(level, candidate)) {
				return candidate;
			}
		}
		return null;
	}

	/** Something coming out of a floor or ceiling portal needs head room. */
	private static boolean roomAbove(ServerLevel level, Portal portal) {
		BlockPos next = portal.first().relative(portal.face());
		return level.getBlockState(next).getCollisionShape(level, next).isEmpty();
	}

	/** Whether the wall behind a portal is still solid, breakable blocks and its open cells are still open. */
	static boolean valid(ServerLevel level, Portal portal) {
		for (BlockPos pos : portal.wall()) {
			BlockState state = level.getBlockState(pos);
			if (!state.isCollisionShapeFullBlock(level, pos) || state.getDestroySpeed(level, pos) < 0.0F) {
				return false;
			}
		}
		for (BlockPos pos : portal.openCells()) {
			if (!level.getBlockState(pos).getCollisionShape(level, pos).isEmpty()) {
				return false;
			}
		}
		return true;
	}

	// ---- Travelling

	private static void tick(MinecraftServer server) {
		long now = server.overworld().getGameTime();
		PortalData saved = data(server);
		// Taking the charm off clears an online owner's portals. Death and logging out don't: the charm stays on
		// through both, and only living, online owners are checked.
		if (saved.portals.keySet().removeIf(id -> {
			ServerPlayer owner = server.getPlayerList().getPlayer(id);
			return owner != null && owner.isAlive() && !Charm.isWearing(owner, ModItems.PORTAL_CHARM);
		})) {
			saved.setDirty();
		}
		LAST_USE.values().removeIf(at -> now - at > 200);
		Map<UUID, Vec3> seen = new HashMap<>();
		Set<Portal> broken = new HashSet<>();
		boolean particles = now % PARTICLE_PERIOD == 0;
		for (Map.Entry<UUID, Portal[]> entry : new ArrayList<>(saved.portals.entrySet())) {
			Portal[] pair = entry.getValue();
			for (int colour = 0; colour < 2; colour++) {
				Portal portal = pair[colour];
				ServerLevel level = portal == null ? null : server.getLevel(portal.dimension());
				if (level == null || !level.hasChunkAt(portal.first())) {
					continue;
				}
				if (!valid(level, portal)) {
					pair[colour] = null;
					saved.setDirty();
					continue;
				}
				if (particles) {
					draw(level, portal, COLOURS[colour], now);
				}
				Portal exit = pair[1 - colour];
				for (Entity entity : level.getEntities((Entity) null, portal.zone().inflate(1.5), e -> canTravel(e))) {
					Vec3 before = lastSeen.get(entity.getUUID());
					seen.put(entity.getUUID(), entity.position());
					if (exit != null && before != null && entering(entity, portal, entity.position().subtract(before))
							&& now - LAST_USE.getOrDefault(entity.getUUID(), -1000L) >= REENTRY_TICKS) {
						if (travel(server, entity, portal, exit)) {
							LAST_USE.put(entity.getUUID(), now);
							seen.remove(entity.getUUID());
						}
					}
				}
			}
			if (pair[0] == null && pair[1] == null) {
				saved.portals.remove(entry.getKey());
				saved.setDirty();
			}
		}
		lastSeen = seen;
	}

	private static boolean canTravel(Entity entity) {
		return entity.isAlive() && !entity.isSpectator() && !entity.isPassenger() && !entity.isPassenger()
				&& !entity.entityTags().contains(PROP_TAG);
	}

	/** Whether the entity is up against the portal and moving into it. */
	static boolean entering(Entity entity, Portal portal, Vec3 moved) {
		Vec3 normal = portal.face().getUnitVec3();
		AABB box = entity.getBoundingBox();
		Vec3 point = switch (portal.face()) {
			case UP -> new Vec3(box.getCenter().x, box.minY, box.getCenter().z);
			case DOWN -> new Vec3(box.getCenter().x, box.maxY, box.getCenter().z);
			default -> box.getCenter();
		};
		if (!portal.zone().inflate(0.15).contains(point)) {
			return false;
		}
		double depth = point.subtract(Vec3.atCenterOf(portal.first()).subtract(normal.scale(0.5))).dot(normal);
		return depth <= ENTRY_DEPTH && depth >= -0.1 && moved.dot(normal) < -0.01;
	}

	private static boolean travel(MinecraftServer server, Entity entity, Portal from, Portal to) {
		ServerLevel target = server.getLevel(to.dimension());
		if (target == null) {
			return false;
		}
		// A far-off exit is usually in a chunk nobody has loaded: load it, and make sure the portal still stands.
		target.getChunkAt(to.first());
		if (!valid(target, to)) {
			return false;
		}
		Vec3 outNormal = to.face().getUnitVec3();
		Vec3 velocity = entity.getDeltaMovement();
		Vec3 moved = entity.position().subtract(lastSeen.getOrDefault(entity.getUUID(), entity.position()));
		// Entities that don't report their own motion (players) are moving as far as they just walked.
		if (velocity.lengthSqr() < moved.lengthSqr()) {
			velocity = moved;
		}
		Vec3 out = turn(velocity, from.face(), to.face());
		double along = out.dot(outNormal);
		if (along < MIN_EXIT_SPEED) {
			out = out.add(outNormal.scale(MIN_EXIT_SPEED - along));
		}
		Vec3 look = turn(entity.getLookAngle(), from.face(), to.face());
		float yaw = (float) (Mth.atan2(-look.x, look.z) * Mth.RAD_TO_DEG);
		float pitch = (float) -(Math.asin(Math.clamp(look.y, -1.0, 1.0)) * Mth.RAD_TO_DEG);
		Vec3 c = Vec3.atCenterOf(to.first());
		Vec3 spot = switch (to.face()) {
			case UP -> new Vec3(c.x, to.first().getY() + 0.05, c.z);
			case DOWN -> new Vec3(c.x, to.first().getY() + 1.0 - entity.getBbHeight() - 0.05, c.z);
			default -> besideWall(target, entity, to);
		};
		target.playSound(null, spot.x, spot.y, spot.z, SoundEvents.ENDERMAN_TELEPORT, SoundSource.PLAYERS, 0.5F, 1.2F);
		// The ticket keeps the destination ticking, so a mob or item sent far away doesn't freeze there.
		entity.teleport(new TeleportTransition(target, spot, out, yaw, pitch, TeleportTransition.PLACE_PORTAL_TICKET));
		if (entity instanceof ServerPlayer player) {
			// The client simulates its own movement: tell it the new speed.
			player.setDeltaMovement(out);
			player.connection.send(new net.minecraft.network.protocol.game.ClientboundSetEntityMotionPacket(player));
		}
		return true;
	}

	/**
	 * Where something comes out of a wall portal: a little way out from the wall (further for the very big), or right
	 * against it when there's no room that far, as in a passage one block wide.
	 */
	private static Vec3 besideWall(ServerLevel level, Entity entity, Portal portal) {
		Vec3 normal = portal.face().getUnitVec3();
		Vec3 c = Vec3.atCenterOf(portal.first());
		Vec3 wall = new Vec3(c.x, portal.first().getY(), c.z).subtract(normal.scale(0.5));
		double close = entity.getBbWidth() / 2.0 + 0.05;
		Vec3 spot = wall.add(normal.scale(Math.max(close, 1.05)));
		boolean room = level.noCollision(entity, entity.getDimensions(entity.getPose()).makeBoundingBox(spot).deflate(1.0E-4));
		return room ? spot : wall.add(normal.scale(close));
	}

	/**
	 * A velocity going into a wall that faces {@code entry}, as it leaves a wall that faces {@code exit}: the part that
	 * went into the wall comes out along the exit's normal, and the rest turns with it.
	 */
	public static Vec3 turn(Vec3 v, Direction entry, Direction exit) {
		Vec3 from = entry.getUnitVec3().scale(-1.0);
		Vec3 to = exit.getUnitVec3();
		if (from.equals(to)) {
			return v;
		}
		if (from.equals(to.scale(-1.0))) {
			// Straight back: half a turn about an axis across the line.
			Vec3 axis = entry.getAxis() == Direction.Axis.Y ? new Vec3(1.0, 0.0, 0.0) : new Vec3(0.0, 1.0, 0.0);
			return axis.scale(2.0 * axis.dot(v)).subtract(v);
		}
		Vec3 axis = from.cross(to);
		return axis.cross(v).add(axis.scale(axis.dot(v)));
	}

	// ---- Drawing

	private static void draw(ServerLevel level, Portal portal, int colour, long now) {
		Vec3 normal = portal.face().getUnitVec3();
		Vec3 centre = portal.centre().subtract(normal.scale(0.45));
		Vec3 up;
		Vec3 side;
		double a;
		double b;
		if (portal.face().getAxis() == Direction.Axis.Y) {
			up = new Vec3(1.0, 0.0, 0.0);
			side = new Vec3(0.0, 0.0, 1.0);
			a = 0.42;
			b = 0.42;
		} else {
			up = new Vec3(0.0, 1.0, 0.0);
			side = normal.cross(up);
			a = 0.42;
			b = portal.height() * 0.5 - 0.1;
		}
		DustParticleOptions dust = new DustParticleOptions(colour, 1.0F);
		int points = 14;
		double turn = (now / PARTICLE_PERIOD) * 0.3;
		for (int i = 0; i < points; i++) {
			double angle = turn + i * Mth.TWO_PI / points;
			Vec3 p = centre.add(side.scale(Math.cos(angle) * a)).add(up.scale(Math.sin(angle) * b));
			// Past the usual 32 blocks: portals can be placed much further away than that.
			level.sendParticles(dust, true, false, p.x, p.y, p.z, 1, 0.0, 0.0, 0.0, 0.0);
		}
	}
}
