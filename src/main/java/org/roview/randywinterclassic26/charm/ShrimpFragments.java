package org.roview.randywinterclassic26.charm;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.HashMap;
import java.util.UUID;
import java.util.function.Supplier;

import com.mojang.serialization.Codec;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentSyncPredicate;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.UUIDUtil;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

import org.roview.randywinterclassic26.RandyWinterClassic26;
import org.roview.randywinterclassic26.item.ModItems;
import org.roview.randywinterclassic26.network.FragmentPayload;

/**
 * The four Shrimp Fragments. Like charms they are never items: each is a permanent mark on the player, shown in the
 * Charms menu and needed for the Shrimp Charm. Every player who damaged a boss gets its fragment when it dies, the
 * first time for them. Anyone offline at that moment gets it when they're next on.
 */
public final class ShrimpFragments {
	/** In menu order: head, shell, legs, tail. */
	public static final List<Item> ALL = List.of(ModItems.SHRIMP_FRAGMENT_HEAD, ModItems.SHRIMP_FRAGMENT_SHELL,
			ModItems.SHRIMP_FRAGMENT_LEGS, ModItems.SHRIMP_FRAGMENT_TAIL);
	/** Which boss gives which. */
	public static final Map<EntityType<?>, Item> BOSSES = Map.of(
			EntityTypes.ENDER_DRAGON, ModItems.SHRIMP_FRAGMENT_HEAD,
			EntityTypes.WITHER, ModItems.SHRIMP_FRAGMENT_SHELL,
			EntityTypes.WARDEN, ModItems.SHRIMP_FRAGMENT_LEGS,
			EntityTypes.ELDER_GUARDIAN, ModItems.SHRIMP_FRAGMENT_TAIL);
	/** How long after joining before an owed fragment arrives, so the animation isn't lost behind the loading screen. */
	private static final int JOIN_DELAY = 60;

	private static final Codec<List<Item>> ITEMS = Identifier.CODEC.listOf().xmap(
			ids -> ids.stream().flatMap(id -> BuiltInRegistries.ITEM.getOptional(id).stream()).toList(),
			items -> items.stream().map(BuiltInRegistries.ITEM::getKey).toList());

	/** The fragments a player has. Kept forever. */
	public static final AttachmentType<List<Item>> FRAGMENTS = AttachmentRegistry.create(RandyWinterClassic26.id("shrimp_fragments"),
			builder -> builder.persistent(ITEMS).copyOnDeath()
					.syncWith(ByteBufCodecs.registry(Registries.ITEM).apply(ByteBufCodecs.list()), AttachmentSyncPredicate.targetOnly()));
	/** On a boss: the players who have damaged it. Saved with it, so restarts don't forget a long fight. */
	private static final AttachmentType<List<UUID>> DAMAGERS = AttachmentRegistry.create(RandyWinterClassic26.id("boss_damagers"),
			builder -> builder.persistent(UUIDUtil.CODEC.listOf()));
	/** On the overworld: fragments owed to players who were offline when their boss died. */
	public static final AttachmentType<Map<UUID, List<Item>>> OWED = AttachmentRegistry.create(RandyWinterClassic26.id("owed_fragments"),
			builder -> builder.persistent(Codec.unboundedMap(UUIDUtil.STRING_CODEC, ITEMS)));

	/** The player whose bed or respawn anchor is blowing up right now; the explosion itself names nobody. */
	private static Player detonator;

	private ShrimpFragments() {
	}

	/** Runs a bed or anchor use, crediting {@code player} with any boss damage it does. */
	public static <T> T detonating(Player player, Supplier<T> use) {
		detonator = player;
		try {
			return use.get();
		} finally {
			detonator = null;
		}
	}

