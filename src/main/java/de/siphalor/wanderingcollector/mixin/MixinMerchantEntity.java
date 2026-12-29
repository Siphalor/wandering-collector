package de.siphalor.wanderingcollector.mixin;

import de.siphalor.wanderingcollector.util.IWanderingTraderEntity;
import java.util.List;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.trading.Merchant;
import net.minecraft.world.item.trading.MerchantOffer;
import net.minecraft.world.item.trading.MerchantOffers;

@Mixin(Merchant.class)
public interface MixinMerchantEntity {
	@ModifyVariable(
			method = "openTradingScreen",
			at = @At(value = "INVOKE_ASSIGN", target = "Lnet/minecraft/world/item/trading/Merchant;getOffers()Lnet/minecraft/world/item/trading/MerchantOffers;")
	)
	default MerchantOffers appendPlayerSpecificOffersOnOpen(
			MerchantOffers offers,
			Player player
	) {
		if (this instanceof IWanderingTraderEntity && player instanceof ServerPlayer) {
			List<MerchantOffer> playerSpecificOffers
					= ((IWanderingTraderEntity) this).wanderingCollector$getPlayerSpecificOffers((ServerPlayer) player);
			if (!playerSpecificOffers.isEmpty()) {
				offers = offers.copy();
				offers.addAll(playerSpecificOffers);
			}
		}
		return offers;
	}
}
