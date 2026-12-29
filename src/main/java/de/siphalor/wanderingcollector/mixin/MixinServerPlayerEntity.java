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

//- import com.llamalad7.mixinextras.sugar.Local;
import com.mojang.authlib.GameProfile;
import de.siphalor.wanderingcollector.data.WanderingCollectorPlayerData;
import de.siphalor.wanderingcollector.data.WanderingCollectorPlayerStorage;
//- import de.siphalor.wanderingcollector.util.IItemEntity;
//- import de.siphalor.wanderingcollector.util.IMinecraftServer;
import de.siphalor.wanderingcollector.util.IServerPlayerEntity;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
//- import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
//- import org.spongepowered.asm.mixin.injection.callback.LocalCapture;

//- import net.minecraft.core.BlockPos;
//- import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
//- import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
//- import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
//- import net.minecraft.world.level.storage.ValueOutput;

@Mixin(ServerPlayer.class)
public abstract class MixinServerPlayerEntity extends Player implements IServerPlayerEntity {
	@Shadow
	@Final
	private MinecraftServer server;

	@Unique
	private WanderingCollectorPlayerData playerData;

	//# if MC_VERSION_NUMBER >= 12106
	public MixinServerPlayerEntity(Level level, GameProfile gameProfile) {
		super(level, gameProfile);
	}
	//# else
	//- public MixinServerPlayerEntity(Level world, BlockPos blockPos, float f, GameProfile gameProfile) {
	//- 	super(world, blockPos, f, gameProfile);
	//- }
	//# end


	//# if MC_VERSION_NUMBER >= 12105
	// Moved to MixinLivingEntity
	//# else
	//- @Inject(
	//- 		method = "drop(Lnet/minecraft/world/item/ItemStack;ZZ)Lnet/minecraft/world/entity/item/ItemEntity;",
	//- 		at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/Level;addFreshEntity(Lnet/minecraft/world/entity/Entity;)Z")
	//- )
	//- public void onItemDropped(
	//- 		ItemStack itemStack,
	//- 		boolean randomMotion,
	//- 		boolean retainOwnership,
	//- 		CallbackInfoReturnable<ItemEntity> cir,
	//- 		@Local ItemEntity itemEntity
	//- ) {
	//- 	if (!retainOwnership) {
	//- 		((IItemEntity) itemEntity).wanderingCollector$setFormerOwner(getUUID());
	//- 	}
	//- }
	//# end

	@Inject(method = "restoreFrom", at = @At("RETURN"))
	public void copyFromInject(ServerPlayer other, boolean alive, CallbackInfo callbackInfo) {
		playerData = ((IServerPlayerEntity) other).wanderingCollector$getPlayerData();
	}

	@Inject(method = "readAdditionalSaveData", at = @At("RETURN"))
	public void readCustomDataFromTag(
			//# if MC_VERSION_NUMBER >= 12106
			ValueInput input,
			//# else
			//- CompoundTag input,
			//# end
			CallbackInfo callbackInfo
	) {
		WanderingCollectorPlayerStorage playerStorage = WanderingCollectorPlayerStorage.get(server);
		playerData = playerStorage.get(uuid)
				.orElseGet(() -> {
					var newData = WanderingCollectorPlayerData.readLegacy(input)
							.orElseGet(WanderingCollectorPlayerData::new);
					playerStorage.save(uuid, newData);
					return newData;
				});
	}

	@Override
	public WanderingCollectorPlayerData wanderingCollector$getPlayerData() {
		return playerData;
	}
}
