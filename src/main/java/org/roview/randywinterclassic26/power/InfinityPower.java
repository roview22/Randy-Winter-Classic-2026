package org.roview.randywinterclassic26.power;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.server.level.ServerPlayer;

import org.roview.randywinterclassic26.RandyWinterClassic26;
import org.roview.randywinterclassic26.charm.Charm;
import org.roview.randywinterclassic26.item.ModItems;

/**
 * Infinity Charm: endless experience. The wearer's own experience is set aside (and saved with them) and handed back
 * when the charm comes off or they die, so nothing spent or dropped comes out of thin air. Experience picked up while
 * wearing it goes to the set-aside total.
 */
public final class InfinityPower {
	/** The level a wearer is held at; the screen shows an infinity sign instead. */
	public static final int LEVEL = 9999;

	private record Saved(int level, float progress, int total) {
		static final Codec<Saved> CODEC = RecordCodecBuilder.create(i -> i.group(
				Codec.INT.fieldOf("level").forGetter(Saved::level),
				Codec.FLOAT.fieldOf("progress").forGetter(Saved::progress),
				Codec.INT.fieldOf("total").forGetter(Saved::total)).apply(i, Saved::new));
	}

	private static final AttachmentType<Saved> SAVED = AttachmentRegistry.create(RandyWinterClassic26.id("saved_experience"),
			builder -> builder.persistent(Saved.CODEC));

	private InfinityPower() {
	}

	public static void init() {
		ServerTickEvents.END_SERVER_TICK.register(server -> server.getPlayerList().getPlayers().forEach(InfinityPower::tick));
	}

	private static void tick(ServerPlayer player) {
		if (!player.isAlive()) {
			return;
		}
		if (!Charm.isWearing(player, ModItems.INFINITY_CHARM)) {
			restore(player);
			return;
		}
		if (!player.hasAttached(SAVED)) {
			save(player);
		}
		if (player.experienceLevel != LEVEL || player.experienceProgress != 1.0F) {
			fill(player);
		}
	}

	private static void save(ServerPlayer player) {
		player.setAttached(SAVED, new Saved(player.experienceLevel, player.experienceProgress, player.totalExperience));
	}

	private static void fill(ServerPlayer player) {
		player.setExperienceLevels(LEVEL);
		player.experienceProgress = 1.0F;
	}

	/** Give back the player's own experience, if it's set aside. */
	public static void restore(ServerPlayer player) {
		Saved saved = player.removeAttached(SAVED);
		if (saved != null) {
			player.experienceProgress = saved.progress();
			player.totalExperience = saved.total();
			player.setExperienceLevels(saved.level());
		}
	}

	/** Experience gained while wearing the charm: add it to the player's own. Returns false if not wearing it. */
	public static boolean gain(ServerPlayer player, Runnable add) {
		if (!player.hasAttached(SAVED)) {
			return false;
		}
		restore(player);
		add.run();
		save(player);
		fill(player);
		return true;
	}
}
