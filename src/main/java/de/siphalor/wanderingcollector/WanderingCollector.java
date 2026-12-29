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

package de.siphalor.wanderingcollector;

import de.siphalor.tweed5.coat.bridge.api.TweedCoatBridgeExtension;
import de.siphalor.tweed5.commentloaderextension.api.CommentLoaderExtension;
import de.siphalor.tweed5.core.api.container.ConfigContainer;
import de.siphalor.tweed5.fabric.helper.api.FabricConfigCommentLoader;
import de.siphalor.tweed5.fabric.helper.api.FabricConfigContainerHelper;
import de.siphalor.tweed5.serde.hjson.HjsonCommentType;
import de.siphalor.tweed5.serde.hjson.HjsonSerde;
import de.siphalor.tweed5.serde.hjson.HjsonWriter;
import de.siphalor.tweed5.weaver.pojo.api.TweedPojoWeaver;
import de.siphalor.wanderingcollector.config.ItemIdRegistryValidator;
import de.siphalor.wanderingcollector.config.WCConfig;
import de.siphalor.wanderingcollector.data.WanderingCollectorPlayerData;
import de.siphalor.wanderingcollector.data.WanderingCollectorPlayerStorage;
import de.siphalor.wanderingcollector.util.IItemEntity;
import java.util.Optional;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.loader.api.FabricLoader;
import org.apache.logging.log4j.Level;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.jetbrains.annotations.NotNull;

import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
//- import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;

public class WanderingCollector implements ModInitializer {

    public static Logger LOGGER = LogManager.getLogger();

    public static final String MOD_ID = "wandering_collector";
    public static final String MOD_NAME = "Wandering Collector";

	public static FabricConfigContainerHelper<WCConfig> configHelper;
	public static WCConfig config = new WCConfig();

    public static final String LOST_STACKS_KEY = MOD_ID + ":" + "lost_stacks";
    public static final String PLAYER_SPECIFIC_TRADES = MOD_ID + ":" + "player_specific_trades";

	public static final TagKey<Item> DENY_TAG = TagKey.create(Registries.ITEM, createId("deny"));

	//# if MC_VERSION_NUMBER >= 12111
	public static @NotNull Identifier createId(String path) {
		return Identifier.fromNamespaceAndPath(MOD_ID, path);
	}
	//# else
	//- public static @NotNull ResourceLocation createId(String path) {
	//- 	//# if MC_VERSION_NUMBER >= 12100
	//- 	return ResourceLocation.fromNamespaceAndPath(MOD_ID, path);
	//- 	//# else
	//- 	return new ResourceLocation(MOD_ID, path);
	//- 	//# end
	//- }
	//# end

	@Override
    public void onInitialize() {
		TweedPojoWeaver<WCConfig> weaver = TweedPojoWeaver.forClass(WCConfig.class)
				.withExtension(CommentLoaderExtension.class);
		if (FabricLoader.getInstance().getEnvironmentType() == EnvType.CLIENT) {
			weaver.withExtension(TweedCoatBridgeExtension.class);
		}
		ConfigContainer<WCConfig> container = weaver.weave();
		FabricConfigCommentLoader.builder()
				.configContainer(container)
				.modId(MOD_ID)
				.prefix(MOD_ID + ".config")
				.suffix(".description")
				.build()
				.loadCommentsFromLanguageFile("en_us");
		container.initialize();
		configHelper = FabricConfigContainerHelper.create(container,
				new HjsonSerde(new HjsonWriter.Options().multilineCommentType(HjsonCommentType.SLASHES)), MOD_ID);
		ItemIdRegistryValidator.deferRegistryLookup = true;
		try {
			config = configHelper.readConfigInConfigDirectory();
		} finally {
			ItemIdRegistryValidator.deferRegistryLookup = false;
		}
		configHelper.writeConfigInConfigDirectory(config);
    }

	public static void log(Level level, String message){
        LOGGER.log(level, "[{}] {}", MOD_NAME, message);
    }


	public static void addStackToOwner(ItemEntity item) {
		MinecraftServer server = item.level().getServer();
		if (server == null) {
			return;
		} else if (config.maxLostStackAmount <= 0 || item.getItem().is(DENY_TAG)) {
			return;
		}

		Optional.ofNullable(((IItemEntity) item).wanderingCollector$getExplicitThrower())
				.filter(uuid -> config.includeDroppedStacks)
				.or(() -> Optional.ofNullable(((IItemEntity) item).wanderingCollector$getTargettedPlayer()))
				.or(() -> Optional.ofNullable(((IItemEntity) item).wanderingCollector$getFormerOwner()))
				.ifPresent(ownerUuid -> {
					var playerStorage = WanderingCollectorPlayerStorage.get(server);
					var data = playerStorage.get(ownerUuid).orElseGet(WanderingCollectorPlayerData::new);
					data.add(item.getItem());
					playerStorage.save(ownerUuid, data);
				});
	}
}
