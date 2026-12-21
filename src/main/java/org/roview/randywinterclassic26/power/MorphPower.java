package org.roview.randywinterclassic26.power;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentSyncPredicate;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.player.UseEntityCallback;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.Holder;
import net.minecraft.core.UUIDUtil;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Display;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import net.minecraft.world.entity.boss.wither.WitherBoss;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

import org.roview.randywinterclassic26.RandyWinterClassic26;
import org.roview.randywinterclassic26.charm.Charm;
import org.roview.randywinterclassic26.item.ModItems;
import org.roview.randywinterclassic26.network.MorphPayload;

/**
 * Mimic Charm (look like another player or a mob) and Prop Charm (look like a block, Prop Hunt style). Both are for
 * hiding, not fighting: a morphed player can't deal damage, and being hurt ends the morph. A morph lasts one minute,
 * then there is a 45 second wait before the next one, however it ended. Players with the Shroud Charm can't be
 * copied. The X-Ray Charm sees through both.
 *
 * <p>A copied player is drawn by clients with the other player's skin and name (AbstractClientPlayerMixin,
 * AvatarRendererMixin). A block or a mob is a real entity that follows the player (a block display, or a mob with no
 * AI, invulnerable, that passes any damage on to the player) while the player is hidden like an invisible one
 * (InvisibilityPower) and smaller. A Prop stands still on the block grid once it stops moving.
 */
public final class MorphPower {
	public static final double REACH = 8.0;
	/** A morph lasts one minute. */
	public static final int DURATION_TICKS = 1200;
	/** After a morph ends, however it ended: 45 seconds. */
	public static final int COOLDOWN_TICKS = 900;
	/** A Prop is this many times a normal player's size. */
	public static final double PROP_SCALE = 0.55;
	/** A mob disguise scales the player to the mob's height, but never beyond these. */
	public static final double MIN_MOB_SCALE = 0.25;
	public static final double MAX_MOB_SCALE = 1.0;
	/** A Prop that hasn't moved for this long locks onto the block grid. */
	public static final int SNAP_AFTER_TICKS = 10;

	/** What a player looks like: another player (id and name), a block or a mob. */
	public record Morph(Optional<UUID> player, String name, Optional<BlockState> block, Optional<EntityType<?>> mob) {
		public static final StreamCodec<RegistryFriendlyByteBuf, Morph> CODEC = StreamCodec.composite(
				ByteBufCodecs.optional(UUIDUtil.STREAM_CODEC), Morph::player,
				ByteBufCodecs.STRING_UTF8, Morph::name,
				ByteBufCodecs.optional(Block.BLOCK_STATE_REGISTRY_STREAM_CODEC), Morph::block,
				ByteBufCodecs.optional(ByteBufCodecs.registry(Registries.ENTITY_TYPE)), Morph::mob,
				Morph::new);

		public static Morph ofPlayer(Player target) {
			return new Morph(Optional.of(target.getUUID()), target.getName().getString(), Optional.empty(), Optional.empty());
		}

		public static Morph ofBlock(BlockState state) {
			return new Morph(Optional.empty(), "", Optional.of(state), Optional.empty());
		}

		public static Morph ofMob(EntityType<?> type) {
			return new Morph(Optional.empty(), "", Optional.empty(), Optional.of(type));
		}

		/** Whether the player's own body is hidden and something else stands in for it. */
		public boolean replacesBody() {
			return this.block.isPresent() || this.mob.isPresent();
		}

		public Component label() {
			return this.block.isPresent() ? this.block.get().getBlock().getName()
					: this.mob.isPresent() ? this.mob.get().getDescription() : Component.literal(this.name);
		}
	}

	private static final AttachmentType<Morph> MORPH = AttachmentRegistry.create(RandyWinterClassic26.id("morph"),
			builder -> builder.syncWith(Morph.CODEC, AttachmentSyncPredicate.all()));
	/** Game time the current morph runs out; shown to its owner. */
	private static final AttachmentType<Long> ENDS_AT = AttachmentRegistry.create(RandyWinterClassic26.id("morph_ends_at"),
			builder -> builder.syncWith(ByteBufCodecs.VAR_LONG, AttachmentSyncPredicate.targetOnly()));
	private static final Identifier MODIFIER = RandyWinterClassic26.id("morph");
	private static final String TAG = "randywinterclassic26_prop";
	private static final Map<UUID, Display.BlockDisplay> PROPS = new HashMap<>();
	private static final Map<UUID, Mob> DISGUISES = new HashMap<>();
	/** Per Prop: where it was, and for how long it has been still. */
	private static final Map<UUID, Stillness> STILL = new HashMap<>();

