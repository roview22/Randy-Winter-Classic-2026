package org.roview.randywinterclassic26.power;

import com.mojang.serialization.Codec;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentSyncPredicate;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;

import org.roview.randywinterclassic26.RandyWinterClassic26;
import org.roview.randywinterclassic26.charm.Charm;
import org.roview.randywinterclassic26.item.ModItems;

/**
 * Invisibility Charm: body, armor, held items and name are all hidden, and mobs don't notice the wearer. Attacking or
 * taking damage reveals them for a few seconds. Hooks: EntityRenderDispatcherMixin (client, hides everything),
 * LivingEntityMixin (mobs), XaeroRadarMixin (radar). The X-Ray Charm still outlines a hidden player.
 */
public final class InvisibilityPower {
	/** How long attacking or being hurt shows you: 3 seconds. */
	public static final int REVEAL_TICKS = 60;

	/** Set while the wearer is hidden. Everyone needs it, to not draw them. */
	private static final AttachmentType<Boolean> HIDDEN = AttachmentRegistry.create(RandyWinterClassic26.id("hidden"),
			builder -> builder.syncWith(ByteBufCodecs.BOOL, AttachmentSyncPredicate.all()));
	private static final AttachmentType<Long> REVEALED_UNTIL = AttachmentRegistry.create(RandyWinterClassic26.id("revealed_until"),
			builder -> builder.persistent(Codec.LONG));

	private InvisibilityPower() {
	}

	public static boolean isHidden(Entity entity) {
		return entity.getAttachedOrElse(HIDDEN, false);
	}

	public static void init() {
		ServerTickEvents.END_SERVER_TICK.register(server -> server.getPlayerList().getPlayers().forEach(InvisibilityPower::update));
		ServerLivingEntityEvents.AFTER_DAMAGE.register((entity, source, base, taken, blocked) -> fought(entity, source));
		// AFTER_DAMAGE leaves out the killing blow.
		ServerLivingEntityEvents.AFTER_DEATH.register(InvisibilityPower::fought);
	}

	private static void fought(LivingEntity victim, DamageSource source) {
		reveal(victim);
		if (source.getEntity() != null) {
			reveal(source.getEntity());
		}
	}

	private static void reveal(Entity entity) {
		if (entity instanceof ServerPlayer player && Charm.isWearing(player, ModItems.INVISIBILITY_CHARM)) {
			player.setAttached(REVEALED_UNTIL, player.level().getGameTime() + REVEAL_TICKS);
			update(player);
		}
	}

	private static void update(ServerPlayer player) {
		boolean unseen = Charm.isWearing(player, ModItems.INVISIBILITY_CHARM)
				&& player.level().getGameTime() >= player.getAttachedOrElse(REVEALED_UNTIL, 0L);
		// A Prop (Prop Charm) is hidden the same way; a block display stands in for them.
		boolean hide = player.isAlive() && (unseen || MorphPower.isProp(player));
		if (hide) {
			if (!isHidden(player)) {
				player.setAttached(HIDDEN, true);
			}
			// Every tick: vanilla resets the flag whenever potion effects change.
			player.setInvisible(true);
		} else if (isHidden(player)) {
			player.removeAttached(HIDDEN);
			player.setInvisible(player.isSpectator() || player.hasEffect(MobEffects.INVISIBILITY));
		}
	}
}
