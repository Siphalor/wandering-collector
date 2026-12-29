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

package de.siphalor.wanderingcollector.config;

import de.siphalor.tweed5.coat.bridge.api.TweedCoatAttributes;
import de.siphalor.tweed5.fabric.helper.api.DefaultTweedMinecraftWeaving;
import de.siphalor.tweed5.weaver.pojo.api.annotation.CompoundWeaving;
import de.siphalor.tweed5.weaver.pojoext.attributes.api.Attribute;
import de.siphalor.tweed5.weaver.pojoext.serde.api.EntryReadWriteConfig;
import de.siphalor.tweed5.weaver.pojoext.validation.api.Validator;
import de.siphalor.tweed5.weaver.pojoext.validation.api.validators.WeavableNumberRangeValidator;
import de.siphalor.wanderingcollector.WanderingCollector;
import de.siphalor.wanderingcollector.data.WanderingCollectorPlayerData;
import de.siphalor.wanderingcollector.util.Utils;
import java.util.Random;
import org.apache.logging.log4j.Level;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
//- import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

@DefaultTweedMinecraftWeaving
@CompoundWeaving(namingFormat = "kebab_case")
@Attribute(key = TweedCoatAttributes.BACKGROUND_TEXTURE, value = "textures/block/blue_concrete_powder.png")
public class WCConfig {
	private static final Random random = new Random();

	public boolean includeDroppedStacks = false;

	@Validator(value = WeavableNumberRangeValidator.class, config = "0=..")
	public int maxLostStackAmount = 64;

	public WanderingCollectorPlayerData.PollMode offerCreation = WanderingCollectorPlayerData.PollMode.RANDOM;

	public boolean combineLostStacks = true;

	@Validator(value = WeavableNumberRangeValidator.class, config = "0=..")
	public int buyBackTrades = 2;

	public PriceDefinition defaultPrices = new PriceDefinition();

	@CompoundWeaving(namingFormat = "kebab_case")
	@Attribute(key = TweedCoatAttributes.BACKGROUND_TEXTURE, value = "textures/block/green_terracotta.png")
	public static class PriceDefinition {
		@Validator(value = WeavableNumberRangeValidator.class, config = "1=..=64")
		public int minPrice = 32;

		@Validator(value = WeavableNumberRangeValidator.class, config = "1=..=64")
		public int maxPrice = 64;

		@EntryReadWriteConfig("de.siphalor.wanderingcollector.config.IdReaderWriter")
		@Validator(ItemIdRegistryValidator.class)
		public /*# if MC_VERSION_NUMBER >= 12111 */Identifier/*# else *//*- ResourceLocation *//*# end */ priceItem =
				//# if MC_VERSION_NUMBER >= 12111
				Identifier.fromNamespaceAndPath("minecraft", "emerald");
				//# elif MC_VERSION_NUMBER >= 12100
				//- ResourceLocation.fromNamespaceAndPath("minecraft", "emerald");
				//# else
				//- new ResourceLocation("minecraft", "emerald");
				//# end

		public boolean scalePriceWithCount = true;

		@Validator(value = WeavableNumberRangeValidator.class, config = "0=..=1")
		public float minPriceScale = 0.3f;

		public ItemStack getPriceStack(ItemStack forStack) {
			//# if MC_VERSION_NUMBER >= 12100
			Item priceItem = BuiltInRegistries.ITEM.getOptional(this.priceItem).orElseGet(() -> {
				WanderingCollector.log(Level.WARN, "Unknown price item \"" + this.priceItem + "\", defaulting to minecraft:emerald");
				return Items.EMERALD;
			});
			//# else
			//- Item priceItem = BuiltInRegistries.ITEM.get(this.priceItem);
			//- if (priceItem == Items.AIR) {
			//- 	WanderingCollector.log(Level.WARN, "Unknown price item \"" + this.priceItem + "\", defaulting to minecraft:emerald");
			//- 	priceItem = Items.EMERALD;
			//- }
			//# end
			ItemStack result = new ItemStack(priceItem);

			int count = Utils.randInclusive(random, this.minPrice, this.maxPrice);
			if (scalePriceWithCount) {
				count = Mth.ceil(count * (minPriceScale + (1 - minPriceScale) * forStack.getCount() / forStack.getMaxStackSize()));
			}
			result.setCount(count);
			return result;
		}
	}
}
