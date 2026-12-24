package org.roview.randywinterclassic26.charm;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import com.mojang.math.Transformation;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundSetEntityMotionPacket;
import net.minecraft.network.protocol.game.ClientboundSetSubtitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitlesAnimationPacket;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.TicketType;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.Brightness;
import net.minecraft.util.RandomSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Display;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import org.jspecify.annotations.Nullable;

import org.roview.randywinterclassic26.item.ModItems;
import org.roview.randywinterclassic26.item.ModSounds;
import org.roview.randywinterclassic26.network.FallShowPayload;

/**
 * The fall of the Viltrumite, where it happens, in order: a great gong; everyone and everything around floats up while
 * the fallen one drifts down; a Shrimp Charm grows, spins and rises; pink rays gather and grow wild; the charm cracks
 * into its four fragments; they hang there turning white and then grey ("The Shrimp Has Been Made Pure"); they fly
 * apart, and everyone falls (unhurt). Everything is display entities, particles and sounds; nothing can be touched.
 */
public final class ShrimpFall {
	/** When things happen, in ticks from the gong. */
	public static final int LIFT_AT = 40;
	public static final int CHARM_AT = 60;
	public static final int RAYS_AT = 140;
	public static final int CRACK_AT = 340;
	public static final int BREAK_AT = 400;
	public static final int WHITE_AT = 460;
	public static final int PURE_AT = 520;
	public static final int SCATTER_AT = 580;
	public static final int DROP_AT = 650;
	public static final int END = 700;
	/** How far around the fall people and mobs are lifted. */
	public static final double LIFT_RADIUS = 48.0;
	/** A preview's title only reaches this far; the real one reaches everyone. */
	private static final double PREVIEW_RADIUS = 128.0;
	private static final String TAG = "randywinterclassic26_fall";
	private static final float CHARM_SIZE = 22.0F;
	private static final float CHARM_HEIGHT = 34.0F;
	private static final float PIECE_SIZE = 13.0F;
	/** Kept inside how far clients are told about display entities (160 blocks). */
	private static final float SCATTER = 120.0F;
	private static final int PINK = 0xFF5FC8;
	private static final int WHITE = 0xFFFFFF;
	private static final int GREY = 0x8A8A8A;

	private static final class Show {
		final ServerLevel level;
		final Vec3 at;
		final UUID fallen;
		final boolean preview;
		/** A preview watched from outside: nobody is the fallen, so the one who ran it floats too. */
		final boolean bystander;
		int age;
		float spin;
		final List<Display.ItemDisplay> pieces = new ArrayList<>();
		Display.ItemDisplay charm;

		Show(ServerLevel level, Vec3 at, UUID fallen, boolean preview, boolean bystander) {
			this.level = level;
			this.at = at;
			this.fallen = fallen;
			this.preview = preview;
			this.bystander = bystander;
		}
	}

	private static final List<Show> SHOWS = new ArrayList<>();
	private static final List<Entity> OURS = new ArrayList<>();
	/** Who a show lifted, and until what game time a landing doesn't hurt them. */
	private static final Map<UUID, Long> SOFT_LANDING = new HashMap<>();
	private static final int LANDING_GRACE = 20 * 20;

	private ShrimpFall() {
	}

	/** How high above its start (2 blocks over the spot) the charm is, this many ticks in. */
	public static float heart(float age) {
		return 2.0F + (CHARM_HEIGHT - 2.0F) * Math.clamp((age - CHARM_AT) / (CRACK_AT - 60 - CHARM_AT), 0.0F, 1.0F);
	}

	static void init() {
		PayloadTypeRegistry.clientboundPlay().register(FallShowPayload.TYPE, FallShowPayload.CODEC);
		ServerTickEvents.END_SERVER_TICK.register(server -> {
			// A copy: a show can't end while being walked.
			for (Show show : List.copyOf(SHOWS)) {
				tick(show);
			}
		});
		ServerLivingEntityEvents.ALLOW_DAMAGE.register((entity, source, amount) -> !(source.is(DamageTypeTags.IS_FALL)
				&& SOFT_LANDING.getOrDefault(entity.getUUID(), 0L) > entity.level().getGameTime()));
		ServerLifecycleEvents.SERVER_STOPPING.register(server -> {
			OURS.forEach(Entity::discard);
			OURS.clear();
			SHOWS.clear();
			SOFT_LANDING.clear();
		});
		// A display left in the world by a crash or an unloaded chunk is ours no more.
		ServerEntityEvents.ENTITY_LOAD.register((entity, level) -> {
			if (entity.entityTags().contains(TAG) && !OURS.contains(entity)) {
				entity.discard();
			}
		});
	}

