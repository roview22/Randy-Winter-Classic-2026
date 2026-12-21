package org.roview.randywinterclassic26.client.flight;

import java.util.HashMap;
import java.util.Map;

import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.player.Player;

import org.roview.randywinterclassic26.item.ModSounds;
import org.roview.randywinterclassic26.power.ViltrumiteFlight;

/**
 * The Viltrumite's flight music: while a Viltrumite flies, a looping sound follows them (and for 3 seconds after they land) and gets quieter with
 * distance (48 blocks, set in sounds.json); the flyer hears it at full volume. Every client works out who is flying
 * from what it can see (SupermanPose: your own flight state, others' airtime), so nothing is sent over the network.
 */
public final class FlightSoundClient {
	/** The music keeps playing this long after the flight ends, in case they take off again soon. */
	private static final int GRACE_TICKS = 60;
	private static final Map<Player, FlightSound> PLAYING = new HashMap<>();

	private FlightSoundClient() {
	}

	public static void init() {
		ClientTickEvents.END_CLIENT_TICK.register(FlightSoundClient::tick);
	}

	/** Whether this player is a Viltrumite in flight, as far as this client can tell. */
	static boolean flying(Player player) {
		return player.isAlive() && !player.isRemoved() && ViltrumiteFlight.isViltrumite(player) && SupermanPose.limbsStill(player);
	}

	private static void tick(Minecraft minecraft) {
		if (minecraft.level == null) {
			PLAYING.clear();
			return;
		}
		PLAYING.values().removeIf(FlightSound::isStopped);
		for (Player player : minecraft.level.players()) {
			if (flying(player) && !PLAYING.containsKey(player)) {
				FlightSound sound = new FlightSound(player);
				PLAYING.put(player, sound);
				minecraft.getSoundManager().play(sound);
			}
		}
	}

	/** One looping sound that follows a flying player and stops when they land. */
	private static final class FlightSound extends AbstractTickableSoundInstance {
		private final Player player;
		/** Ticks since the player was last flying. */
		private int idle;

		FlightSound(Player player) {
			super(ModSounds.VILTRUMITE_FLIGHT, SoundSource.PLAYERS, RandomSource.create());
			this.player = player;
			this.looping = true;
			this.attenuation = SoundInstance.Attenuation.LINEAR;
			this.relative = false;
			this.follow();
		}

		private void follow() {
			this.x = this.player.getX();
			this.y = this.player.getY();
			this.z = this.player.getZ();
		}

		@Override
		public void tick() {
			// Gone from the world (died, left, changed dimension): stop at once. Landed: keep playing for the grace period.
			if (!this.player.isAlive() || this.player.isRemoved() || this.player.level() != Minecraft.getInstance().level) {
				this.stop();
				return;
			}
			this.idle = flying(this.player) ? 0 : this.idle + 1;
			if (this.idle > GRACE_TICKS) {
				this.stop();
				return;
			}
			this.follow();
		}
	}
}
