/*
 * Copyright 2021-2023 Siphalor
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 * http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing,
 * software distributed under the License is distributed on an
 * "AS IS" BASIS, WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND,
 * either express or implied.
 * See the License for the specific language governing
 * permissions and limitations under the License.
 */

package de.siphalor.wanderingcollector.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import de.siphalor.wanderingcollector.util.IMerchantInventory;
import de.siphalor.wanderingcollector.util.IWanderingTraderEntity;
import java.util.List;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.MerchantContainer;
import net.minecraft.world.item.trading.Merchant;
import net.minecraft.world.item.trading.MerchantOffer;
import net.minecraft.world.item.trading.MerchantOffers;

@Mixin(MerchantContainer.class)
public class MixinMerchantInventory implements IMerchantInventory {
	@Unique
	private Player player;

	@Override
	public void wanderingCollector$setPlayer(Player player) {
		this.player = player;
	}

	@WrapOperation(
			method = "updateSellItem",
			at = @At(value = "INVOKE",
					target = "Lnet/minecraft/world/item/trading/Merchant;getOffers()Lnet/minecraft/world/item/trading/MerchantOffers;"
			)
	)
	public MerchantOffers getOffersRedirect(Merchant instance, Operation<MerchantOffers> original) {
		MerchantOffers offers = original.call(instance);
		if (instance instanceof IWanderingTraderEntity && player instanceof ServerPlayer) {
			List<MerchantOffer> playerSpecificOffers
					= ((IWanderingTraderEntity) instance).wanderingCollector$getPlayerSpecificOffers((ServerPlayer) player);
			if (!playerSpecificOffers.isEmpty()) {
				offers = offers.copy();
				offers.addAll(playerSpecificOffers);
			}
		}
		return offers;
	}
}