	public static void init() {
		PayloadTypeRegistry.clientboundPlay().register(FragmentPayload.TYPE, FragmentPayload.CODEC);
		ServerLivingEntityEvents.AFTER_DAMAGE.register((entity, source, base, taken, blocked) -> {
			if (!blocked && taken > 0) {
				recordDamage(entity, source);
			}
		});
		// AFTER_DAMAGE leaves out the killing blow.
		ServerLivingEntityEvents.AFTER_DEATH.register(ShrimpFragments::recordDamage);
		// Removal as "killed" covers every boss; the Ender Dragon never goes through the usual death.
		ServerEntityEvents.ENTITY_UNLOAD.register((entity, level) -> {
			if (entity.getRemovalReason() == Entity.RemovalReason.KILLED) {
				reward(level.getServer(), entity);
			}
		});
		ServerTickEvents.END_SERVER_TICK.register(ShrimpFragments::deliverOwed);
	}

	public static List<Item> of(Player player) {
		return player.getAttachedOrElse(FRAGMENTS, List.of());
	}

	public static boolean has(Player player, Item fragment) {
		return of(player).contains(fragment);
	}

	/** Gives the fragment, with its fanfare. Returns false if the player already had it. */
	public static boolean grant(ServerPlayer player, Item fragment) {
		if (has(player, fragment)) {
			return false;
		}
		List<Item> fragments = new ArrayList<>(of(player));
		fragments.add(fragment);
		player.setAttached(FRAGMENTS, List.copyOf(fragments));
		CharmAdvancements.fragment(player);
		DiscordAnnouncer.fragment(player, fragment, fragments.size());
		ServerPlayNetworking.send(player, new FragmentPayload(fragment));
		player.level().playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.TOTEM_USE, SoundSource.PLAYERS, 0.8F, 1.2F);
		player.sendSystemMessage(Component.translatable("gui.randywinterclassic26.fragment_obtained",
				fragment.getName(new ItemStack(fragment))));
		return true;
	}

	private static void recordDamage(LivingEntity boss, DamageSource source) {
		if (!BOSSES.containsKey(boss.getType())) {
			return;
		}
		Entity attacker = source.getEntity();
		if (attacker == null && source.is(DamageTypes.BAD_RESPAWN_POINT)) {
			attacker = detonator;
		}
		// A wolf's bite is its owner's doing.
		if (attacker instanceof OwnableEntity pet && pet.getOwner() != null) {
			attacker = pet.getOwner();
		}
		if (!(attacker instanceof Player player)) {
			return;
		}
		List<UUID> damagers = boss.getAttachedOrElse(DAMAGERS, List.of());
		if (!damagers.contains(player.getUUID())) {
			List<UUID> more = new ArrayList<>(damagers);
			more.add(player.getUUID());
			boss.setAttached(DAMAGERS, List.copyOf(more));
		}
	}

	private static void reward(MinecraftServer server, Entity boss) {
		Item fragment = BOSSES.get(boss.getType());
		if (fragment == null) {
			return;
		}
		for (UUID id : boss.getAttachedOrElse(DAMAGERS, List.of())) {
			ServerPlayer player = server.getPlayerList().getPlayer(id);
			if (player != null) {
				grant(player, fragment);
			} else {
				Map<UUID, List<Item>> owed = new HashMap<>(server.overworld().getAttachedOrElse(OWED, Map.of()));
				List<Item> items = new ArrayList<>(owed.getOrDefault(id, List.of()));
				if (!items.contains(fragment)) {
					items.add(fragment);
					owed.put(id, List.copyOf(items));
					server.overworld().setAttached(OWED, Map.copyOf(owed));
				}
			}
		}
		boss.removeAttached(DAMAGERS);
	}

	private static void deliverOwed(MinecraftServer server) {
		Map<UUID, List<Item>> owed = server.overworld().getAttached(OWED);
		if (owed == null) {
			return;
		}
		for (ServerPlayer player : server.getPlayerList().getPlayers()) {
			List<Item> items = owed.get(player.getUUID());
			if (items != null && player.tickCount >= JOIN_DELAY && player.isAlive()) {
				items.forEach(item -> grant(player, item));
				Map<UUID, List<Item>> rest = new HashMap<>(server.overworld().getAttachedOrElse(OWED, Map.of()));
				rest.remove(player.getUUID());
				server.overworld().setAttached(OWED, Map.copyOf(rest));
			}
		}
	}
}
