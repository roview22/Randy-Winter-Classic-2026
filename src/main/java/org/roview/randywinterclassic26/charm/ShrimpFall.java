package org.roview.randywinterclassic26.charm;

import java.util.ArrayList;
import java.util.List;

import com.mojang.math.Transformation;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.TicketType;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Brightness;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Display;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import org.roview.randywinterclassic26.item.ModItems;

/**
 * The fall of the Viltrumite, where they died: an Ender Dragon style burst of light, a beacon to the sky, and a giant
 * Shrimp Charm that breaks into its four fragments, which fly apart. It starts pink and fades to white and grey.
 * Everything is a display entity or a particle; nothing can be touched or picked up.
 */
public final class ShrimpFall {
	public static final int BEACON_AT = 40;
	public static final int CHARM_AT = 60;
	public static final int WHITE_AT = 100;
	public static final int GREY_AT = 125;
	public static final int BREAK_AT = 140;
	public static final int SCATTER_AT = 180;
	public static final int END = 250;
	private static final String TAG = "randywinterclassic26_fall";
	private static final int RAYS = 18;
	private static final float PIECE_SIZE = 4.0F;
	private static final float SCATTER = 120.0F;

	private static final class Show {
		final ServerLevel level;
		final Vec3 at;
		int age;
		final List<Display.BlockDisplay> rays = new ArrayList<>();
		final List<Display.BlockDisplay> beam = new ArrayList<>();
		final List<Display.ItemDisplay> pieces = new ArrayList<>();
		Display.ItemDisplay charm;

		Show(ServerLevel level, Vec3 at) {
			this.level = level;
			this.at = at;
		}
	}

	private static final List<Show> SHOWS = new ArrayList<>();
	private static final List<Entity> OURS = new ArrayList<>();

	private ShrimpFall() {
	}

	static void init() {
		ServerTickEvents.END_SERVER_TICK.register(server -> {
			// A copy: a show can't end while being walked.
			for (Show show : List.copyOf(SHOWS)) {
				tick(show);
			}
		});
		ServerLifecycleEvents.SERVER_STOPPING.register(server -> {
			OURS.forEach(Entity::discard);
			OURS.clear();
			SHOWS.clear();
		});
		// A display left in the world by a crash or an unloaded chunk is ours no more.
		ServerEntityEvents.ENTITY_LOAD.register((entity, level) -> {
			if (entity.entityTags().contains(TAG) && !OURS.contains(entity)) {
				entity.discard();
			}
		});
	}

	static void start(ServerLevel level, Vec3 died) {
		// Deaths in the void still get seen.
		Vec3 at = new Vec3(died.x, Math.max(died.y, level.getMinY() + 5), died.z);
		SHOWS.add(new Show(level, at));
		// The dragon's death roar, heard everywhere.
		level.getServer().getPlayerList().getPlayers().forEach(player -> player.level().playSound(null,
				player.getX(), player.getY(), player.getZ(), SoundEvents.ENDER_DRAGON_DEATH, SoundSource.HOSTILE, 1.0F, 1.0F));
	}

