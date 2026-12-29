package de.siphalor.wanderingcollector.data;

import de.siphalor.wanderingcollector.WanderingCollector;
import de.siphalor.wanderingcollector.util.IMinecraftServer;
import java.io.File;
import java.lang.ref.Reference;
import java.lang.ref.WeakReference;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtAccounter;
import net.minecraft.nbt.NbtIo;
//- import net.minecraft.nbt.NbtOps;
import net.minecraft.server.MinecraftServer;
//- import net.minecraft.server.players.NameAndId;
import net.minecraft.world.level.storage.LevelResource;
import net.minecraft.world.level.storage.LevelStorageSource;

public class WanderingCollectorPlayerStorage {
	private static final Logger LOGGER = LoggerFactory.getLogger(WanderingCollectorPlayerStorage.class);
	private final Path playerDir;
	private final HolderLookup.Provider lookup;
	private final Map<UUID, WeakReference<WanderingCollectorPlayerData>> playerDataCache = new HashMap<>();

	public static WanderingCollectorPlayerStorage get(MinecraftServer server) {
		return ((IMinecraftServer) server).wanderingCollector$getPlayerStorage();
	}

	public WanderingCollectorPlayerStorage(
			LevelStorageSource.LevelStorageAccess levelAccess,
			HolderLookup.Provider lookup
	) {
		playerDir = levelAccess.getLevelPath(new LevelResource(WanderingCollector.MOD_ID + "/player/data"));
		playerDir.toFile().mkdirs();
		if (!playerDir.toFile().isDirectory()) {
			LOGGER.error("Could not create player data directory");
		}
		this.lookup = lookup;
	}

	public Optional<WanderingCollectorPlayerData> get(UUID uuid) {
		Optional<WanderingCollectorPlayerData> cached = Optional.ofNullable(playerDataCache.get(uuid))
				.map(Reference::get);
		if (cached.isPresent()) {
			return cached;
		}

		File file = getPlayerDataFile(uuid);
		if (!file.isFile()) {
			return Optional.empty();
		}
		try {
			CompoundTag tag = NbtIo.readCompressed(file.toPath(), NbtAccounter.unlimitedHeap());
			WanderingCollectorPlayerData data = WanderingCollectorPlayerData.read(tag, lookup);
			playerDataCache.put(uuid, new WeakReference<>(data));
			return Optional.of(data);
		} catch (Exception e) {
			LOGGER.error("Failed to read Wandering Collector player data for {}", uuid, e);
			try {
				Files.copy(file.toPath(), getPlayerDataBackupFile(uuid).toPath());
			} catch (Exception e2) {
				LOGGER.warn("Failed to create backup of Wandering Collector player data for {}", uuid, e2);
			}
		}
		return Optional.empty();
	}

	public void save(UUID uuid, WanderingCollectorPlayerData data) {
		playerDataCache.compute(uuid, (key, existingRef) -> {
			if (existingRef == null || existingRef.get() == null) {
				return new WeakReference<>(data);
			} else if (existingRef.get() == data) {
				return existingRef;
			} else {
				throw new IllegalStateException("Encountered mismatching player data for " + uuid);
			}
		});

		File file = getPlayerDataFile(uuid);
		try {
			NbtIo.writeCompressed(data.toNbt(lookup), file.toPath());
		} catch (Exception e) {
			LOGGER.error("Failed to write Wandering Collector player data for {}", uuid, e);
		}
	}

	private File getPlayerDataFile(UUID uuid) {
		return playerDir.resolve("./" + uuid + ".dat").toFile();
	}

	private File getPlayerDataBackupFile(UUID uuid) {
		return playerDir.resolve("./" + uuid + ".dat.bak").toFile();
	}
}
