package de.siphalor.wanderingcollector.mixin;

import com.llamalad7.mixinextras.sugar.Local;
import de.siphalor.wanderingcollector.util.IItemEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import net.minecraft.util.Prediction;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

@Mixin(LivingEntity.class)
public abstract class MixinLivingEntity extends Entity {
	public MixinLivingEntity(EntityType<?> entityType, Level level) {
		super(entityType, level);
	}

	//# if MC_VERSION_NUMBER >= 12105
		@Inject(
			method = "drop",
			at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/Level;addFreshEntity(Lnet/minecraft/world/entity/Entity;)Z")
	)
	public void onItemDropped(
			ItemStack itemStack,
			//# if MC_VERSION_NUMBER >= 260300
			boolean thrownFromHand,
			Prediction prediction,
			//# else
			//- boolean randomMotion,
			//- boolean retainOwnership,
			//# end
			CallbackInfoReturnable<ItemEntity> cir,
			@Local ItemEntity itemEntity
	) {
		//# if MC_VERSION_NUMBER >= 260300
		if (!thrownFromHand) {
		//# else
		//- if (!retainOwnership) {
		//# end
			((IItemEntity) itemEntity).wanderingCollector$setFormerOwner(getUUID());
		}
	}
	//# end
}
