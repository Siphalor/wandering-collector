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

import de.siphalor.wanderingcollector.WanderingCollector;
import de.siphalor.wanderingcollector.util.IItemEntity;
import java.util.UUID;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import net.minecraft.core.UUIDUtil;
//- import net.minecraft.nbt.CompoundTag;
//- import net.minecraft.nbt.NbtOps;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityReference;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

@Mixin(ItemEntity.class)
public abstract class MixinItemEntity extends Entity implements IItemEntity {
	@Shadow
	private @Nullable EntityReference<Entity> thrower;

	@Shadow
	private @Nullable UUID target;

	@Unique
	private static final String formerOwnerKey = WanderingCollector.MOD_ID + ":FormerOwner";

	@Unique
	private UUID formerOwner;

	public MixinItemEntity(EntityType<?> type, Level world) {
		super(type, world);
	}

	@Override
	public UUID wanderingCollector$getExplicitThrower() {
		return thrower == null ? null : thrower.getUUID();
	}

	@Override
	public UUID wanderingCollector$getTargettedPlayer() {
		return target;
	}

	@Override
	public UUID wanderingCollector$getFormerOwner() {
		return formerOwner;
	}

	@Override
	public void wanderingCollector$setFormerOwner(UUID playerUuid) {
		this.formerOwner = playerUuid;
	}

	@Inject(method = "readAdditionalSaveData", at = @At("RETURN"))
	//# if MC_VERSION_NUMBER >= 12106
	public void readCustomDataFromTag(ValueInput input, CallbackInfo ci) {
		input.read(formerOwnerKey, UUIDUtil.LENIENT_CODEC).ifPresent(uuid -> formerOwner = uuid);
	}
	//# elif MC_VERSION_NUMBER >= 12105
	//- public void readCustomDataFromTag(CompoundTag tag, CallbackInfo ci) {
	//- 	formerOwner = UUIDUtil.LENIENT_CODEC.parse(
	//- 			registryAccess().createSerializationContext(NbtOps.INSTANCE),
	//- 			tag.get(formerOwnerKey)
	//- 	).result().orElse(null);
	//- }
	//# else
	//- public void readCustomDataFromTag(CompoundTag tag, CallbackInfo ci) {
	//- 	if (tag.hasUUID(formerOwnerKey)) {
	//- 		formerOwner = tag.getUUID(formerOwnerKey);
	//- 	}
	//- }
	//# end

	@Inject(method = "addAdditionalSaveData", at = @At("RETURN"))
	//# if MC_VERSION_NUMBER >= 12106
	public void writeCustomDataFromTag(ValueOutput output, CallbackInfo ci) {
		output.storeNullable(formerOwnerKey, UUIDUtil.LENIENT_CODEC, formerOwner);
	}
	//# elif MC_VERSION_NUMBER >= 12105
	//- public void writeCustomDataFromTag(CompoundTag tag, CallbackInfo ci) {
	//- 	UUIDUtil.LENIENT_CODEC.encodeStart(registryAccess().createSerializationContext(NbtOps.INSTANCE), formerOwner)
	//- 			.result().ifPresent(encoded -> tag.put(formerOwnerKey, encoded));
	//- }
	//# else
	//- public void writeCustomDataFromTag(CompoundTag tag, CallbackInfo ci) {
	//- 	if (formerOwner != null) {
	//- 		tag.putUUID(formerOwnerKey, formerOwner);
	//- 	}
	//- }
	//# end

	@Inject(
			method = "tick",
			at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/item/ItemEntity;discard()V", ordinal = 1)
	)
	public void tickInject(CallbackInfo callbackInfo) {
		WanderingCollector.addStackToOwner((ItemEntity)(Object) this);
	}

	//# if MC_VERSION_NUMBER >= 12106
	@Inject(
			method = "hurtServer",
			at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/item/ItemEntity;discard()V")
	)
	public void onDeathInject(
			ServerLevel serverLevel,
			DamageSource damageSource,
			float amount,
			CallbackInfoReturnable<Boolean> cir
	) {
	//# else
	//- @Inject(
	//- 		method = "hurt",
	//- 		at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/item/ItemEntity;discard()V")
	//- )
	//- public void onDeathInject(DamageSource source, float amount, CallbackInfoReturnable<Boolean> cir) {
	//# end
		WanderingCollector.addStackToOwner((ItemEntity)(Object) this);
	}
}
