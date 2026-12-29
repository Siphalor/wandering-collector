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

//- import com.mojang.datafixers.util.Pair;
import com.mojang.serialization.Codec;
//- import com.mojang.serialization.DataResult;
//- import com.mojang.serialization.MapCodec;
import de.siphalor.wanderingcollector.*;
import de.siphalor.wanderingcollector.data.WanderingCollectorPlayerData;
import de.siphalor.wanderingcollector.data.WanderingCollectorPlayerStorage;
import de.siphalor.wanderingcollector.util.IServerPlayerEntity;
import de.siphalor.wanderingcollector.util.IWanderingTraderEntity;
import java.util.*;
import java.util.function.Function;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import net.minecraft.core.UUIDUtil;
//- import net.minecraft.nbt.CompoundTag;
//- import net.minecraft.nbt.ListTag;
//- import net.minecraft.nbt.NbtOps;
//- import net.minecraft.nbt.Tag;
//- import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
//# if MC_VERSION_NUMBER >= 12111
import net.minecraft.world.entity.npc.villager.AbstractVillager;
import net.minecraft.world.entity.npc.wanderingtrader.WanderingTrader;
//# else
//- import net.minecraft.world.entity.npc.AbstractVillager;
//- import net.minecraft.world.entity.npc.WanderingTrader;
//# end
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.trading.ItemCost;
import net.minecraft.world.item.trading.Merchant;
import net.minecraft.world.item.trading.MerchantOffer;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

@Mixin(WanderingTrader.class)
public abstract class MixinWanderingTraderEntity extends AbstractVillager implements Merchant, IWanderingTraderEntity {
	//# if MC_VERSION_NUMBER >= 12005
	@Unique
	private static final Codec<Map<UUID, List<MerchantOffer>>> PLAYER_SPECIFIC_TRADES_CODEC = Codec.unboundedMap(
			UUIDUtil.STRING_CODEC,
			Codec.list(MerchantOffer.CODEC)
	).xmap(HashMap::new, Function.identity());
	//# end

	@Unique
	private Map<UUID, List<MerchantOffer>> playerSpecificTrades = new HashMap<>();

	public MixinWanderingTraderEntity(EntityType<? extends AbstractVillager> entityType, Level world) {
		super(entityType, world);
	}

	@Override
	public List<MerchantOffer> wanderingCollector$getPlayerSpecificOffers(ServerPlayer player) {
		List<MerchantOffer> offers = playerSpecificTrades.get(player.getUUID());
		if (offers != null) {
			return offers;
		}

		WanderingCollectorPlayerData playerData = ((IServerPlayerEntity) player).wanderingCollector$getPlayerData();
		if (playerData.isEmpty() || WanderingCollector.config.buyBackTrades <= 0) {
			offers = Collections.emptyList();
		} else {
			offers = new ArrayList<>(WanderingCollector.config.buyBackTrades);
			Collection<ItemStack> buyBacks = playerData.poll(WanderingCollector.config.buyBackTrades);
			for (ItemStack stack : buyBacks) {
				ItemStack priceStack = WanderingCollector.config.defaultPrices.getPriceStack(stack);
				offers.add(new MerchantOffer(
						//# if MC_VERSION_NUMBER >= 12005
						new ItemCost(priceStack.getItem(), priceStack.getCount()),
						//# else
						//- priceStack,
						//# end
						stack,
						1,
						1,
						1F
				));
			}
			if (!buyBacks.isEmpty()) {
				WanderingCollectorPlayerStorage.get(player.level().getServer()).save(player.getUUID(), playerData);
			}
		}
		playerSpecificTrades.put(player.getUUID(), offers);
		return offers;
	}

	@Inject(method = "readAdditionalSaveData", at = @At("RETURN"))
	//# if MC_VERSION_NUMBER >= 12106
	public void readCustomData(ValueInput input, CallbackInfo callbackInfo) {
		// TODO: check codec
		playerSpecificTrades = input.read(WanderingCollector.PLAYER_SPECIFIC_TRADES, PLAYER_SPECIFIC_TRADES_CODEC)
				.orElse(Collections.emptyMap());
	}
	//# elif MC_VERSION_NUMBER >= 12005
	//- public void readCustomDataFromTag(CompoundTag tag, CallbackInfo callbackInfo) {
	//- 	playerSpecificTrades = Optional.ofNullable(tag.get(WanderingCollector.PLAYER_SPECIFIC_TRADES))
	//- 			.map(tradesTag -> PLAYER_SPECIFIC_TRADES_CODEC.decode(registryAccess().createSerializationContext(NbtOps.INSTANCE), tradesTag))
	//- 			.flatMap(DataResult::result)
	//- 			.map(Pair::getFirst)
	//- 			.orElse(Collections.emptyMap());
	//- }
	//# else
	//- public void readCustomDataFromTag(CompoundTag tag, CallbackInfo callbackInfo) {
	//- 	playerSpecificTrades.clear();
	//- 	if (tag.contains(WanderingCollector.PLAYER_SPECIFIC_TRADES, 10)) {
	//- 		CompoundTag compound = tag.getCompound(WanderingCollector.PLAYER_SPECIFIC_TRADES);
	//- 		for (String key : compound.getAllKeys()) {
	//- 			if (compound.contains(key, 9)) {
	//- 				ListTag list = compound.getList(key, 10);
	//- 				ArrayList<MerchantOffer> offers = new ArrayList<>(list.size());
	//- 				for (Tag tradeTag : list) {
	//- 					offers.add(new MerchantOffer((CompoundTag) tradeTag));
	//- 				}
	//- 				playerSpecificTrades.put(UUID.fromString(key), offers);
	//- 			}
	//- 		}
	//- 	}
	//- }
	//# end

	@Inject(method = "addAdditionalSaveData", at = @At("RETURN"))
	//# if MC_VERSION_NUMBER >= 12106
	public void writeCustomData(ValueOutput output, CallbackInfo callbackInfo) {
		output.store(WanderingCollector.PLAYER_SPECIFIC_TRADES, PLAYER_SPECIFIC_TRADES_CODEC, playerSpecificTrades);
	}
	//# elif MC_VERSION_NUMBER >= 12005
	//- public void writeCustomDataToTag(CompoundTag tag, CallbackInfo callbackInfo) {
	//- 	tag.put(
	//- 			WanderingCollector.PLAYER_SPECIFIC_TRADES,
	//- 			PLAYER_SPECIFIC_TRADES_CODEC.encodeStart(
	//- 					registryAccess().createSerializationContext(NbtOps.INSTANCE),
	//- 					playerSpecificTrades
	//- 			).result().orElseThrow()
	//- 	);
	//- }
	//# else
	//- public void writeCustomDataToTag(CompoundTag tag, CallbackInfo callbackInfo) {
	//- 	CompoundTag compound = new CompoundTag();
	//- 	for (Map.Entry<UUID, List<MerchantOffer>> entry : playerSpecificTrades.entrySet()) {
	//- 		if (entry.getValue().isEmpty()) {
	//- 			continue;
	//- 		}
	//- 		ListTag list = new ListTag();
	//- 		for (MerchantOffer tradeOffer : entry.getValue()) {
	//- 			list.add(tradeOffer.createTag());
	//- 		}
	//- 		compound.put(entry.getKey().toString(), list);
	//- 	}
	//- 	tag.put(WanderingCollector.PLAYER_SPECIFIC_TRADES, compound);
	//- }
	//# end
}
