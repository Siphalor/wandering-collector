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

package de.siphalor.wanderingcollector.client;

import com.terraformersmc.modmenu.api.ConfigScreenFactory;
import com.terraformersmc.modmenu.api.ModMenuApi;
import de.siphalor.tweed5.coat.bridge.api.ConfigScreenCreateParams;
import de.siphalor.tweed5.coat.bridge.api.TweedCoatBridgeExtension;
import de.siphalor.tweed5.coat.bridge.api.TweedCoatMappers;
import de.siphalor.wanderingcollector.WanderingCollector;
import de.siphalor.wanderingcollector.config.WCConfig;
import java.util.Arrays;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;

import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
//- import net.minecraft.resources.ResourceLocation;

@Environment(EnvType.CLIENT)
public class WCModMenu implements ModMenuApi {
	private static boolean mappersRegistered;

	@Override
	public ConfigScreenFactory<?> getModConfigScreenFactory() {
		return parent -> {
			TweedCoatBridgeExtension bridge = WanderingCollector.configHelper.configContainer()
					.extension(TweedCoatBridgeExtension.class)
					.orElseThrow(() -> new IllegalStateException("Missing Tweed Coat bridge"));
			if (!mappersRegistered) {
				Arrays.asList(
						TweedCoatMappers.booleanCheckboxMapper(),
						TweedCoatMappers.integerTextMapper(),
						TweedCoatMappers.floatTextMapper(),
						TweedCoatMappers.stringTextMapper(),
						TweedCoatMappers.convertingTextMapper(
								//# if MC_VERSION_NUMBER >= 12111
								Identifier.class,
								Identifier::toString,
								Identifier::parse
								//# else
								//- ResourceLocation.class,
								//- ResourceLocation::toString,
								//- //# if MC_VERSION_NUMBER >= 12100
								//- ResourceLocation::parse
								//- //# else
								//- ResourceLocation::new
								//- //# end
								//# end
						),
						TweedCoatMappers.enumCycleButtonMapper(),
						TweedCoatMappers.compoundCategoryMapper()
				).forEach(bridge::addMapper);
				mappersRegistered = true;
			}
			return bridge.createConfigScreen(ConfigScreenCreateParams.<WCConfig>builder()
					.rootEntry(WanderingCollector.configHelper.configContainer().rootEntry())
					.currentValue(WanderingCollector.config)
					.defaultValue(new WCConfig())
					.title(Component.translatable("wandering_collector.config"))
					.translationKeyPrefix("wandering_collector.config")
					.saveHandler(WanderingCollector.configHelper::writeConfigInConfigDirectory)
					.build());
		};
	}
}
