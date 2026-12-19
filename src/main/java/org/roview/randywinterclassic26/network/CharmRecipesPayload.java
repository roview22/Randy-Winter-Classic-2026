package org.roview.randywinterclassic26.network;

import java.util.List;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

import org.roview.randywinterclassic26.RandyWinterClassic26;
import org.roview.randywinterclassic26.recipe.CharmRecipe;

/** Server to client: every charm recipe, so the Charms menu can show how to craft each charm. Sent on join and reload. */
public record CharmRecipesPayload(List<CharmRecipe> recipes) implements CustomPacketPayload {
	public static final Type<CharmRecipesPayload> TYPE = new Type<>(RandyWinterClassic26.id("charm_recipes"));
	public static final StreamCodec<RegistryFriendlyByteBuf, CharmRecipesPayload> CODEC = StreamCodec.composite(
			CharmRecipe.STREAM_CODEC.apply(ByteBufCodecs.list()), CharmRecipesPayload::recipes,
			CharmRecipesPayload::new);

	@Override
	public Type<? extends CustomPacketPayload> type() {
		return TYPE;
	}
}
