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
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.BlockPos;
import net.minecraft.core.UUIDUtil;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Display;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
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
 * Mimic Charm (look like another player) and Prop Charm (look like a block, Prop Hunt style). Both are for hiding,
 * not fighting: a morphed player can't deal damage, and being hurt ends the morph and blocks a new one for a while.
 * Players with the Shroud Charm can't be copied. The X-Ray Charm sees through both.
 *
 * <p>A Mimic is drawn by clients with the other player's skin and name (AbstractClientPlayerMixin,
 * AvatarRendererMixin). A Prop is hidden like an invisible player (InvisibilityPower) and a block display entity
 * follows them; they are also much smaller, so only the block's middle can be hit.
 */
public final class MorphPower {
	public static final double REACH = 8.0;
	/** After being hurt: 5 seconds before morphing again. */
	public static final int HURT_LOCK_TICKS = 100;
	/** After any change: a second, so it can't be flickered. */
	public static final int CHANGE_LOCK_TICKS = 20;
	/** A Prop is this many times a normal player's size. */
	public static final double PROP_SCALE = 0.55;

	/** What a player looks like: another player (id and name), or a block. */
	public record Morph(Optional<UUID> player, String name, Optional<BlockState> block) {
		public static final StreamCodec<RegistryFriendlyByteBuf, Morph> CODEC = StreamCodec.composite(
				ByteBufCodecs.optional(UUIDUtil.STREAM_CODEC), Morph::player,
				ByteBufCodecs.STRING_UTF8, Morph::name,
				ByteBufCodecs.optional(Block.BLOCK_STATE_REGISTRY_STREAM_CODEC), Morph::block,
				Morph::new);

		public static Morph ofPlayer(Player target) {
			return new Morph(Optional.of(target.getUUID()), target.getName().getString(), Optional.empty());
		}

		public static Morph ofBlock(BlockState state) {
			return new Morph(Optional.empty(), "", Optional.of(state));
		}

		public Component label() {
			return this.block.isPresent() ? this.block.get().getBlock().getName() : Component.literal(this.name);
		}
	}

	private static final AttachmentType<Morph> MORPH = AttachmentRegistry.create(RandyWinterClassic26.id("morph"),
			builder -> builder.syncWith(Morph.CODEC, AttachmentSyncPredicate.all()));
	private static final AttachmentType<Long> LOCKED_UNTIL = AttachmentRegistry.create(RandyWinterClassic26.id("morph_locked_until"),
			builder -> {
			});
	private static final Identifier MODIFIER = RandyWinterClassic26.id("morph");
	private static final String TAG = "randywinterclassic26_prop";
	private static final Map<UUID, Display.BlockDisplay> PROPS = new HashMap<>();

	private MorphPower() {
	}

	public static @Nullable Morph morph(Entity entity) {
		return entity.getAttached(MORPH);
	}

	public static boolean isProp(Entity entity) {
		Morph morph = morph(entity);
		return morph != null && morph.block().isPresent();
	}

	/** The block display following a Prop, or null. */
	public static Display.@Nullable BlockDisplay propDisplay(Player player) {
		return PROPS.get(player.getUUID());
	}

	public static void init() {
		PayloadTypeRegistry.serverboundPlay().register(MorphPayload.TYPE, MorphPayload.CODEC);
		ServerPlayNetworking.registerGlobalReceiver(MorphPayload.TYPE, (payload, context) -> use(context.player()));
		ServerTickEvents.END_SERVER_TICK.register(server -> server.getPlayerList().getPlayers().forEach(MorphPower::tick));
		// No fighting in disguise.
		ServerLivingEntityEvents.ALLOW_DAMAGE.register((entity, source, amount) -> {
			if (source.getEntity() instanceof ServerPlayer attacker && morph(attacker) != null) {
				attacker.sendOverlayMessage(Component.translatable("gui.randywinterclassic26.morph_no_fighting"));
				return false;
			}
			return true;
		});
		ServerLivingEntityEvents.AFTER_DAMAGE.register((entity, source, base, taken, blocked) -> {
			if (entity instanceof ServerPlayer player && morph(player) != null) {
				clear(player);
				player.setAttached(LOCKED_UNTIL, player.level().getGameTime() + HURT_LOCK_TICKS);
				player.sendOverlayMessage(Component.translatable("gui.randywinterclassic26.morph_broken"));
			}
		});
		ServerPlayerEvents.LEAVE.register(MorphPower::clear);
		ServerLifecycleEvents.SERVER_STOPPING.register(server -> {
			PROPS.values().forEach(Entity::discard);
			PROPS.clear();
		});
		// A display left in the world by a crash is ours no more.
		net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents.ENTITY_LOAD.register((entity, level) -> {
			if (entity.entityTags().contains(TAG) && !PROPS.containsValue(entity)) {
				entity.discard();
			}
		});
	}

	// ---- Using the key

