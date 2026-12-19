package org.roview.randywinterclassic26.mixin;

import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.trading.MerchantOffer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import org.roview.randywinterclassic26.item.ModItems;
import org.roview.randywinterclassic26.power.CommonPowers;

/** Trader Totem: an extra discount on every trade, on top of reputation and Hero of the Village. */
@Mixin(Villager.class)
abstract class VillagerMixin {
	@Inject(method = "updateSpecialPrices", at = @At("TAIL"))
	private void randywinterclassic26$traderDiscount(Player player, CallbackInfo ci) {
		if (!CommonPowers.wears(player, ModItems.TRADER_TOTEM)) {
			return;
		}
		for (MerchantOffer offer : ((Villager) (Object) this).getOffers()) {
			int cut = (int) Math.floor(CommonPowers.TRADER_DISCOUNT * offer.getBaseCostA().getCount());
			offer.addToSpecialPriceDiff(-Math.max(cut, 1));
		}
	}
}