	private static void tick(Show show) {
		int age = show.age++;
		ServerLevel level = show.level;
		Vec3 at = show.at.add(0.0, 1.0, 0.0);
		RandomSource random = level.getRandom();
		if (age % 40 == 0) {
			level.getChunkSource().addTicketWithRadius(TicketType.PORTAL, ChunkPos.containing(BlockPos.containing(at)), 2);
		}
		if (age >= END) {
			show.rays.forEach(ShrimpFall::remove);
			show.beam.forEach(ShrimpFall::remove);
			show.pieces.forEach(ShrimpFall::remove);
			SHOWS.remove(show);
			return;
		}
		int colour = colour(age);
		// The bursts, thick at first and dying away.
		if (age < WHITE_AT && age % 6 == 0) {
			particles(level, ParticleTypes.EXPLOSION_EMITTER, at.add(random.nextGaussian() * 3, random.nextDouble() * 4, random.nextGaussian() * 3), 1, 0.0, 0.0);
			level.playSound(null, at.x, at.y, at.z, SoundEvents.DRAGON_FIREBALL_EXPLODE, SoundSource.HOSTILE, 4.0F, 0.6F + random.nextFloat() * 0.6F);
		}
		if (age < BREAK_AT && age % 2 == 0) {
			particles(level, new DustParticleOptions(colour, 4.0F), at.add(0, 2, 0), 60, 4.0, 0.0);
			particles(level, ParticleTypes.END_ROD, at.add(0, 2, 0), 12, 0.5, 0.4);
		}
		if (age == 0) {
			for (int i = 0; i < RAYS; i++) {
				Display.BlockDisplay ray = block(show, at.add(0, 2, 0), Blocks.STAINED_GLASS.pink().defaultBlockState());
				shape(ray, new Vector3f(), turn(i), new Vector3f(0.1F, 0.1F, 0.1F), 0);
				show.rays.add(ray);
			}
		}
		if (age == 2) {
			for (int i = 0; i < RAYS; i++) {
				shape(show.rays.get(i), new Vector3f(), turn(i), new Vector3f(0.35F, 0.35F, 14.0F + i % 4 * 4), 80);
			}
		}
		if (age == BEACON_AT) {
			level.playSound(null, at.x, at.y, at.z, SoundEvents.BEACON_ACTIVATE, SoundSource.HOSTILE, 8.0F, 0.8F);
			// A bright core in a wider coloured shell, like a beacon's beam.
			for (float width : new float[] {0.8F, 1.8F}) {
				Display.BlockDisplay beam = block(show, show.at, beamState(width, age));
				shape(beam, new Vector3f(-width / 2, 0.0F, -width / 2), new Quaternionf(), new Vector3f(width, 0.1F, width), 0);
				show.beam.add(beam);
			}
		}
		if (age == BEACON_AT + 2) {
			for (int i = 0; i < 2; i++) {
				float width = i == 0 ? 0.8F : 1.8F;
				shape(show.beam.get(i), new Vector3f(-width / 2, 0.0F, -width / 2), new Quaternionf(), new Vector3f(width, 400.0F, width), 12);
			}
		}
		if (age == CHARM_AT) {
			show.charm = item(show, at.add(0, 9, 0), ModItems.SHRIMP_CHARM, 0xFF5FC8);
			size(show.charm, new Vector3f(), 0.1F, 0);
			show.pieces.add(show.charm);
		}
		if (age == CHARM_AT + 2) {
			size(show.charm, new Vector3f(), 8.0F, 25);
		}
		if (age == WHITE_AT) {
			show.charm.setGlowColorOverride(0xFFFFFF);
			recolour(show, Blocks.STAINED_GLASS.white().defaultBlockState(), age);
		}
		if (age == GREY_AT) {
			show.charm.setItemStack(new ItemStack(ModItems.ASHEN_SHRIMP_CHARM));
			show.charm.setGlowColorOverride(0x8A8A8A);
			recolour(show, Blocks.STAINED_GLASS.lightGray().defaultBlockState(), age);
		}
		if (age == BREAK_AT) {
			show.rays.forEach(ShrimpFall::remove);
			show.rays.clear();
			show.pieces.remove(show.charm);
			remove(show.charm);
			particles(level, ParticleTypes.EXPLOSION_EMITTER, at.add(0, 9, 0), 6, 2.0, 0.0);
			level.playSound(null, at.x, at.y + 9, at.z, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.HOSTILE, 10.0F, 0.5F);
			level.playSound(null, at.x, at.y + 9, at.z, SoundEvents.DRAGON_FIREBALL_EXPLODE, SoundSource.HOSTILE, 10.0F, 0.5F);
			// Pink for a moment as they come apart.
			for (Item fragment : ShrimpFragments.ALL) {
				Display.ItemDisplay piece = item(show, at.add(0, 9, 0), fragment, 0xFF5FC8);
				size(piece, new Vector3f(), PIECE_SIZE, 0);
				show.pieces.add(piece);
			}
		}
		if (age == BREAK_AT + 2) {
			spread(show, 5.0F, 30);
		}
		if (age == BREAK_AT + 15) {
			show.pieces.forEach(piece -> piece.setGlowColorOverride(0xFFFFFF));
		}
		if (age == BREAK_AT + 28) {
			List<Item> ashen = List.of(ModItems.ASHEN_SHRIMP_FRAGMENT_HEAD, ModItems.ASHEN_SHRIMP_FRAGMENT_SHELL,
					ModItems.ASHEN_SHRIMP_FRAGMENT_LEGS, ModItems.ASHEN_SHRIMP_FRAGMENT_TAIL);
			for (int i = 0; i < show.pieces.size(); i++) {
				show.pieces.get(i).setItemStack(new ItemStack(ashen.get(i)));
				show.pieces.get(i).setGlowColorOverride(0x8A8A8A);
			}
		}
		if (age == SCATTER_AT) {
			level.playSound(null, at.x, at.y + 9, at.z, SoundEvents.ENDERMAN_TELEPORT, SoundSource.HOSTILE, 10.0F, 0.5F);
			spread(show, SCATTER, 55);
		}
		if (age > SCATTER_AT && age % 3 == 0) {
			// Grey trails behind the fragments, following where the client has them by now.
			float along = 5.0F + (SCATTER - 5.0F) * Math.min(1.0F, (age - SCATTER_AT) / 55.0F);
			for (int i = 0; i < show.pieces.size(); i++) {
				particles(level, new DustParticleOptions(0x9A9A9A, 4.0F), at.add(0, 9, 0).add(direction(i).x * along, direction(i).y * along, direction(i).z * along), 8, 0.6, 0.0);
			}
		}
	}