	/** How far up the fallen is put to drift down from, when previewing as them. */
	private static final int PREVIEW_DROP = 25;

	/** The real fall: the show where this player is, with them as the fallen. */
	static void start(ServerPlayer fallen) {
		start(fallen, false, false);
	}

	/**
	 * The show on demand, changing nothing. A bystander floats with everyone else; as the Viltrumite you are raised into
	 * the air (as far as there is room) and drift down while it plays.
	 */
	public static void preview(ServerPlayer player, boolean asViltrumite) {
		start(player, true, !asViltrumite);
		if (asViltrumite) {
			int up = 0;
			while (up < PREVIEW_DROP && player.level().noCollision(player, player.getBoundingBox().move(0, up + 1, 0))) {
				up++;
			}
			player.teleportTo(player.getX(), player.getY() + up, player.getZ());
			drift(player);
		}
	}

	private static void start(ServerPlayer fallen, boolean preview, boolean bystander) {
		ServerLevel level = fallen.level();
		// Deaths in the void still get seen.
		Vec3 at = new Vec3(fallen.getX(), Math.max(fallen.getY(), level.getMinY() + 5), fallen.getZ());
		SHOWS.add(new Show(level, at, fallen.getUUID(), preview, bystander));
		tell(level.getServer(), new FallShowPayload(at, true), level, preview ? at : null);
		if (!bystander) {
			fallen.stopRiding();
			fallen.setDeltaMovement(Vec3.ZERO);
			fallen.connection.send(new ClientboundSetEntityMotionPacket(fallen));
			drift(fallen);
		}
		gong(level, at, preview);
	}

	/** Who draws the light: everyone in that dimension (a preview: only those near it). A stop reaches everyone. */
	private static void tell(MinecraftServer server, FallShowPayload payload, @Nullable ServerLevel level, @Nullable Vec3 near) {
		for (ServerPlayer player : server.getPlayerList().getPlayers()) {
			if ((level == null || player.level() == level) && (near == null || player.position().distanceTo(near) <= PREVIEW_RADIUS)
					&& ServerPlayNetworking.canSend(player, FallShowPayload.TYPE)) {
				ServerPlayNetworking.send(player, payload);
			}
		}
	}

	/** The gong: at everyone's own ears for the real thing, from the spot for a preview. */
	private static void gong(ServerLevel level, Vec3 at, boolean preview) {
		if (preview) {
			level.playSound(null, at.x, at.y, at.z, ModSounds.VILTRUMITE_GONG, SoundSource.HOSTILE, 8.0F, 1.0F);
			return;
		}
		for (ServerPlayer player : level.getServer().getPlayerList().getPlayers()) {
			player.level().playSound(null, player.getX(), player.getY(), player.getZ(), ModSounds.VILTRUMITE_GONG, SoundSource.HOSTILE, 1.0F, 1.0F);
		}
	}

