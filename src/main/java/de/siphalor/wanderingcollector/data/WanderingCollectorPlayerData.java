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

package de.siphalor.wanderingcollector.data;

//- import com.mojang.datafixers.util.Pair;
import com.mojang.serialization.Codec;
//- import com.mojang.serialization.DataResult;
//- import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import de.siphalor.wanderingcollector.WanderingCollector;
import java.io.File;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.List;
import java.util.Optional;
import java.util.Random;
import java.util.UUID;
//- import net.fabricmc.fabric.api.util.NbtType;

import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
//- import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtOps;
//- import net.minecraft.nbt.Tag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.ValueInput;

public record WanderingCollectorPlayerData(List<ItemStack> lostStacks) {
	public static final Codec<WanderingCollectorPlayerData> CODEC = RecordCodecBuilder.create(builder ->
			builder.group(
					Codec.list(ItemStack.CODEC).fieldOf("lost_stacks").forGetter(WanderingCollectorPlayerData::lostStacks)
			).apply(builder, WanderingCollectorPlayerData::new)
	);
	//# if MC_VERSION_NUMBER >= 12005
	private static final Codec<WanderingCollectorPlayerData> LEGACY_CODEC = Codec.withAlternative(
			RecordCodecBuilder.<WanderingCollectorPlayerData>mapCodec(builder -> builder.group(
					Codec.list(ItemStack.CODEC).fieldOf("Stacks").forGetter(WanderingCollectorPlayerData::lostStacks)
			).apply(builder, WanderingCollectorPlayerData::new)).codec(),
			Codec.list(ItemStack.CODEC).xmap(WanderingCollectorPlayerData::new, WanderingCollectorPlayerData::lostStacks)
	);
	//# end

	private static final Random RANDOM = new Random();

	private static File getPlayerFile(MinecraftServer server, UUID uuid) {
		return server.getFile("data/wandering_collector/player/" + uuid.toString() + ".dat").toFile();
	}

	public WanderingCollectorPlayerData() {
		this(Collections.emptyList());
	}

	public WanderingCollectorPlayerData(List<ItemStack> lostStacks) {
		this.lostStacks = new ArrayList<>(lostStacks);
	}


	//# if MC_VERSION_NUMBER >= 12106
	public static WanderingCollectorPlayerData read(CompoundTag tag, HolderLookup.Provider lookup) {
		return CODEC.decode(
				lookup.createSerializationContext(NbtOps.INSTANCE),
				tag
		).getOrThrow().getFirst();
	}

	public static Optional<WanderingCollectorPlayerData> readLegacy(ValueInput parent) {
		return parent.read(WanderingCollector.LOST_STACKS_KEY, LEGACY_CODEC);
	}
	//# else
	//- public static WanderingCollectorPlayerData readLegacy(CompoundTag parent) {
	//- 	List<ItemStack> lostStacks = null;
	//- 	if (parent.contains(WanderingCollector.LOST_STACKS_KEY)) {
	//- 		if (parent.contains(WanderingCollector.LOST_STACKS_KEY, NbtType.LIST)) {
	//- 			lostStacks = readStacksFrom(parent, WanderingCollector.LOST_STACKS_KEY);
	//- 		} else if (parent.contains(WanderingCollector.LOST_STACKS_KEY, NbtType.COMPOUND)) {
	//- 			CompoundTag ownNbt = parent.getCompound(WanderingCollector.LOST_STACKS_KEY);
	//- 			if (ownNbt.contains("Stacks", NbtType.LIST)) {
	//- 				lostStacks = readStacksFrom(ownNbt, "Stacks");
	//- 			}
	//- 		}
	//- 	}
	//- 	if (lostStacks == null) {
	//- 		lostStacks = new ArrayList<>();
	//- 	}
	//- 	return new WanderingCollectorPlayerData(lostStacks);
	//- }