	private static final class Stillness {
		Vec3 at = Vec3.ZERO;
		int ticks;
		boolean snapped;
	}

	private MorphPower() {
	}

	public static @Nullable Morph morph(Entity entity) {
		return entity.getAttached(MORPH);
	}

	/** Whether the player is a block or a mob: hidden, with something else in their place. */
	public static boolean isProp(Entity entity) {
		Morph morph = morph(entity);
		return morph != null && morph.replacesBody();
	}

	/** The block display following a Prop, or null. */
	public static Display.@Nullable BlockDisplay propDisplay(Player player) {
		return PROPS.get(player.getUUID());
	}

	/** The mob standing in for a player disguised as one, or null. */
	public static @Nullable Mob disguise(Player player) {
		return DISGUISES.get(player.getUUID());
	}

	/** Ticks left of the current morph, or 0. */
	public static int remainingTicks(Player player) {
		return morph(player) == null ? 0 : (int) Math.max(0L, player.getAttachedOrElse(ENDS_AT, 0L) - player.level().getGameTime());
	}

	/** Ticks until the next morph is allowed, or 0. */
	public static int cooldownTicks(Player player) {
		return Cooldowns.remainingTicks(player, Cooldowns.MORPH);
	}

	/** For tests: lets the current morph run out in this many ticks. */
	public static void endIn(ServerPlayer player, int ticks) {
		player.setAttached(ENDS_AT, player.level().getGameTime() + ticks);
	}

	public static void init() {
		PayloadTypeRegistry.serverboundPlay().register(MorphPayload.TYPE, MorphPayload.CODEC);
		ServerPlayNetworking.registerGlobalReceiver(MorphPayload.TYPE, (payload, context) -> use(context.player()));
		ServerTickEvents.END_SERVER_TICK.register(server -> server.getPlayerList().getPlayers().forEach(MorphPower::tick));
		ServerLivingEntityEvents.ALLOW_DAMAGE.register((entity, source, amount) -> {
			// No fighting in disguise.
			if (source.getEntity() instanceof ServerPlayer attacker && morph(attacker) != null) {
				attacker.sendOverlayMessage(Component.translatable("gui.randywinterclassic26.morph_no_fighting"));
				return false;
			}
			// A disguise mob can't be hurt itself: whoever it stands in for takes the blow.
			ServerPlayer owner = ownerOf(entity);
			if (owner != null) {
				owner.hurtServer(owner.level(), source, amount);
				return false;
			}
			return true;
		});
		ServerLivingEntityEvents.AFTER_DAMAGE.register((entity, source, base, taken, blocked) -> {
			if (entity instanceof ServerPlayer player && morph(player) != null) {
				clear(player);
				player.sendOverlayMessage(Component.translatable("gui.randywinterclassic26.morph_broken"));
			}
		});
		// Nobody trades with, milks or shears a disguise.
		UseEntityCallback.EVENT.register((player, level, hand, entity, hit) -> ownerOf(entity) != null ? InteractionResult.FAIL : InteractionResult.PASS);
		ServerPlayerEvents.LEAVE.register(MorphPower::clear);
		ServerLifecycleEvents.SERVER_STOPPING.register(server -> {
			PROPS.values().forEach(Entity::discard);
			DISGUISES.values().forEach(Entity::discard);
			PROPS.clear();
			DISGUISES.clear();
		});
		// A display or mob left in the world by a crash is ours no more.
		ServerEntityEvents.ENTITY_LOAD.register((entity, level) -> {
			if (entity.entityTags().contains(TAG) && !PROPS.containsValue(entity) && !DISGUISES.containsValue(entity)) {
				entity.discard();
			}
		});
	}

	private static @Nullable ServerPlayer ownerOf(Entity entity) {
		if (!(entity instanceof Mob) || !entity.entityTags().contains(TAG)) {
			return null;
		}
		for (Map.Entry<UUID, Mob> entry : DISGUISES.entrySet()) {
			if (entry.getValue() == entity) {
				return entity.level().getServer().getPlayerList().getPlayer(entry.getKey());
			}
		}
		return null;
	}

	// ---- Using the key