	/** The fallen comes down like a feather. */
	private static void drift(ServerPlayer fallen) {
		fallen.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, 40, 0, false, false));
		fallen.resetFallDistance();
		SOFT_LANDING.put(fallen.getUUID(), fallen.level().getGameTime() + LANDING_GRACE);
	}

	/** Lifts everyone and everything living around the spot; they float until the fragments have gone. */
	private static void lift(Show show, int age) {
		AABB around = new AABB(show.at, show.at).inflate(LIFT_RADIUS);
		for (LivingEntity entity : show.level.getEntitiesOfClass(LivingEntity.class, around, entity -> entity.isAlive()
				&& !entity.isSpectator() && !(entity instanceof ArmorStand) && (show.bystander || !entity.getUUID().equals(show.fallen)))) {
			// Gently up for the first few seconds, then hanging there.
			int amplifier = age < CHARM_AT + 160 ? 0 : -1;
			MobEffectInstance current = entity.getEffect(MobEffects.LEVITATION);
			if (current != null && current.getAmplifier() != amplifier) {
				entity.removeEffect(MobEffects.LEVITATION);
			}
			entity.addEffect(new MobEffectInstance(MobEffects.LEVITATION, Math.min(20, DROP_AT - age), amplifier, false, false));
			SOFT_LANDING.put(entity.getUUID(), show.level.getGameTime() + (DROP_AT - age) + LANDING_GRACE);
		}
	}

	private static void tick(Show show) {
		int age = show.age++;
		ServerLevel level = show.level;
		Vec3 at = show.at.add(0.0, 2.0, 0.0);
		RandomSource random = level.getRandom();
		if (age % 40 == 0) {
			level.getChunkSource().addTicketWithRadius(TicketType.PORTAL, ChunkPos.containing(BlockPos.containing(at)), 3);
		}
		if (age >= END) {
			show.pieces.forEach(ShrimpFall::remove);
			SHOWS.remove(show);
			return;
		}
		ServerPlayer fallen = level.getServer().getPlayerList().getPlayer(show.fallen);
		if (!show.bystander && fallen != null && fallen.level() == level && fallen.isAlive()) {
			if (fallen.getY() < level.getMinY()) {
				ShrimpThrone.rescue(fallen);
			} else if (!fallen.onGround() && age % 10 == 0) {
				drift(fallen);
			}
		}
		if (age >= LIFT_AT && age < DROP_AT && age % 5 == 0) {
			lift(show, age);
		}
		// The gong rings out: a wave of dust rolling over the ground.
		if (age < LIFT_AT && age % 2 == 0) {
			ring(level, show.at.add(0, 0.3, 0), 1.0 + age * 1.2, new DustParticleOptions(PINK, 4.0F), 80);
		}
		if (age == CHARM_AT) {
			show.charm = item(show, at, ModItems.SHRIMP_CHARM, PINK);
			shape(show.charm, new Quaternionf(), 1.0F, 0);
			show.pieces.add(show.charm);
			sound(level, at, SoundEvents.BEACON_ACTIVATE, 10.0F, 0.5F);
		}
		float grown = Math.clamp((age - CHARM_AT) / (float) (CRACK_AT - 60 - CHARM_AT), 0.0F, 1.0F);
		float height = heart(age);
		Vec3 heart = at.add(0, height, 0);
		// The charm grows, turns and rises, shaking as it starts to break.
		if (age > CHARM_AT && age < BREAK_AT && age % 4 == 0) {
			show.spin += 0.18F + grown * 0.35F;
			float size = 1.0F + (CHARM_SIZE - 1.0F) * grown;
			float shake = age >= CRACK_AT ? (age - CRACK_AT) / 60.0F * 1.2F : 0.0F;
			move(show.charm, at.add(random.nextGaussian() * shake, height + random.nextGaussian() * shake, random.nextGaussian() * shake), 4);
			shape(show.charm, new Quaternionf().rotationY(show.spin), size, 4);
		}
		if (age > CHARM_AT && age < BREAK_AT && age % 2 == 0) {
			gather(level, heart, 3 + (int) (grown * 9), 10.0 + grown * 14.0);
		}
		if (age == RAYS_AT) {
			sound(level, at, SoundEvents.ENDER_DRAGON_DEATH, 16.0F, 0.8F);
		}
		// Bursts that come faster and faster until it gives way.
		if (age > RAYS_AT && age < BREAK_AT && age % Math.max(4, 24 - (age - RAYS_AT) / 10) == 0) {
			particles(level, ParticleTypes.EXPLOSION_EMITTER, heart.add(random.nextGaussian() * 9, random.nextGaussian() * 6, random.nextGaussian() * 9), 1, 0.0, 0.0);
			sound(level, heart, SoundEvents.DRAGON_FIREBALL_EXPLODE, 8.0F, 0.5F + random.nextFloat() * 0.5F);
		}
		if (age == CRACK_AT || age == CRACK_AT + 22 || age == CRACK_AT + 40 || age == CRACK_AT + 52) {
			sound(level, heart, SoundEvents.AMETHYST_BLOCK_CHIME, 16.0F, 0.4F);
			sound(level, heart, SoundEvents.ANVIL_LAND, 6.0F, 0.5F);
			particles(level, ParticleTypes.END_ROD, heart, 120, 3.0, 0.8);
		}
		if (age == BREAK_AT) {
			show.pieces.remove(show.charm);
			remove(show.charm);
			particles(level, ParticleTypes.EXPLOSION_EMITTER, heart, 30, 7.0, 0.0);
			sound(level, heart, SoundEvents.DRAGON_FIREBALL_EXPLODE, 16.0F, 0.4F);
			sound(level, heart, SoundEvents.ANVIL_LAND, 16.0F, 0.4F);
			for (Item fragment : ShrimpFragments.ALL) {
				Display.ItemDisplay piece = item(show, heart, fragment, PINK);
				shape(piece, new Quaternionf(), PIECE_SIZE, 0);
				show.pieces.add(piece);
			}
		}
		if (age == BREAK_AT + 2) {
			spread(show, 14.0F, 50);
		}
		// Hanging there, turning pure: pink, then white, then grey.
		if (age > BREAK_AT + 50 && age < PURE_AT && age % 5 == 0) {
			int glow = age < WHITE_AT ? mix(PINK, WHITE, (age - BREAK_AT - 50) / (float) (WHITE_AT - BREAK_AT - 50))
					: mix(WHITE, GREY, (age - WHITE_AT) / (float) (PURE_AT - WHITE_AT));
			show.pieces.forEach(piece -> piece.setGlowColorOverride(glow));
		}
		if (age > BREAK_AT && age < SCATTER_AT && age % 4 == 0) {
			int dust = age < WHITE_AT ? PINK : age < PURE_AT ? WHITE : GREY;
			for (int i = 0; i < 4; i++) {
				particles(level, new DustParticleOptions(dust, 2.0F), heart.add(direction(i).scale(14.0)), 4, 3.0, 0.0);
			}
		}
		if (age == WHITE_AT) {
			sound(level, heart, SoundEvents.BEACON_POWER_SELECT, 16.0F, 0.6F);
		}
		if (age == PURE_AT) {
			List<Item> ashen = List.of(ModItems.ASHEN_SHRIMP_FRAGMENT_HEAD, ModItems.ASHEN_SHRIMP_FRAGMENT_SHELL,
					ModItems.ASHEN_SHRIMP_FRAGMENT_LEGS, ModItems.ASHEN_SHRIMP_FRAGMENT_TAIL);
			for (int i = 0; i < show.pieces.size(); i++) {
				show.pieces.get(i).setItemStack(new ItemStack(ashen.get(i)));
				show.pieces.get(i).setGlowColorOverride(GREY);
			}
			sound(level, heart, SoundEvents.BEACON_DEACTIVATE, 16.0F, 0.6F);
			announce(show);
		}
		if (age == SCATTER_AT) {
			sound(level, heart, SoundEvents.ENDERMAN_TELEPORT, 16.0F, 0.4F);
			sound(level, heart, SoundEvents.DRAGON_FIREBALL_EXPLODE, 16.0F, 0.7F);
			spread(show, SCATTER, 59);
		}
		if (age > SCATTER_AT && age < DROP_AT && age % 3 == 0) {
			// Grey trails behind the fragments, following where the client has them by now.
			float along = 14.0F + (SCATTER - 14.0F) * Math.min(1.0F, (age - SCATTER_AT) / 59.0F);
			for (int i = 0; i < 4; i++) {
				particles(level, new DustParticleOptions(GREY, 3.0F), heart.add(direction(i).scale(along)), 8, 1.0, 0.0);
			}
		}
		if (age == DROP_AT) {
			show.pieces.forEach(ShrimpFall::remove);
			show.pieces.clear();
			sound(level, at, SoundEvents.BEACON_DEACTIVATE, 8.0F, 0.5F);
		}
	}

	private static void announce(Show show) {
		Component text = Component.translatable("gui.randywinterclassic26.shrimp_made_pure").withStyle(net.minecraft.ChatFormatting.LIGHT_PURPLE);
		for (ServerPlayer player : show.level.getServer().getPlayerList().getPlayers()) {
			if (show.preview && (player.level() != show.level || player.position().distanceTo(show.at) > PREVIEW_RADIUS)) {
				continue;
			}
			// A subtitle under an empty title: at title size the line would run off the screen.
			player.connection.send(new ClientboundSetTitlesAnimationPacket(20, 100, 30));
			player.connection.send(new ClientboundSetSubtitleTextPacket(text));
			player.connection.send(new ClientboundSetTitleTextPacket(Component.empty()));
		}
	}

	private static int mix(int from, int to, float along) {
		int mixed = 0;
		for (int shift = 0; shift <= 16; shift += 8) {
			int a = from >> shift & 0xFF;
			int b = to >> shift & 0xFF;
			mixed |= (a + Math.round((b - a) * Math.clamp(along, 0.0F, 1.0F))) << shift;
		}
		return mixed;
	}

	/** North, east, south and west, rising. */
	private static Vec3 direction(int i) {
		Vec3 flat = switch (i) {
			case 0 -> new Vec3(0, 0, -1);
			case 1 -> new Vec3(1, 0, 0);
			case 2 -> new Vec3(0, 0, 1);
			default -> new Vec3(-1, 0, 0);
		};
		return flat.add(0, 0.25, 0).normalize();
	}

	/** Moves the four fragments out from where the charm broke. */
	private static void spread(Show show, float distance, int ticks) {
		Vec3 broke = show.at.add(0.0, 2.0 + CHARM_HEIGHT, 0.0);
		for (int i = 0; i < show.pieces.size(); i++) {
			move(show.pieces.get(i), broke.add(direction(i).scale(distance)), ticks);
		}
	}

	/** Sparks that start out around the charm and fly into it. */
	private static void gather(ServerLevel level, Vec3 heart, int count, double distance) {
		RandomSource random = level.getRandom();
		for (int i = 0; i < count; i++) {
			Vec3 way = new Vec3(random.nextGaussian(), random.nextGaussian(), random.nextGaussian()).normalize();
			Vec3 from = heart.add(way.scale(distance));
			// A count of 0 makes the spread a velocity. End rods slow down, so this carries one most of the way in.
			level.sendParticles(ParticleTypes.END_ROD, true, false, from.x, from.y, from.z, 0, -way.x, -way.y, -way.z, distance * 0.08);
		}
	}

	private static void ring(ServerLevel level, Vec3 centre, double radius, ParticleOptions type, int points) {
		for (int i = 0; i < points; i++) {
			double angle = i * Math.PI * 2 / points;
			particles(level, type, centre.add(Math.cos(angle) * radius, 0, Math.sin(angle) * radius), 1, 0.0, 0.0);
		}
	}

	private static void sound(ServerLevel level, Vec3 at, SoundEvent sound, float volume, float pitch) {
		level.playSound(null, at.x, at.y, at.z, sound, SoundSource.HOSTILE, volume, pitch);
	}

	private static void particles(ServerLevel level, ParticleOptions type, Vec3 at, int count, double spread, double speed) {
		// Past the usual 32 blocks: this is meant to be seen from far off.
		level.sendParticles(type, true, false, at.x, at.y, at.z, count, spread, spread, spread, speed);
	}

	private static Display.ItemDisplay item(Show show, Vec3 at, Item item, int glow) {
		Display.ItemDisplay display = new Display.ItemDisplay(EntityTypes.ITEM_DISPLAY, show.level);
		display.setItemStack(new ItemStack(item));
		display.setItemTransform(ItemDisplayContext.FIXED);
		display.setGlowingTag(true);
		display.setGlowColorOverride(glow);
		add(show, display, at);
		return display;
	}

	private static void add(Show show, Display display, Vec3 at) {
		display.setPos(at.x, at.y, at.z);
		display.addTag(TAG);
		display.setBrightnessOverride(Brightness.FULL_BRIGHT);
		display.setViewRange(10.0F);
		// Always face on to whoever looks: a flat picture seen edge on, from underneath, is only a stripe.
		display.setBillboardConstraints(Display.BillboardConstraints.CENTER);
		OURS.add(display);
		show.level.addFreshEntity(display);
	}

	/** Turns and sizes it. No offset here: a display that faces the viewer would swing it round with the camera. */
	private static void shape(Display display, Quaternionf rotation, float size, int ticks) {
		display.setTransformationInterpolationDuration(ticks);
		display.setTransformationInterpolationDelay(0);
		display.setTransformation(new Transformation(new Vector3f(), rotation, new Vector3f(size, size, size), new Quaternionf()));
	}

	private static void move(Display display, Vec3 to, int ticks) {
		display.setPosRotInterpolationDuration(ticks);
		display.setPos(to.x, to.y, to.z);
	}

	private static void remove(Entity entity) {
		entity.discard();
		OURS.remove(entity);
	}

	/** Ends every show at once. */
	static void stopAll(MinecraftServer server) {
		tell(server, new FallShowPayload(Vec3.ZERO, false), null, null);
		for (Show show : SHOWS) {
			show.pieces.forEach(ShrimpFall::remove);
		}
		SHOWS.clear();
	}

	/** How many shows are running (for tests). */
	public static int running() {
		return SHOWS.size();
	}
}
