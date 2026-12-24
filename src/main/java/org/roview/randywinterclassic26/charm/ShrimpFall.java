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
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundSetEntityMotionPacket;
import net.minecraft.network.protocol.game.ClientboundSetSubtitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitlesAnimationPacket;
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
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import org.roview.randywinterclassic26.item.ModItems;
import org.roview.randywinterclassic26.item.ModSounds;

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
	private static final int RAYS = 64;
	private static final float CHARM_SIZE = 22.0F;
	private static final float CHARM_HEIGHT = 34.0F;
	private static final float PIECE_SIZE = 13.0F;
	private static final float SCATTER = 180.0F;
	private static final int PINK = 0xFF5FC8;
	private static final int WHITE = 0xFFFFFF;
	private static final int GREY = 0x8A8A8A;

	private static final class Show {
		final ServerLevel level;
		final Vec3 at;
		final UUID fallen;
		final boolean preview;
		int age;
		float spin;
		final List<Display.BlockDisplay> rays = new ArrayList<>();
		final List<Display.BlockDisplay> beam = new ArrayList<>();
		final List<Display.ItemDisplay> pieces = new ArrayList<>();
		Display.ItemDisplay charm;

		Show(ServerLevel level, Vec3 at, UUID fallen, boolean preview) {
			this.level = level;
			this.at = at;
			this.fallen = fallen;
			this.preview = preview;
		}
	}

	private static final List<Show> SHOWS = new ArrayList<>();
	private static final List<Entity> OURS = new ArrayList<>();
	/** Who a show lifted, and until what game time a landing doesn't hurt them. */
	private static final Map<UUID, Long> SOFT_LANDING = new HashMap<>();
	private static final int LANDING_GRACE = 20 * 20;

	private ShrimpFall() {
	}

	static void init() {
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

	/** Starts the show where this player is, with them as the fallen. A preview changes nothing about anyone. */
	public static void start(ServerPlayer fallen, boolean preview) {
		ServerLevel level = fallen.level();
		// Deaths in the void still get seen.
		Vec3 at = new Vec3(fallen.getX(), Math.max(fallen.getY(), level.getMinY() + 5), fallen.getZ());
		SHOWS.add(new Show(level, at, fallen.getUUID(), preview));
		fallen.stopRiding();
		fallen.setDeltaMovement(Vec3.ZERO);
		fallen.connection.send(new ClientboundSetEntityMotionPacket(fallen));
		drift(fallen);
		gong(level, at, preview);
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
				&& !entity.isSpectator() && !(entity instanceof ArmorStand) && !entity.getUUID().equals(show.fallen))) {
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
			show.rays.forEach(ShrimpFall::remove);
			show.beam.forEach(ShrimpFall::remove);
			show.pieces.forEach(ShrimpFall::remove);
			SHOWS.remove(show);
			return;
		}
		ServerPlayer fallen = level.getServer().getPlayerList().getPlayer(show.fallen);
		if (fallen != null && fallen.level() == level && fallen.isAlive()) {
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
			shape(show.charm, new Vector3f(), new Quaternionf(), new Vector3f(1.0F, 1.0F, 1.0F), 0);
			show.pieces.add(show.charm);
			sound(level, at, SoundEvents.BEACON_ACTIVATE, 10.0F, 0.5F);
		}
		float grown = Math.clamp((age - CHARM_AT) / (float) (CRACK_AT - 60 - CHARM_AT), 0.0F, 1.0F);
		float height = 2.0F + (CHARM_HEIGHT - 2.0F) * grown;
		Vec3 heart = at.add(0, height, 0);
		// The charm grows, turns and rises, shaking as it starts to break.
		if (age > CHARM_AT && age < BREAK_AT && age % 4 == 0) {
			show.spin += 0.18F + grown * 0.35F;
			float size = 1.0F + (CHARM_SIZE - 1.0F) * grown;
			float shake = age >= CRACK_AT ? (age - CRACK_AT) / 60.0F * 1.2F : 0.0F;
			shape(show.charm, new Vector3f((float) random.nextGaussian() * shake, height + (float) random.nextGaussian() * shake, (float) random.nextGaussian() * shake),
					new Quaternionf().rotationY(show.spin), new Vector3f(size, size, size), 4);
		}
		if (age > CHARM_AT && age < BREAK_AT && age % 3 == 0) {
			particles(level, ParticleTypes.END_ROD, heart, 6 + (int) (grown * 20), 1.0 + grown * 4, 0.3);
			particles(level, new DustParticleOptions(PINK, 4.0F), heart, 20 + (int) (grown * 60), 2.0 + grown * 8, 0.0);
		}
		rays(show, age, height);
		if (age == RAYS_AT) {
			for (float width : new float[] {2.5F, 6.0F}) {
				Display.BlockDisplay beam = block(show, show.at, width < 3.0F ? Blocks.CONCRETE.white().defaultBlockState() : Blocks.STAINED_GLASS.pink().defaultBlockState());
				shape(beam, new Vector3f(-width / 2, 0.0F, -width / 2), new Quaternionf(), new Vector3f(width, 0.1F, width), 0);
				show.beam.add(beam);
			}
			sound(level, at, SoundEvents.ENDER_DRAGON_DEATH, 16.0F, 0.8F);
		}
		if (age == RAYS_AT + 2) {
			for (int i = 0; i < show.beam.size(); i++) {
				float width = i == 0 ? 2.5F : 6.0F;
				shape(show.beam.get(i), new Vector3f(-width / 2, 0.0F, -width / 2), new Quaternionf(), new Vector3f(width, 500.0F, width), 59);
			}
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
				Display.ItemDisplay piece = item(show, at, fragment, PINK);
				shape(piece, new Vector3f(0, height, 0), new Quaternionf(), new Vector3f(PIECE_SIZE, PIECE_SIZE, PIECE_SIZE), 0);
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
				particles(level, new DustParticleOptions(dust, 4.0F), heart.add(direction(i).scale(14.0)), 12, 3.0, 0.0);
			}
		}
		if (age == WHITE_AT) {
			recolour(show, Blocks.STAINED_GLASS.white().defaultBlockState());
			sound(level, heart, SoundEvents.BEACON_POWER_SELECT, 16.0F, 0.6F);
		}
		if (age == PURE_AT) {
			List<Item> ashen = List.of(ModItems.ASHEN_SHRIMP_FRAGMENT_HEAD, ModItems.ASHEN_SHRIMP_FRAGMENT_SHELL,
					ModItems.ASHEN_SHRIMP_FRAGMENT_LEGS, ModItems.ASHEN_SHRIMP_FRAGMENT_TAIL);
			for (int i = 0; i < show.pieces.size(); i++) {
				show.pieces.get(i).setItemStack(new ItemStack(ashen.get(i)));
				show.pieces.get(i).setGlowColorOverride(GREY);
			}
			recolour(show, Blocks.STAINED_GLASS.lightGray().defaultBlockState());
			sound(level, heart, SoundEvents.BEACON_DEACTIVATE, 16.0F, 0.6F);
			announce(show);
		}
		if (age == SCATTER_AT) {
			sound(level, heart, SoundEvents.ENDERMAN_TELEPORT, 16.0F, 0.4F);
			sound(level, heart, SoundEvents.DRAGON_FIREBALL_EXPLODE, 16.0F, 0.7F);
			spread(show, SCATTER, 59);
			show.rays.forEach(ShrimpFall::remove);
			show.rays.clear();
		}
		if (age > SCATTER_AT && age < DROP_AT && age % 3 == 0) {
			// Grey trails behind the fragments, following where the client has them by now.
			float along = 14.0F + (SCATTER - 14.0F) * Math.min(1.0F, (age - SCATTER_AT) / 59.0F);
			for (int i = 0; i < 4; i++) {
				particles(level, new DustParticleOptions(GREY, 4.0F), heart.add(direction(i).scale(along)), 16, 1.5, 0.0);
			}
		}
		if (age == DROP_AT) {
			show.beam.forEach(ShrimpFall::remove);
			show.beam.clear();
			show.pieces.forEach(ShrimpFall::remove);
			show.pieces.clear();
			sound(level, at, SoundEvents.BEACON_DEACTIVATE, 8.0F, 0.5F);
		}
	}

	/** Pink rays out of the charm: a few at first, then more, longer and turning faster. */
	private static void rays(Show show, int age, float height) {
		if (age < RAYS_AT || age >= SCATTER_AT) {
			return;
		}
		float wild = Math.clamp((age - RAYS_AT) / (float) (BREAK_AT - RAYS_AT), 0.0F, 1.0F);
		int wanted = age < BREAK_AT ? 4 + (int) (wild * (RAYS - 4)) : show.rays.size();
		while (show.rays.size() < wanted) {
			Display.BlockDisplay ray = block(show, show.at.add(0, 2, 0), Blocks.STAINED_GLASS.pink().defaultBlockState());
			shape(ray, new Vector3f(0, height, 0), turn(show.rays.size(), 0), new Vector3f(0.1F, 0.1F, 0.1F), 0);
			show.rays.add(ray);
		}
		if (age % 8 != 0) {
			return;
		}
		float turned = wild * wild * 9.0F + Math.max(0, age - BREAK_AT) * 0.004F;
		for (int i = 0; i < show.rays.size(); i++) {
			float width = 0.3F + wild * 0.9F;
			// After the break the light settles.
			float length = age < BREAK_AT ? 8.0F + wild * 44.0F + (i % 5) * 4.0F : 24.0F;
			Quaternionf rotation = turn(i, turned * (i % 2 == 0 ? 1.0F : -1.0F));
			// The block's corner is its origin: centre the beam on the line out from the heart.
			Vector3f offset = rotation.transform(new Vector3f(-width / 2, -width / 2, 0.0F)).add(0.0F, height, 0.0F);
			shape(show.rays.get(i), offset, rotation, new Vector3f(width, width, length), 8);
		}
	}

	private static Quaternionf turn(int i, float more) {
		// The golden angle spreads any number of them evenly.
		float pitch = (float) Math.asin(1.0 - 2.0 * ((i * 0.618034) % 1.0));
		return new Quaternionf().rotationYXZ(i * 2.39996F + more, pitch, 0.0F);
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

	private static void recolour(Show show, BlockState glass) {
		show.rays.forEach(ray -> ray.setBlockState(glass));
		if (show.beam.size() > 1) {
			show.beam.get(1).setBlockState(glass);
		}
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
		for (int i = 0; i < show.pieces.size(); i++) {
			Vec3 way = direction(i).scale(distance);
			shape(show.pieces.get(i), new Vector3f((float) way.x, CHARM_HEIGHT + (float) way.y, (float) way.z), new Quaternionf(),
					new Vector3f(PIECE_SIZE, PIECE_SIZE, PIECE_SIZE), ticks);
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

	private static Display.BlockDisplay block(Show show, Vec3 at, BlockState state) {
		Display.BlockDisplay display = new Display.BlockDisplay(EntityTypes.BLOCK_DISPLAY, show.level);
		display.setBlockState(state);
		add(show, display, at);
		return display;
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
		OURS.add(display);
		show.level.addFreshEntity(display);
	}

	private static void shape(Display display, Vector3f offset, Quaternionf rotation, Vector3f scale, int ticks) {
		display.setTransformationInterpolationDuration(ticks);
		display.setTransformationInterpolationDelay(0);
		display.setTransformation(new Transformation(offset, rotation, scale, new Quaternionf()));
	}

	private static void remove(Entity entity) {
		entity.discard();
		OURS.remove(entity);
	}

	/** Ends every show at once. */
	static void stopAll() {
		for (Show show : SHOWS) {
			show.rays.forEach(ShrimpFall::remove);
			show.beam.forEach(ShrimpFall::remove);
			show.pieces.forEach(ShrimpFall::remove);
		}
		SHOWS.clear();
	}

	/** How many shows are running (for tests). */
	public static int running() {
		return SHOWS.size();
	}
}
