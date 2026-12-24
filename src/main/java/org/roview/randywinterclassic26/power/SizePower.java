package org.roview.randywinterclassic26.power;

import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.phys.AABB;

import org.roview.randywinterclassic26.RandyWinterClassic26;
import org.roview.randywinterclassic26.charm.Charm;
import org.roview.randywinterclassic26.item.ModItems;

/**
 * The size of Tiny and Giant Charm wearers (their other stats are ordinary charm attributes). A wearer only changes
 * to a bigger size when there's room for it, so nobody is grown into a ceiling, or un-shrunk inside a crack.
 */
public final class SizePower {
	public static final double TINY_SCALE = 0.125;
	public static final double GIANT_SCALE = 12.0 / 1.8; // as tall as the Giant mob
	/** A grown player moves and reaches this many times further too (nothing else scales). */
	private static final java.util.List<net.minecraft.core.Holder<net.minecraft.world.entity.ai.attributes.Attribute>> GROWS = java.util.List.of(
			Attributes.MOVEMENT_SPEED, Attributes.BLOCK_INTERACTION_RANGE, Attributes.ENTITY_INTERACTION_RANGE);
	private static final net.minecraft.resources.Identifier MODIFIER = RandyWinterClassic26.id("charm_size");

	private SizePower() {
	}

	public static void init() {
		ServerTickEvents.END_SERVER_TICK.register(server -> server.getPlayerList().getPlayers().forEach(SizePower::tick));
	}

	private static void tick(ServerPlayer player) {
		AttributeInstance scale = player.getAttribute(Attributes.SCALE);
		if (scale == null || !player.isAlive()) {
			return;
		}
		double wanted = Charm.isWearing(player, ModItems.GIANT_CHARM) ? GIANT_SCALE
				: Charm.isWearing(player, ModItems.TINY_CHARM) ? TINY_SCALE : 1.0;
		AttributeModifier current = scale.getModifier(MODIFIER);
		double now = current == null ? 1.0 : 1.0 + current.amount();
		if (wanted == now) {
			return;
		}
		if (wanted > now && !fits(player, wanted / now)) {
			if (player.tickCount % 40 == 0) {
				player.sendOverlayMessage(Component.translatable("gui.randywinterclassic26.no_room"));
			}
			return;
		}
		if (wanted == 1.0) {
			scale.removeModifier(MODIFIER);
		} else {
			// Saved with the player, so a relog never loads a Tiny wearer at full size inside a crack.
			scale.addOrReplacePermanentModifier(new AttributeModifier(MODIFIER, wanted - 1.0, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
		}
		for (var attribute : GROWS) {
			AttributeInstance instance = player.getAttribute(attribute);
			if (instance == null) {
				continue;
			}
			if (wanted > 1.0) {
				instance.addOrReplacePermanentModifier(new AttributeModifier(MODIFIER, wanted - 1.0, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
			} else {
				instance.removeModifier(MODIFIER);
			}
		}
	}

	/** Whether the standing player, {@code growth} times their present size, would be clear of blocks. */
	private static boolean fits(ServerPlayer player, double growth) {
		AABB box = player.getDimensions(Pose.STANDING).scale((float) growth).makeBoundingBox(player.position());
		// A hair smaller, so standing on the floor or against a wall doesn't count.
		return player.level().noCollision(player, box.deflate(1.0E-4));
	}
}