	//- private static List<ItemStack> readStacksFrom(CompoundTag parent, String key) {
	//- 	ListTag listNbt = parent.getList(key, NbtType.COMPOUND);
	//- 	List<ItemStack> lostStacks = new ArrayList<>(listNbt.size());
	//- 	for (Tag stackNbt : listNbt) {
	//- 		if (stackNbt instanceof CompoundTag) {
	//- 			lostStacks.add(ItemStack.of((CompoundTag) stackNbt));
	//- 		}
	//- 	}
	//- 	return lostStacks;
	//- }
	//# end

	//# if MC_VERSION_NUMBER >= 12106
	public CompoundTag toNbt(HolderLookup.Provider lookup) {
		return (CompoundTag) CODEC.encodeStart(
				lookup.createSerializationContext(NbtOps.INSTANCE),
				this
		).getOrThrow();
	}
	//# else
	//- public void write(CompoundTag parent) {
	//- 	if (lostStacks.isEmpty()) {
	//- 		return;
	//- 	}

	//- 	CompoundTag ownNbt = new CompoundTag();
	//- 	parent.put(WanderingCollector.LOST_STACKS_KEY, ownNbt);

	//- 	ListTag listNbt = new ListTag();
	//- 	for (ItemStack stack : lostStacks) {
	//- 		listNbt.add(stack.save(new CompoundTag()));
	//- 	}
	//- 	ownNbt.put("Stacks", listNbt);
	//- }
	//# end

	public boolean isEmpty() {
		return lostStacks.isEmpty();
	}

	public void add(ItemStack newStack) {
		if (WanderingCollector.config.combineLostStacks && tryCombine(newStack)) {
			return;
		}

		if (lostStacks.size() >= WanderingCollector.config.maxLostStackAmount) {
			lostStacks.remove(0);
		}
		lostStacks.add(newStack);
	}

	private boolean tryCombine(ItemStack newStack) {
		int requiredSpace = newStack.getCount();
		int space = 0;
		List<ItemStack> equalStacks = new ArrayList<>();
		for (ItemStack stack : lostStacks) {
			//# if MC_VERSION_NUMBER >= 12005
			if (ItemStack.isSameItemSameComponents(stack, newStack)) {
			//# else
			//- if (ItemStack.isSameItemSameTags(stack, newStack)) {
			//# end
				equalStacks.add(stack);
				space += stack.getMaxStackSize() - stack.getCount();

				if (space >= requiredSpace) {
					break;
				}
			}
		}

		if (space < requiredSpace) {
			return false;
		}

		for (ItemStack equalStack : equalStacks) {
			int move = Math.min(equalStack.getMaxStackSize() - equalStack.getCount(), requiredSpace);
			equalStack.grow(move);
			requiredSpace -= move;
			if (requiredSpace <= 0) {
				break;
			}
		}
		return true;
	}

	public Collection<ItemStack> poll(int stackCount) {
		stackCount = Math.min(stackCount, lostStacks.size());
		List<ItemStack> result = new ArrayList<>(stackCount);
		switch (WanderingCollector.config.offerCreation) {
			case NEWEST: {
				List<ItemStack> range = lostStacks.subList(lostStacks.size() - stackCount, lostStacks.size());
				result.addAll(range);
				range.clear();
				break;
			}
			case OLDEST: {
				List<ItemStack> range = lostStacks.subList(0, stackCount);
				result.addAll(range);
				range.clear();
				break;
			}
			case RANDOM:
				for (int i = 0; i < stackCount; i++) {
					int randIndex = RANDOM.nextInt(lostStacks.size());
					ItemStack stack = lostStacks.get(randIndex);
					if (stack.getCount() > stack.getMaxStackSize()) {
						result.add(stack.split(stack.getMaxStackSize()));
					} else {
						result.add(stack);
						lostStacks.remove(randIndex);
					}
				}
				break;
		}
		return result;
	}

	public enum PollMode {NEWEST, OLDEST, RANDOM}
}
