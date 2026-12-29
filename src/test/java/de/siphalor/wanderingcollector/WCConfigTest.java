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

import de.siphalor.tweed5.core.api.container.ConfigContainer;
import de.siphalor.tweed5.defaultextensions.validation.api.ValidationExtension;
import de.siphalor.tweed5.serde.extension.api.ReadWriteExtension;
import de.siphalor.tweed5.serde.hjson.HjsonSerde;
import de.siphalor.tweed5.serde.hjson.HjsonWriter;
import de.siphalor.tweed5.serde_api.api.TweedDataReader;
import de.siphalor.tweed5.serde_api.api.TweedDataWriter;
import de.siphalor.tweed5.weaver.pojo.api.TweedPojoWeaver;
import de.siphalor.wanderingcollector.config.ItemIdRegistryValidator;
import de.siphalor.wanderingcollector.config.WCConfig;
import de.siphalor.wanderingcollector.data.WanderingCollectorPlayerData;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import net.minecraft.SharedConstants;
import net.minecraft.resources.Identifier;
//- import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.Bootstrap;

import static org.assertj.core.api.Assertions.assertThat;

class WCConfigTest {
	private ConfigContainer<WCConfig> container;
	private HjsonSerde serde;

	@BeforeEach
	void setUp() {
		SharedConstants.tryDetectVersion();
		Bootstrap.bootStrap();
		container = TweedPojoWeaver.forClass(WCConfig.class).weave();
		container.initialize();
		serde = new HjsonSerde(new HjsonWriter.Options());
	}

	@Test
	void readsLegacyHjsonAndRetainsDefaultsForMissingFields() throws Exception {
		WCConfig config = read("""
				{
				  include-dropped-stacks: true
				  max-lost-stack-amount: 17
				  offer-creation: OLDEST
				  default-prices: {
				    min-price: 12
				    price-item: minecraft:diamond
				    min-price-scale: 0.6
				  }
				}
				""");
		assertThat(config.includeDroppedStacks).isTrue();
		assertThat(config.maxLostStackAmount).isEqualTo(17);
		assertThat(config.offerCreation).isEqualTo(WanderingCollectorPlayerData.PollMode.OLDEST);
		assertThat(config.buyBackTrades).isEqualTo(2);
		assertThat(config.defaultPrices.minPrice).isEqualTo(12);
		assertThat(config.defaultPrices.maxPrice).isEqualTo(64);
		assertThat(config.defaultPrices.priceItem).isEqualTo(createId("minecraft", "diamond"));
		assertThat(config.defaultPrices.minPriceScale).isEqualTo(0.6f);
	}

	@Test
	void roundTripsCustomizedValues() throws Exception {
		WCConfig config = new WCConfig();
		config.maxLostStackAmount = 4;
		config.defaultPrices.minPrice = 7;
		config.defaultPrices.priceItem = createId("minecraft", "gold_ingot");
		ByteArrayOutputStream output = new ByteArrayOutputStream();
		try (TweedDataWriter writer = serde.createWriter(output)) {
			container.rootEntry().apply(ReadWriteExtension.write(writer, config));
		}
		WCConfig loaded = read(output.toString(StandardCharsets.UTF_8));
		assertThat(loaded.maxLostStackAmount).isEqualTo(4);
		assertThat(loaded.defaultPrices.minPrice).isEqualTo(7);
		assertThat(loaded.defaultPrices.priceItem).isEqualTo(createId("minecraft", "gold_ingot"));
	}

	@Test
	void validatesRangesAndItemIdentifiers() {
		WCConfig config = new WCConfig();
		assertThat(container.rootEntry().call(ValidationExtension.validate(config)).issuesByPath()).isEmpty();
		config.maxLostStackAmount = -1;
		config.buyBackTrades = -1;
		config.defaultPrices.minPrice = 0;
		config.defaultPrices.maxPrice = 65;
		config.defaultPrices.minPriceScale = 1.1f;
		config.defaultPrices.priceItem = createId("not", "valid");
		assertThat(container.rootEntry().call(ValidationExtension.validate(config)).issuesByPath()).hasSize(6);
	}

	private WCConfig read(String input) throws Exception {
		ItemIdRegistryValidator.deferRegistryLookup = true;
		try (TweedDataReader reader = serde.createReader(new ByteArrayInputStream(input.getBytes(StandardCharsets.UTF_8)))) {
			return container.rootEntry().call(ReadWriteExtension.read(reader)).value();
		} finally {
			ItemIdRegistryValidator.deferRegistryLookup = false;
		}
	}

	//# if MC_VERSION_NUMBER >= 12111
	private static Identifier createId(String namespace, String path) {
		return Identifier.fromNamespaceAndPath(namespace, path);
	}
	//# elif MC_VERSION_NUMBER >= 12100
	//- private static ResourceLocation createId(String namespace, String path) {
	//- 	return ResourceLocation.fromNamespaceAndPath(namespace, path);
	//- }
	//# else
	//- private static ResourceLocation createId(String namespace, String path) {
	//- 	return createId(namespace, path);
	//- }
	//# end
}
