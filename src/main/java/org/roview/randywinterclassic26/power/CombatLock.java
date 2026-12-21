package org.roview.randywinterclassic26.power;

import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentSyncPredicate;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;

import org.roview.randywinterclassic26.RandyWinterClassic26;

/**
 * Charms can't be put on or taken off for ten seconds after the player deals or takes damage (as Hollow Knight only
 * lets you change them on a bench). Only the Charms menu checks this: crafting, unlocking notches and charms coming
 * off by themselves (death, losing a notch) are not held back. Creative players are never locked. The end time is
 * kept for the owner so the menu can show the countdown; it isn't saved.
 */
public final class CombatLock {
	public static final int LOCK_TICKS = 200;
	private static final AttachmentType<Long> UNTIL = AttachmentRegistry.create(RandyWinterClassic26.id("combat_until"),
			builder -> builder.syncWith(ByteBufCodecs.VAR_LONG, AttachmentSyncPredicate.targetOnly()));

	private CombatLock() {
	}

	public static void init() {
		ServerLivingEntityEvents.AFTER_DAMAGE.register((entity, source, base, taken, blocked) -> {
			if (entity instanceof ServerPlayer hurt) {
				mark(hurt);
			}
			if (source.getEntity() instanceof ServerPlayer attacker && attacker != entity) {
				mark(attacker);
			}
		});
	}

	public static void mark(ServerPlayer player) {
		player.setAttached(UNTIL, player.level().getGameTime() + LOCK_TICKS);
	}

	/** For tests: lets the lock run out now. */
	public static void clear(ServerPlayer player) {
		player.removeAttached(UNTIL);
	}

	/** Ticks left on the lock, or 0. Creative players have none. */
	public static int remaining(Player player) {
		if (player.isCreative()) {
			return 0;
		}
		return (int) Math.max(0L, player.getAttachedOrElse(UNTIL, 0L) - player.level().getGameTime());
	}
}