	/** The key was pressed: copy what the player looks at, or change back. */
	public static void use(ServerPlayer player) {
		boolean mimic = Charm.isWearing(player, ModItems.MIMIC_CHARM);
		boolean prop = Charm.isWearing(player, ModItems.PROP_CHARM);
		if (!(mimic || prop) || !player.isAlive() || player.isSpectator()) {
			return;
		}
		if (player.level().getGameTime() < player.getAttachedOrElse(LOCKED_UNTIL, 0L)) {
			player.sendOverlayMessage(Component.translatable("gui.randywinterclassic26.morph_locked"));
			return;
		}
		ServerLevel level = player.level();
		Vec3 eye = player.getEyePosition();
		Vec3 end = eye.add(player.getViewVector(1.0F).scale(REACH));
		BlockHitResult blockHit = level.clip(new ClipContext(eye, end, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player));
		double blockDistance = blockHit.getType() == HitResult.Type.BLOCK ? eye.distanceToSqr(blockHit.getLocation()) : REACH * REACH;
		EntityHitResult playerHit = mimic ? ProjectileUtil.getEntityHitResult(player, eye, end,
				player.getBoundingBox().expandTowards(end.subtract(eye)).inflate(1.0),
				entity -> entity instanceof Player other && other != player && !other.isSpectator(), blockDistance) : null;

		Morph wanted = null;
		if (playerHit != null) {
			Player target = (Player) playerHit.getEntity();
			if (Charm.isWearing(target, ModItems.SHROUD_CHARM)) {
				player.sendOverlayMessage(Component.translatable("gui.randywinterclassic26.morph_shrouded"));
				return;
			}
			wanted = Morph.ofPlayer(target);
		} else if (prop && blockHit.getType() == HitResult.Type.BLOCK) {
			BlockState state = level.getBlockState(blockHit.getBlockPos());
			if (!canBeProp(state)) {
				player.sendOverlayMessage(Component.translatable("gui.randywinterclassic26.morph_bad_block"));
				return;
			}
			wanted = Morph.ofBlock(state);
		}
		if (wanted == null && morph(player) == null) {
			player.sendOverlayMessage(Component.translatable("gui.randywinterclassic26.morph_nothing"));
			return;
		}
		set(player, wanted);
		player.setAttached(LOCKED_UNTIL, level.getGameTime() + CHANGE_LOCK_TICKS);
		level.sendParticles(ParticleTypes.POOF, player.getX(), player.getY() + 0.9, player.getZ(), 20, 0.3, 0.5, 0.3, 0.02);
		level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.ILLUSIONER_MIRROR_MOVE, SoundSource.PLAYERS, 1.0F, 1.2F);
	}

	/** Solid, ordinary blocks drawn from a model: no chests, signs, liquids or air. */
	public static boolean canBeProp(BlockState state) {
		return !state.isAir() && state.getFluidState().isEmpty() && !state.hasBlockEntity() && state.getRenderShape() == RenderShape.MODEL;
	}

	/** Takes on a look, or with null changes back. */
	public static void set(ServerPlayer player, @Nullable Morph morph) {
		if (morph == null) {
			player.removeAttached(MORPH);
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
		if (morph != null && !stillValid(player, morph)) {
			player.removeAttached(MORPH);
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
		ServerPlayer target = morph.player().map(id -> player.level().getServer().getPlayerList().getPlayer(id)).orElse(null);
		return Charm.isWearing(player, ModItems.MIMIC_CHARM) && (target == null || !Charm.isWearing(target, ModItems.SHROUD_CHARM));
	}

	/** Brings the block display, the size and the locator bar in line with the current morph. */
	private static void update(ServerPlayer player) {
		Morph morph = morph(player);
		boolean prop = morph != null && morph.block().isPresent();
		modifier(player, Attributes.SCALE, prop ? PROP_SCALE - 1.0 : 0.0);
		// Neither shows on the locator bar: it would say who they really are.
		modifier(player, Attributes.WAYPOINT_TRANSMIT_RANGE, morph != null ? -1.0 : 0.0);
		Display.BlockDisplay display = PROPS.get(player.getUUID());
		if (!prop) {
			if (display != null) {
				display.discard();
				PROPS.remove(player.getUUID());
			}
			return;
		}
		BlockState state = morph.block().get();
		if (display == null || display.isRemoved() || display.level() != player.level()) {
			if (display != null) {
				display.discard();
			}
			display = new Display.BlockDisplay(EntityTypes.BLOCK_DISPLAY, player.level());
			display.addTag(TAG);
			display.setNoGravity(true);
			display.setPosRotInterpolationDuration(3);
			display.setBlockState(state);
			display.setPos(player.getX() - 0.5, player.getY(), player.getZ() - 0.5);
			PROPS.put(player.getUUID(), display);
			player.level().addFreshEntity(display);
		}
		if (display.getBlockState() != state) {
			display.setBlockState(state);
		}
		display.setPos(player.getX() - 0.5, player.getY(), player.getZ() - 0.5);
	}

	private static void modifier(ServerPlayer player, net.minecraft.core.Holder<net.minecraft.world.entity.ai.attributes.Attribute> attribute, double amount) {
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
