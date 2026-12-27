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

import com.mojang.authlib.GameProfile;
import de.siphalor.wanderingcollector.LostItemStorage;
import de.siphalor.wanderingcollector.util.IItemEntity;
import de.siphalor.wanderingcollector.util.IServerPlayerEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import org.spongepowered.asm.mixin.injection.callback.LocalCapture;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

@Mixin(ServerPlayer.class)
public abstract class MixinServerPlayerEntity extends Player implements IServerPlayerEntity {
	@Unique
	private LostItemStorage lostItemStorage = new LostItemStorage();

	public MixinServerPlayerEntity(Level world, BlockPos blockPos, float f, GameProfile gameProfile) {
		super(world, blockPos, f, gameProfile);
	}


	@Inject(
			method = "drop(Lnet/minecraft/world/item/ItemStack;ZZ)Lnet/minecraft/world/entity/item/ItemEntity;",
			at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/Level;addFreshEntity(Lnet/minecraft/world/entity/Entity;)Z"),
			locals = LocalCapture.CAPTURE_FAILHARD
	)
	public void onItemDropped(ItemStack itemStack, boolean thrownRandomly, boolean retainOwnership, CallbackInfoReturnable<ItemEntity> cir, ItemEntity itemEntity) {
		if (!retainOwnership) {
			((IItemEntity) itemEntity).wanderingCollector$setFormerOwner(getUUID());
		}
	}

	@Inject(method = "restoreFrom", at = @At("RETURN"))
	public void copyFromInject(ServerPlayer other, boolean alive, CallbackInfo callbackInfo) {
		lostItemStorage = ((IServerPlayerEntity) other).wandering_collector$getLostItemStorage();
	}

	@Inject(method = "readAdditionalSaveData", at = @At("RETURN"))
	public void readCustomDataFromTagInject(CompoundTag tag, CallbackInfo callbackInfo) {
		lostItemStorage.read(tag);
	}

	@Inject(method = "addAdditionalSaveData", at = @At("RETURN"))
	public void writeCustomDataToTagInject(CompoundTag tag, CallbackInfo callbackInfo) {
		lostItemStorage.write(tag);
	}

	@Override
	public LostItemStorage wandering_collector$getLostItemStorage() {
		return lostItemStorage;
	}
}
