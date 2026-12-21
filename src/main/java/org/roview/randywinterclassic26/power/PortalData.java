package org.roview.randywinterclassic26.power;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.UUIDUtil;
import net.minecraft.util.datafix.DataFixTypes;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;

import org.roview.randywinterclassic26.RandyWinterClassic26;

/**
 * Every player's portals, saved with the world (so they survive relogs, deaths and server restarts, and work while
 * their owner is offline). Each owner has a blue and an orange slot, either of which may be empty.
 */
public final class PortalData extends SavedData {
	/** One owner's pair, as saved. */
	private record Saved(Optional<PortalPower.Portal> blue, Optional<PortalPower.Portal> orange) {
		static final Codec<Saved> CODEC = RecordCodecBuilder.create(i -> i.group(
				PortalPower.Portal.CODEC.optionalFieldOf("blue").forGetter(Saved::blue),
				PortalPower.Portal.CODEC.optionalFieldOf("orange").forGetter(Saved::orange)
		).apply(i, Saved::new));
	}

	public static final Codec<PortalData> CODEC = Codec.unboundedMap(UUIDUtil.STRING_CODEC, Saved.CODEC)
			.fieldOf("portals")
			.codec()
			.xmap(PortalData::unpack, PortalData::pack);
	public static final SavedDataType<PortalData> TYPE = new SavedDataType<>(
			RandyWinterClassic26.id("portals"), PortalData::new, CODEC, DataFixTypes.SAVED_DATA_COMMAND_STORAGE);

	/** Owner to {blue, orange}. Change a slot, then call {@link #setDirty()} so it is saved. */
	final Map<UUID, PortalPower.Portal[]> portals = new HashMap<>();

	public PortalPower.@org.jspecify.annotations.Nullable Portal get(UUID owner, int colour) {
		PortalPower.Portal[] slots = this.portals.get(owner);
		return slots == null ? null : slots[colour];
	}

	private static PortalData unpack(Map<UUID, Saved> saved) {
		PortalData data = new PortalData();
		saved.forEach((owner, pair) -> {
			PortalPower.Portal[] slots = {pair.blue().orElse(null), pair.orange().orElse(null)};
			if (slots[0] != null || slots[1] != null) {
				data.portals.put(owner, slots);
			}
		});
		return data;
	}

	private Map<UUID, Saved> pack() {
		Map<UUID, Saved> saved = new HashMap<>();
		this.portals.forEach((owner, slots) -> {
			if (slots[0] != null || slots[1] != null) {
				saved.put(owner, new Saved(Optional.ofNullable(slots[0]), Optional.ofNullable(slots[1])));
			}
		});
		return saved;
	}
}
