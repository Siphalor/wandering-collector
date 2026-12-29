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

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import de.siphalor.wanderingcollector.util.IMerchantInventory;
import de.siphalor.wanderingcollector.util.IWanderingTraderEntity;
import java.util.List;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.inventory.MerchantContainer;
import net.minecraft.world.inventory.MerchantMenu;
import net.minecraft.world.item.trading.Merchant;
import net.minecraft.world.item.trading.MerchantOffer;
import net.minecraft.world.item.trading.MerchantOffers;

@Mixin(MerchantMenu.class)
public abstract class MixinMerchantScreenHandler extends AbstractContainerMenu {
	@Shadow @Final private MerchantContainer tradeContainer;

	@Shadow @Final private Merchant trader;

	protected MixinMerchantScreenHandler(@Nullable MenuType<?> type, int syncId) {
		super(type, syncId);
	}

	@Inject(method = "<init>(ILnet/minecraft/world/entity/player/Inventory;Lnet/minecraft/world/item/trading/Merchant;)V", at = @At("RETURN"))
	public void onInit(int syncId, Inventory playerInventory, Merchant merchant, CallbackInfo callbackInfo) {
		((IMerchantInventory) tradeContainer).wanderingCollector$setPlayer(playerInventory.player);
	}

	@WrapMethod(method = "getOffers")
	public MerchantOffers getOffers(Operation<MerchantOffers> original) {
		MerchantOffers offers = original.call();
		if (trader instanceof IWanderingTraderEntity && trader.getTradingPlayer() instanceof ServerPlayer) {
			List<MerchantOffer> playerSpecificOffers
					= ((IWanderingTraderEntity) trader).wanderingCollector$getPlayerSpecificOffers((ServerPlayer) trader.getTradingPlayer());
			if (!playerSpecificOffers.isEmpty()) {
				offers = offers.copy();
				offers.addAll(playerSpecificOffers);
			}
		}
		return offers;
	}
}
