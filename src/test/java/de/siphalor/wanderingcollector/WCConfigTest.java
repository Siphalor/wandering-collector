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
import de.siphalor.wanderingcollector.util.ConfigRegistryConstraint;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class WCConfigTest {
	private ConfigContainer<WCConfig> container;
	private HjsonSerde serde;

	@BeforeEach
	void setUp() {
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
		assertTrue(config.includeDroppedStacks);
		assertEquals(17, config.maxLostStackAmount);
		assertEquals(LostItemStorage.PollMode.OLDEST, config.offerCreation);
		assertEquals(2, config.buyBackTrades);
		assertEquals(12, config.defaultPrices.minPrice);
		assertEquals(64, config.defaultPrices.maxPrice);
		assertEquals("minecraft:diamond", config.defaultPrices.priceItem);
		assertEquals(0.6f, config.defaultPrices.minPriceScale);
	}

	@Test
	void roundTripsCustomizedValues() throws Exception {
		WCConfig config = new WCConfig();
		config.maxLostStackAmount = 4;
		config.defaultPrices.minPrice = 7;
		config.defaultPrices.priceItem = "minecraft:gold_ingot";
		ByteArrayOutputStream output = new ByteArrayOutputStream();
		try (TweedDataWriter writer = serde.createWriter(output)) {
			container.rootEntry().apply(ReadWriteExtension.write(writer, config));
		}
		WCConfig loaded = read(output.toString(StandardCharsets.UTF_8));
		assertEquals(4, loaded.maxLostStackAmount);
		assertEquals(7, loaded.defaultPrices.minPrice);
		assertEquals("minecraft:gold_ingot", loaded.defaultPrices.priceItem);
	}

	@Test
	void validatesRangesAndItemIdentifiers() {
		WCConfig config = new WCConfig();
		ConfigRegistryConstraint.deferRegistryLookup = true;
		try {
			assertTrue(container.rootEntry().call(ValidationExtension.validate(config)).issuesByPath().isEmpty());
			config.maxLostStackAmount = -1;
			config.buyBackTrades = -1;
			config.defaultPrices.minPrice = 0;
			config.defaultPrices.maxPrice = 65;
			config.defaultPrices.minPriceScale = 1.1f;
			config.defaultPrices.priceItem = "not a valid id";
			assertEquals(6, container.rootEntry().call(ValidationExtension.validate(config)).issuesByPath().size());
		} finally {
			ConfigRegistryConstraint.deferRegistryLookup = false;
		}
	}

	private WCConfig read(String input) throws Exception {
		ConfigRegistryConstraint.deferRegistryLookup = true;
		try (TweedDataReader reader = serde.createReader(new ByteArrayInputStream(input.getBytes(StandardCharsets.UTF_8)))) {
			return container.rootEntry().call(ReadWriteExtension.read(reader)).value();
		} finally {
			ConfigRegistryConstraint.deferRegistryLookup = false;
		}
	}
}
