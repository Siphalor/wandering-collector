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

import de.siphalor.tweed5.construct.api.TweedConstruct;
import de.siphalor.tweed5.core.api.entry.ConfigEntry;
import de.siphalor.tweed5.defaultextensions.validation.api.result.ValidationIssue;
import de.siphalor.tweed5.defaultextensions.validation.api.result.ValidationIssueLevel;
import de.siphalor.tweed5.defaultextensions.validation.api.result.ValidationResult;
import de.siphalor.tweed5.weaver.pojoext.validation.api.validators.WeavableConfigEntryValidator;
import java.util.Collections;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
//- import net.minecraft.resources.ResourceLocation;

public class ItemIdRegistryValidator implements WeavableConfigEntryValidator {
	//# if MC_VERSION_NUMBER >= 12111
	private static final Identifier AIR_ID = Identifier.fromNamespaceAndPath("minecraft", "air");
	//# elif MC_VERSION_NUMBER >= 12100
	//- private static final ResourceLocation AIR_ID = ResourceLocation.fromNamespaceAndPath("minecraft", "air");
	//# else
	//- private static final ResourceLocation AIR_ID = new ResourceLocation("minecraft", "air");
	//# end
	public static boolean deferRegistryLookup;

	@TweedConstruct(WeavableConfigEntryValidator.class)
	public ItemIdRegistryValidator() {
	}

	@Override
	public <T> ValidationResult<T> validate(ConfigEntry<T> entry, T value) {
		//# if MC_VERSION_NUMBER >= 12111
		Identifier id = value instanceof Identifier ? (Identifier) value : null;
		//# else
		//- ResourceLocation id = value instanceof ResourceLocation ? (ResourceLocation) value : null;
		//# end
		if (id == null || id.equals(AIR_ID) || (!deferRegistryLookup && !BuiltInRegistries.ITEM.containsKey(id))) {
			return ValidationResult.withIssues(value, Collections.singletonList(
					new ValidationIssue("Must be an existing non-air item identifier: " + value, ValidationIssueLevel.ERROR)
			));
		}
		return ValidationResult.ok(value);
	}

	@Override
	public <T> String description(ConfigEntry<T> entry) {
		return "Must be an existing non-air item identifier.";
	}
}