	private static int colour(int age) {
		return age < WHITE_AT ? 0xFF5FC8 : age < GREY_AT ? 0xFFFFFF : 0x9A9A9A;
	}

	private static BlockState beamState(float width, int age) {
		if (width < 1.0F) {
			return age < GREY_AT ? Blocks.CONCRETE.white().defaultBlockState() : Blocks.CONCRETE.lightGray().defaultBlockState();
		}
		return age < WHITE_AT ? Blocks.STAINED_GLASS.pink().defaultBlockState()
				: age < GREY_AT ? Blocks.STAINED_GLASS.white().defaultBlockState() : Blocks.STAINED_GLASS.lightGray().defaultBlockState();
	}

	private static void recolour(Show show, BlockState glass, int age) {
		show.rays.forEach(ray -> ray.setBlockState(glass));
		for (int i = 0; i < show.beam.size(); i++) {
			show.beam.get(i).setBlockState(beamState(i == 0 ? 0.8F : 1.8F, age));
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
		return flat.add(0, 0.35, 0).normalize();
	}

	private static void spread(Show show, float distance, int ticks) {
		for (int i = 0; i < show.pieces.size(); i++) {
			Vec3 way = direction(i).scale(distance);
			size(show.pieces.get(i), new Vector3f((float) way.x, (float) way.y, (float) way.z), PIECE_SIZE, ticks);
		}
	}

	private static Quaternionf turn(int i) {
		return new Quaternionf().rotationYXZ(i * 2.4F, (i * 7 % RAYS / (float) RAYS - 0.5F) * 2.4F, 0.0F);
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
		display.setBillboardConstraints(Display.BillboardConstraints.CENTER);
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

	private static void size(Display display, Vector3f offset, float size, int ticks) {
		shape(display, offset, new Quaternionf(), new Vector3f(size, size, size), ticks);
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

	/** How many shows are running (for tests). */
	public static int running() {
		return SHOWS.size();
	}
}