	/** The key was pressed: copy what the player looks at, or change back. */
	public static void use(ServerPlayer player) {
		boolean mimic = Charm.isWearing(player, ModItems.MIMIC_CHARM);
		boolean prop = Charm.isWearing(player, ModItems.PROP_CHARM);
		if (!(mimic || prop) || !player.isAlive() || player.isSpectator()) {
			return;
		}
		boolean morphed = morph(player) != null;
		int wait = cooldownTicks(player);
		if (!morphed && wait > 0) {
			player.sendOverlayMessage(Component.translatable("gui.randywinterclassic26.morph_recharging", (wait + 19) / 20));
			return;
		}
		ServerLevel level = player.level();
		Vec3 eye = player.getEyePosition();
		Vec3 end = eye.add(player.getViewVector(1.0F).scale(REACH));
		BlockHitResult blockHit = level.clip(new ClipContext(eye, end, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player));
		double blockDistance = blockHit.getType() == HitResult.Type.BLOCK ? eye.distanceToSqr(blockHit.getLocation()) : REACH * REACH;
		EntityHitResult entityHit = mimic ? ProjectileUtil.getEntityHitResult(player, eye, end,
				player.getBoundingBox().expandTowards(end.subtract(eye)).inflate(1.0),
				entity -> entity != player && !entity.isSpectator() && !entity.entityTags().contains(TAG) && (entity instanceof Player || canBeMob(entity)),
				blockDistance) : null;

		Morph wanted = null;
		if (entityHit != null && entityHit.getEntity() instanceof Player target) {
			if (Charm.isWearing(target, ModItems.SHROUD_CHARM)) {
				player.sendOverlayMessage(Component.translatable("gui.randywinterclassic26.morph_shrouded"));
				return;
			}
			wanted = Morph.ofPlayer(target);
		} else if (entityHit != null) {
			wanted = Morph.ofMob(entityHit.getEntity().getType());
		} else if (prop && blockHit.getType() == HitResult.Type.BLOCK) {
			BlockState state = level.getBlockState(blockHit.getBlockPos());
			if (!canBeProp(state)) {
				player.sendOverlayMessage(Component.translatable("gui.randywinterclassic26.morph_bad_block"));
				return;
			}
			wanted = Morph.ofBlock(state);
		}
		if (wanted == null && !morphed) {
			player.sendOverlayMessage(Component.translatable("gui.randywinterclassic26.morph_nothing"));
			return;
		}
		if (wanted == null) {
			clear(player);
		} else {
			if (!morphed) {
				player.setAttached(ENDS_AT, level.getGameTime() + DURATION_TICKS);
			}
			set(player, wanted);
		}
		level.sendParticles(ParticleTypes.POOF, player.getX(), player.getY() + 0.9, player.getZ(), 20, 0.3, 0.5, 0.3, 0.02);
		level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.ILLUSIONER_MIRROR_MOVE, SoundSource.PLAYERS, 1.0F, 1.2F);
	}

	/** Solid, ordinary blocks drawn from a model: no chests, signs, liquids or air. */
	public static boolean canBeProp(BlockState state) {
		return !state.isAir() && state.getFluidState().isEmpty() && !state.hasBlockEntity() && state.getRenderShape() == RenderShape.MODEL;
	}

	/** Any mob but the bosses that can't be summoned or are too big to hide as. */
	public static boolean canBeMob(Entity entity) {
		return entity instanceof Mob && entity.getType().canSummon() && !(entity instanceof EnderDragon) && !(entity instanceof WitherBoss);
	}

	/** Takes on a look, or with null changes back (and starts the wait for the next). */
	public static void set(ServerPlayer player, @Nullable Morph morph) {
		boolean was = morph(player) != null;
		if (morph == null) {
			player.removeAttached(MORPH);
			player.removeAttached(ENDS_AT);
			if (was) {
				player.setAttached(Cooldowns.MORPH, player.level().getGameTime() + COOLDOWN_TICKS);
			}
		} else {
			player.setAttached(MORPH, morph);
		}
		update(player);
	}

	public static void clear(ServerPlayer player) {
		set(player, null);
	}

	// ---- Each tick

	private static void tick(ServerPlayer player) {
		Morph morph = morph(player);
		if (morph != null) {
			if (player.level().getGameTime() >= player.getAttachedOrElse(ENDS_AT, 0L)) {
				clear(player);
				player.sendOverlayMessage(Component.translatable("gui.randywinterclassic26.morph_expired"));
			} else if (!stillValid(player, morph)) {
				clear(player);
			}
		}
		update(player);
	}

	private static boolean stillValid(ServerPlayer player, Morph morph) {
		if (!player.isAlive() || player.isSpectator()) {
			return false;
		}
		if (morph.block().isPresent()) {
			return Charm.isWearing(player, ModItems.PROP_CHARM);
		}
		if (morph.mob().isPresent()) {
			return Charm.isWearing(player, ModItems.MIMIC_CHARM);
		}
		ServerPlayer target = morph.player().map(id -> player.level().getServer().getPlayerList().getPlayer(id)).orElse(null);
		return Charm.isWearing(player, ModItems.MIMIC_CHARM) && (target == null || !Charm.isWearing(target, ModItems.SHROUD_CHARM));
	}

	/** Brings the stand-in entity, the size and the locator bar in line with the current morph. */
	private static void update(ServerPlayer player) {
		Morph morph = morph(player);
		double scale = morph == null ? 1.0 : morph.block().isPresent() ? PROP_SCALE
				: morph.mob().map(type -> Math.clamp(type.getDimensions().height() / 1.8, MIN_MOB_SCALE, MAX_MOB_SCALE)).orElse(1.0);
		modifier(player, Attributes.SCALE, scale - 1.0);
		// No morph shows on the locator bar: it would say who they really are.
		modifier(player, Attributes.WAYPOINT_TRANSMIT_RANGE, morph != null ? -1.0 : 0.0);
		updateBlock(player, morph != null ? morph.block().orElse(null) : null);
		updateMob(player, morph != null ? morph.mob().orElse(null) : null);
	}

	private static void updateBlock(ServerPlayer player, @Nullable BlockState state) {
		UUID id = player.getUUID();
		Display.BlockDisplay display = PROPS.get(id);
		if (state == null) {
			if (display != null) {
				display.discard();
				PROPS.remove(id);
			}
			STILL.remove(id);
			return;
		}
		boolean fresh = display == null || display.isRemoved() || display.level() != player.level();
		if (fresh) {
			if (display != null) {
				display.discard();
			}
			display = new Display.BlockDisplay(EntityTypes.BLOCK_DISPLAY, player.level());
			display.addTag(TAG);
			display.setNoGravity(true);
			display.setPosRotInterpolationDuration(3);
			display.setBlockState(state);
			PROPS.put(id, display);
		}
		if (display.getBlockState() != state) {
			display.setBlockState(state);
		}
		// Still for a moment: lock onto the block grid, in the middle of the block the player is in.
		Stillness still = STILL.computeIfAbsent(id, k -> new Stillness());
		Vec3 now = player.position();
		boolean moved = now.subtract(still.at).horizontalDistanceSqr() > 1.0E-4 || !player.onGround();
		still.at = now;
		still.ticks = moved ? 0 : still.ticks + 1;
		if (moved) {
			still.snapped = false;
		}
		double y = Math.abs(now.y - Math.rint(now.y)) < 0.01 ? Math.rint(now.y) : now.y;
		if (still.ticks >= SNAP_AFTER_TICKS) {
			Vec3 centre = new Vec3(Math.floor(now.x) + 0.5, y, Math.floor(now.z) + 0.5);
			if (!still.snapped && EndermanPower.fits(player, centre)) {
				player.teleportTo(centre.x, centre.y, centre.z);
			}
			still.snapped = true;
			display.setPos(Math.floor(now.x), y, Math.floor(now.z));
		} else {
			display.setPos(now.x - 0.5, y, now.z - 0.5);
		}
		if (fresh) {
			player.level().addFreshEntity(display);
		}
	}

	private static void updateMob(ServerPlayer player, @Nullable EntityType<?> type) {
		UUID id = player.getUUID();
		Mob mob = DISGUISES.get(id);
		if (type == null) {
			if (mob != null) {
				mob.discard();
				DISGUISES.remove(id);
			}
			return;
		}
		if (mob == null || mob.isRemoved() || mob.level() != player.level() || mob.getType() != type) {
			if (mob != null) {
				mob.discard();
			}
			if (!(type.create(player.level(), EntitySpawnReason.COMMAND) instanceof Mob created)) {
				DISGUISES.remove(id);
				return;
			}
			mob = created;
			mob.addTag(TAG);
			mob.setNoAi(true);
			mob.setSilent(true);
			mob.setNoGravity(true);
			mob.setPersistenceRequired();
			// Nothing to push or be pushed by: the player stands where it stands.
			mob.noPhysics = true;
			DISGUISES.put(id, mob);
			mob.snapTo(player.getX(), player.getY(), player.getZ(), player.getYRot(), player.getXRot());
			player.level().addFreshEntity(mob);
		}
		mob.snapTo(player.getX(), player.getY(), player.getZ(), player.getYRot(), player.getXRot());
		mob.setYHeadRot(player.getYHeadRot());
		mob.setYBodyRot(player.yBodyRot);
	}

	private static void modifier(ServerPlayer player, Holder<Attribute> attribute, double amount) {
		AttributeInstance instance = player.getAttribute(attribute);
		if (instance == null) {
			return;
		}
		AttributeModifier current = instance.getModifier(MODIFIER);
		if (amount == 0.0) {
			if (current != null) {
				instance.removeModifier(MODIFIER);
			}
		} else if (current == null || current.amount() != amount) {
			instance.addOrUpdateTransientModifier(new AttributeModifier(MODIFIER, amount, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
		}
	}
}
