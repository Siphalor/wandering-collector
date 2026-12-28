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

//- import com.mojang.datafixers.util.Pair;
import com.mojang.serialization.Codec;
//- import com.mojang.serialization.DataResult;
//- import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.List;
//- import java.util.Optional;
import java.util.Random;
//- import net.fabricmc.fabric.api.util.NbtType;

//- import net.minecraft.core.HolderLookup;
//- import net.minecraft.nbt.CompoundTag;
//- import net.minecraft.nbt.ListTag;
//- import net.minecraft.nbt.NbtOps;
//- import net.minecraft.nbt.Tag;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

public record LostItemStorage(List<ItemStack> stacks) {
	//# if MC_VERSION_NUMBER >= 12005
	private static final Codec<LostItemStorage> CODEC = Codec.withAlternative(
			RecordCodecBuilder.<LostItemStorage>mapCodec(builder -> builder.group(
					Codec.list(ItemStack.CODEC).fieldOf("stacks").forGetter(LostItemStorage::stacks)
			).apply(builder, LostItemStorage::new)).codec(),
			Codec.list(ItemStack.CODEC).xmap(LostItemStorage::new, LostItemStorage::stacks)
	);
	//# end

	private static final Random RANDOM = new Random();

	public LostItemStorage() {
		this(Collections.emptyList());
	}

	public LostItemStorage(List<ItemStack> stacks) {
		this.stacks = new ArrayList<>(stacks);
	}


	//# if MC_VERSION_NUMBER >= 12106
	public static LostItemStorage read(ValueInput parent) {
		return parent.read(WanderingCollector.LOST_STACKS_KEY, CODEC).orElseGet(LostItemStorage::new);
	}
	//# elif MC_VERSION_NUMBER >= 12005
	//- public static LostItemStorage read(CompoundTag parent, HolderLookup.Provider lookup) {
	//- 	return Optional.ofNullable(parent.get(WanderingCollector.LOST_STACKS_KEY))
	//- 			.map(tag -> CODEC.decode(lookup.createSerializationContext(NbtOps.INSTANCE), tag))
	//- 			.flatMap(DataResult::result)
	//- 			.map(Pair::getFirst)
	//- 			.orElseGet(LostItemStorage::new);
	//- }
	//# else
	//- public static LostItemStorage read(CompoundTag parent) {
	//- 	List<ItemStack> stacks = null;
	//- 	if (parent.contains(WanderingCollector.LOST_STACKS_KEY)) {
	//- 		if (parent.contains(WanderingCollector.LOST_STACKS_KEY, NbtType.LIST)) {
	//- 			stacks = readStacksFrom(parent, WanderingCollector.LOST_STACKS_KEY);
	//- 		} else if (parent.contains(WanderingCollector.LOST_STACKS_KEY, NbtType.COMPOUND)) {
	//- 			CompoundTag ownNbt = parent.getCompound(WanderingCollector.LOST_STACKS_KEY);
	//- 			if (ownNbt.contains(WanderingCollector.LOST_STACKS_KEY, NbtType.LIST)) {
	//- 				stacks = readStacksFrom(ownNbt, "Stacks");
	//- 			}
	//- 		}
	//- 	}
	//- 	if (stacks == null) {
	//- 		stacks = new ArrayList<>();
	//- 	}
	//- 	return new LostItemStorage(stacks);
	//- }

	//- private static List<ItemStack> readStacksFrom(CompoundTag parent, String key) {
	//- 	ListTag listNbt = parent.getList(key, NbtType.COMPOUND);
	//- 	List<ItemStack> stacks = new ArrayList<>(listNbt.size());
	//- 	for (Tag stackNbt : listNbt) {
	//- 		if (stackNbt instanceof CompoundTag) {
	//- 			stacks.add(ItemStack.of((CompoundTag) stackNbt));
	//- 		}
	//- 	}
	//- 	return stacks;
	//- }
	//# end

	//# if MC_VERSION_NUMBER >= 12106
	public void write(ValueOutput parent) {
		parent.store(WanderingCollector.LOST_STACKS_KEY, CODEC, this);
	}
	//# elif MC_VERSION_NUMBER >= 12005
	//- public void write(CompoundTag parent, HolderLookup.Provider lookup) {
	//- 	parent.put(WanderingCollector.LOST_STACKS_KEY, CODEC.encodeStart(lookup.createSerializationContext(NbtOps.INSTANCE), this).result().orElseGet(CompoundTag::new));
	//- }
	//# else
	//- public void write(CompoundTag parent) {
	//- 	if (stacks.isEmpty()) {
	//- 		return;
	//- 	}

	//- 	CompoundTag ownNbt = new CompoundTag();
	//- 	parent.put(WanderingCollector.LOST_STACKS_KEY, ownNbt);

	//- 	ListTag listNbt = new ListTag();
	//- 	for (ItemStack stack : stacks) {
	//- 		listNbt.add(stack.save(new CompoundTag()));
	//- 	}
	//- 	ownNbt.put("Stacks", listNbt);
	//- }
	//# end

	public boolean isEmpty() {
		return stacks.isEmpty();
	}

	public void add(ItemStack newStack) {
		if (WanderingCollector.config.combineLostStacks && tryCombine(newStack)) {
			return;
		}

		if (stacks.size() >= WanderingCollector.config.maxLostStackAmount) {
			stacks.remove(0);
		}
		stacks.add(newStack);
	}

	private boolean tryCombine(ItemStack newStack) {
		int requiredSpace = newStack.getCount();
		int space = 0;
		List<ItemStack> equalStacks = new ArrayList<>();
		for (ItemStack stack : stacks) {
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
		stackCount = Math.min(stackCount, stacks.size());
		List<ItemStack> result = new ArrayList<>(stackCount);
		switch (WanderingCollector.config.offerCreation) {
			case NEWEST: {
				List<ItemStack> range = stacks.subList(stacks.size() - stackCount, stacks.size());
				result.addAll(range);
				range.clear();
				break;
			}
			case OLDEST: {
				List<ItemStack> range = stacks.subList(0, stackCount);
				result.addAll(range);
				range.clear();
				break;
			}
			case RANDOM:
				for (int i = 0; i < stackCount; i++) {
					int randIndex = RANDOM.nextInt(stacks.size());
					ItemStack stack = stacks.get(randIndex);
					if (stack.getCount() > stack.getMaxStackSize()) {
						result.add(stack.split(stack.getMaxStackSize()));
					} else {
						result.add(stack);
						stacks.remove(randIndex);
					}
				}
				break;
		}
		return result;
	}

	public enum PollMode {NEWEST, OLDEST, RANDOM}
}
