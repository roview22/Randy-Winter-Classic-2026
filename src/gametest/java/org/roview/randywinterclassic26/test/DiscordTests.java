package org.roview.randywinterclassic26.test;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import com.google.gson.JsonObject;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;

import org.roview.randywinterclassic26.charm.Charm;
import org.roview.randywinterclassic26.charm.CharmRarity;
import org.roview.randywinterclassic26.charm.DiscordAnnouncer;
import org.roview.randywinterclassic26.charm.ShrimpFragments;
import org.roview.randywinterclassic26.item.ModItems;

/**
 * Discord announcements. The announcer's settings are global, so everything is one sequential test, and messages are
 * filtered by this test's own player name (other tests in the batch also earn advancements).
 */
public class DiscordTests {
	private static List<String> texts(List<JsonObject> sent, String name) {
		List<String> out = new ArrayList<>();
		for (JsonObject payload : sent) {
			payload.getAsJsonArray("embeds").forEach(embed -> {
				String text = embed.getAsJsonObject().get("description").getAsString();
				if (text.contains(name)) {
					out.add(text);
				}
			});
		}
		return out;
	}

	@GameTest(maxTicks = 100)
	public void announcementsFollowTheSettings(GameTestHelper helper) {
		List<JsonObject> sent = Collections.synchronizedList(new ArrayList<>());
		ServerPlayer player = TestSupport.survivalPlayer(helper);
		String name = player.getName().getString();
		try {
			// Off: nothing is sent, however much is earned (control).
			DiscordAnnouncer.configureForTest(null, sent::add);
			Charm.learn(player, ModItems.KEEPSAKE_CHARM);
			helper.assertTrue(texts(sent, name).isEmpty(), "nothing is sent when announcing is off");
			Charm.forget(player, ModItems.KEEPSAKE_CHARM);
			player.getAdvancements().revoke(player.level().getServer().getAdvancements().get(org.roview.randywinterclassic26.charm.CharmAdvancements.id(ModItems.KEEPSAKE_CHARM)), "obtained");

			// On, Rare and above: a Common is quiet, a Rare is announced once, with its name and rarity colour.
			DiscordAnnouncer.configureForTest(DiscordAnnouncer.testConfig("https://discord.com/api/webhooks/1/x", CharmRarity.RARE), sent::add);
			Charm.learn(player, ModItems.MAGNET_CHARM);
			helper.assertTrue(texts(sent, name).isEmpty(), "a Common charm is not announced: " + texts(sent, name));
			Charm.learn(player, ModItems.KEEPSAKE_CHARM);
			List<String> got = texts(sent, name);
			helper.assertTrue(got.size() == 1 && got.get(0).contains("Keepsake") && got.get(0).contains("Rare"), "a Rare charm is announced once by name: " + got);
			JsonObject payload = sent.get(sent.size() - 1);
			helper.assertTrue(payload.getAsJsonObject("allowed_mentions").getAsJsonArray("parse").isEmpty(), "mentions are switched off");
			helper.assertTrue(payload.getAsJsonArray("embeds").get(0).getAsJsonObject().get("color").getAsInt() == CharmRarity.RARE.color(), "rarity colour");
			Charm.learn(player, ModItems.KEEPSAKE_CHARM);
			helper.assertTrue(texts(sent, name).size() == 1, "learning it again announces nothing");

			// Joining again catches up on advancements without announcing them.
			sent.clear();
			ServerPlayer again = TestSupport.rejoin(helper, player);
			helper.assertTrue(texts(sent, name).isEmpty(), "a relog announces nothing: " + texts(sent, name));
			player = again;

			// Pure charms, fragments and notches are always announced, whatever the rarity setting: each one by name.
			DiscordAnnouncer.configureForTest(DiscordAnnouncer.testConfig("https://discord.com/api/webhooks/1/x", CharmRarity.MYTHIC), sent::add);
			Charm.learn(player, ModItems.MAGNET_CHARM);
			Charm.purify(player, ModItems.MAGNET_CHARM);
			got = texts(sent, name);
			helper.assertTrue(got.size() == 1 && got.get(0).contains("Magnet") && got.get(0).contains("(1/21)"), "a Pure charm is announced: " + got);
			Charm.learn(player, ModItems.FEATHER_CHARM);
			Charm.purify(player, ModItems.FEATHER_CHARM);
			got = texts(sent, name);
			helper.assertTrue(got.size() == 2 && got.get(1).contains("Feather") && got.get(1).contains("(2/21)"), "so is the next: " + got);

			sent.clear();
			for (var fragment : ShrimpFragments.ALL) {
				ShrimpFragments.grant(player, fragment);
				ShrimpFragments.grant(player, fragment);
			}
			got = texts(sent, name);
			helper.assertTrue(got.size() == 5 && got.get(0).contains("(1/4)") && got.get(3).contains("(4/4)") && got.get(4).contains("all four"),
					"every fragment once, then all four: " + got);

			sent.clear();
			for (var cost : Charm.UNLOCK_COSTS) {
				player.getInventory().add(new ItemStack(cost));
				helper.assertTrue(Charm.tryUnlockNotch(player, cost), "notch with " + cost);
			}
			got = texts(sent, name);
			helper.assertTrue(got.size() == 9 && got.get(0).contains("(2/9)") && got.get(7).contains("(9/9)") && got.get(8).contains("all 9"),
					"every notch, then all nine: " + got);

			// Everything: a Common is announced too.
			sent.clear();
			DiscordAnnouncer.configureForTest(DiscordAnnouncer.testConfig("https://discord.com/api/webhooks/1/x", CharmRarity.COMMON), sent::add);
			Charm.learn(player, ModItems.QUIVER_CHARM);
			got = texts(sent, name);
			helper.assertTrue(got.size() == 1 && got.get(0).contains("Quiver"), "Common announced when the minimum is Common: " + got);
		} finally {
			DiscordAnnouncer.configureForTest(null, null);
			TestSupport.remove(player);
		}
		helper.succeed();
	}

	@GameTest(maxTicks = 60)
	public void removeAllTakesEveryCharmAway(GameTestHelper helper) {
		ServerPlayer player = TestSupport.survivalPlayer(helper);
		ModItems.CHARMS.forEach(charm -> Charm.learn(player, charm));
		ModItems.PURE_FLOWERS.keySet().forEach(charm -> Charm.purify(player, charm));
		TestSupport.equip(player, ModItems.MAGNET_CHARM, ModItems.KEEPSAKE_CHARM);
		helper.assertTrue(Charm.collection(player).size() > 50 && Charm.equipped(player).size() == 2, "control: has charms");
		helper.assertTrue(Charm.isPure(player, ModItems.MAGNET_CHARM), "control: some are pure");
		Charm.forgetAll(player);
		helper.assertTrue(Charm.collection(player).isEmpty(), "collection empty: " + Charm.collection(player));
		helper.assertTrue(Charm.equipped(player).isEmpty(), "nothing worn");
		helper.assertFalse(Charm.isPure(player, ModItems.MAGNET_CHARM), "nothing pure");
		helper.assertTrue(Charm.capacity(player) == Charm.NOTCHES, "notches stay");
		TestSupport.remove(player);
		helper.succeed();
	}
}
