package org.roview.randywinterclassic26.power;

import com.mojang.serialization.Codec;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentSyncPredicate;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

import org.roview.randywinterclassic26.RandyWinterClassic26;
import org.roview.randywinterclassic26.charm.Charm;
import org.roview.randywinterclassic26.item.ModItems;

/**
 * The long charm cooldowns. Each is the game time it ends, saved on the player (so dying or relogging doesn't
 * reset it) and synced to them for the on-screen timer (CooldownHud).
 */
public final class Cooldowns {
	public static final AttachmentType<Long> PHOENIX = create("phoenix_ready_at");
	public static final AttachmentType<Long> HEARTBEAM = create("heartbeam_ready_at");

	public static final AttachmentType<Long> FLASHTIME = create("flashtime_ready_at");
	public static final AttachmentType<Long> ENDERMAN = create("enderman_ready_at");

	/** Teleporting to a waypoint (WaypointTeleportPower). */
	public static final AttachmentType<Long> WAYPOINT_TELEPORT = create("waypoint_teleport_ready_at");

	/** Brushing again (BrushPower). */
	public static final AttachmentType<Long> TOOTHBRUSH = create("toothbrush_ready_at");

	/** The next Ironclad golem (DefenderPower). */
	public static final AttachmentType<Long> IRONCLAD = create("ironclad_ready_at");

	/** Morphing again (MorphPower). */
	public static final AttachmentType<Long> MORPH = create("morph_ready_at");

	public static final AttachmentType<Long> PUNCH = create("punch_ready_at");
	public static final AttachmentType<Long> GRAB = create("grab_ready_at");
	public static final AttachmentType<Long> SLAM = create("slam_ready_at");

	private Cooldowns() {
	}

	private static AttachmentType<Long> create(String name) {
		return AttachmentRegistry.create(RandyWinterClassic26.id(name), builder -> builder
				.persistent(Codec.LONG)
				.copyOnDeath()
				.syncWith(ByteBufCodecs.VAR_LONG, AttachmentSyncPredicate.targetOnly()));
	}

	public static void init() {
		// Keep the overlay on each worn charm's icon in step with the saved timer (vanilla forgets it on relog).
		ServerTickEvents.END_SERVER_TICK.register(server -> {
			for (ServerPlayer player : server.getPlayerList().getPlayers()) {
				showOnIcon(player, ModItems.PHOENIX_CHARM, PHOENIX);
				showOnIcon(player, ModItems.HEARTBEAM_CHARM, HEARTBEAM);
				showOnIcon(player, ModItems.RIVAL_CHARM, FLASHTIME);
				showOnIcon(player, ModItems.IRONCLAD_CHARM, IRONCLAD);
			}
		});
	}

	private static void showOnIcon(ServerPlayer player, Item charm, AttachmentType<Long> cooldown) {
		int remaining = remainingTicks(player, cooldown);
		ItemStack icon = new ItemStack(charm);
		if (remaining > 0 && Charm.isWearing(player, charm) && !player.getCooldowns().isOnCooldown(icon)) {
			player.getCooldowns().addCooldown(icon, remaining);
		}
	}

	public static int remainingTicks(Player player, AttachmentType<Long> cooldown) {
		return (int) Math.max(0L, player.getAttachedOrElse(cooldown, 0L) - player.level().getGameTime());
	}

	public static void start(ServerPlayer player, Item charm, AttachmentType<Long> cooldown, int ticks) {
		player.setAttached(cooldown, player.level().getGameTime() + ticks);
		player.getCooldowns().addCooldown(new ItemStack(charm), ticks);
	}
}
