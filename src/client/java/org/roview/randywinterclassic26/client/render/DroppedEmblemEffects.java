package org.roview.randywinterclassic26.client.render;

import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.rendering.v1.RenderStateDataKey;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;

import org.roview.randywinterclassic26.emblem.RarityItem;
import org.roview.randywinterclassic26.emblem.EmblemRarity;

/** Particle aura around dropped emblems, in their rarity color. Stronger rarities sparkle more. */
public final class DroppedEmblemEffects {
	public static final RenderStateDataKey<Boolean> IS_EMBLEM = RenderStateDataKey.create(() -> "randywinterclassic26:is_emblem");
	/** Extra height above vanilla's bobbing, in blocks. */
	public static final float HOVER_HEIGHT = 0.55F;
	/** Size compared to a normal dropped item. */
	public static final float SCALE = 2.0F;

	private DroppedEmblemEffects() {
	}

	public static void init() {
		ClientTickEvents.END_CLIENT_TICK.register(DroppedEmblemEffects::tick);
	}

	private static void tick(Minecraft minecraft) {
		ClientLevel level = minecraft.level;
		if (level == null || minecraft.isPaused()) {
			return;
		}
		RandomSource random = level.getRandom();
		for (Entity entity : level.entitiesForRendering()) {
			if (!(entity instanceof ItemEntity item) || !(item.getItem().getItem() instanceof RarityItem emblem)) {
				continue;
			}
			EmblemRarity rarity = emblem.rarity();
			double centerY = item.getY() + HOVER_HEIGHT + 0.35;
			int dust = 1 + rarity.ordinal() / 2;
			for (int i = 0; i < dust; i++) {
				// A slow ring orbiting the item.
				float angle = (item.tickCount * 0.15F) + i * Mth.TWO_PI / dust;
				double radius = 0.55 + random.nextDouble() * 0.1;
				level.addParticle(new DustParticleOptions(rarity.color(), 1.0F),
						item.getX() + Mth.cos(angle) * radius, centerY + (random.nextDouble() - 0.5) * 0.4, item.getZ() + Mth.sin(angle) * radius,
						0, 0, 0);
			}
			if (rarity.atLeast(EmblemRarity.LEGENDARY) && random.nextInt(3) == 0) {
				level.addParticle(ParticleTypes.END_ROD,
						item.getX() + (random.nextDouble() - 0.5) * 0.6, centerY - 0.3, item.getZ() + (random.nextDouble() - 0.5) * 0.6,
						0, 0.04 + random.nextDouble() * 0.03, 0);
			}
		}
	}
}
