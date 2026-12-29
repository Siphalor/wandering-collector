package de.siphalor.wanderingcollector.mixin;

import de.siphalor.wanderingcollector.data.WanderingCollectorPlayerStorage;
import de.siphalor.wanderingcollector.util.IMinecraftServer;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import net.minecraft.core.RegistryAccess;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.storage.LevelStorageSource;

@Mixin(MinecraftServer.class)
public abstract class MixinMinecraftServer implements IMinecraftServer {
	@Shadow
	@Final
	protected LevelStorageSource.LevelStorageAccess storageSource;

	@Shadow
	public abstract RegistryAccess.Frozen registryAccess();

	@Unique
	private WanderingCollectorPlayerStorage playerStorage;

	@Inject(method = "<init>", at = @At("RETURN"))
	public void init(CallbackInfo ci) {
		playerStorage = new WanderingCollectorPlayerStorage(
				storageSource,
				registryAccess()
		);
	}

	@Override
	public WanderingCollectorPlayerStorage wanderingCollector$getPlayerStorage() {
		return playerStorage;
	}
}
