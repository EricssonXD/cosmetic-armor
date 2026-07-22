package com.ericsson.cosmeticarmor.wardrobe;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.equipment.Equippable;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

public final class WardrobeState {
	private static final int MAX_COMPONENTS = 32;
	private static final int MAX_COMPONENT_TEXT = 8192;
	private static final Set<Item> VANILLA_HUMANOID_ARMOR = Set.of(
		Items.LEATHER_HELMET, Items.LEATHER_CHESTPLATE, Items.LEATHER_LEGGINGS, Items.LEATHER_BOOTS,
		Items.COPPER_HELMET, Items.COPPER_CHESTPLATE, Items.COPPER_LEGGINGS, Items.COPPER_BOOTS,
		Items.CHAINMAIL_HELMET, Items.CHAINMAIL_CHESTPLATE, Items.CHAINMAIL_LEGGINGS, Items.CHAINMAIL_BOOTS,
		Items.IRON_HELMET, Items.IRON_CHESTPLATE, Items.IRON_LEGGINGS, Items.IRON_BOOTS,
		Items.GOLDEN_HELMET, Items.GOLDEN_CHESTPLATE, Items.GOLDEN_LEGGINGS, Items.GOLDEN_BOOTS,
		Items.DIAMOND_HELMET, Items.DIAMOND_CHESTPLATE, Items.DIAMOND_LEGGINGS, Items.DIAMOND_BOOTS,
		Items.NETHERITE_HELMET, Items.NETHERITE_CHESTPLATE, Items.NETHERITE_LEGGINGS, Items.NETHERITE_BOOTS,
		Items.TURTLE_HELMET
	);
	public static final int FORMAT_VERSION = 1;
	public static final int SET_COUNT = 18;
	public static final int NO_ACTIVE_SET = -1;
	private static final int HIDDEN_MASK = 0xF;
	public static final Codec<WardrobeState> CODEC = RecordCodecBuilder.create(instance -> instance.group(
		Codec.INT.optionalFieldOf("version", FORMAT_VERSION).forGetter(state -> FORMAT_VERSION),
		WardrobeSet.CODEC.listOf().fieldOf("sets").forGetter(WardrobeState::sets),
		Codec.INT.fieldOf("active_set").forGetter(WardrobeState::activeSet)
	).apply(instance, WardrobeState::decode));

	private final List<WardrobeSet> sets;
	private final int activeSet;

	public WardrobeState() {
		this(List.of(), NO_ACTIVE_SET);
	}

	public WardrobeState(List<WardrobeSet> sets, int activeSet) {
		List<WardrobeSet> normalized = new ArrayList<>(SET_COUNT);
		for (int i = 0; i < SET_COUNT; i++) {
			WardrobeSet set = i < sets.size() ? sets.get(i) : WardrobeSet.empty();
			normalized.add(set == null ? WardrobeSet.empty() : set.sanitized());
		}
		this.sets = List.copyOf(normalized);
		this.activeSet = activeSet >= 0 && activeSet < SET_COUNT ? activeSet : NO_ACTIVE_SET;
	}

	private static WardrobeState decode(int version, List<WardrobeSet> sets, int activeSet) {
		return version == FORMAT_VERSION ? new WardrobeState(sets, activeSet) : new WardrobeState();
	}

	public List<WardrobeSet> sets() {
		return sets.stream().map(WardrobeSet::copy).toList();
	}

	public int activeSet() {
		return activeSet;
	}

	public boolean hasActiveSet() {
		return activeSet != NO_ACTIVE_SET;
	}

	public ItemStack cosmetic(EquipmentSlot slot) {
		if (!hasActiveSet()) {
			return null;
		}
		return sets.get(activeSet).get(slot);
	}

	public boolean isHidden(EquipmentSlot slot) {
		return hasActiveSet() && sets.get(activeSet).isHidden(slot);
	}

	public WardrobeSet get(int index) {
		return validIndex(index) ? sets.get(index).copy() : WardrobeSet.empty();
	}

	public WardrobeState withSet(int index, WardrobeSet set) {
		if (!validIndex(index)) {
			throw new IllegalArgumentException("wardrobe slot must be 1-18");
		}
		List<WardrobeSet> next = new ArrayList<>(sets);
		next.set(index, set);
		return new WardrobeState(next, activeSet);
	}

	public WardrobeState clearSet(int index) {
		return withSet(index, WardrobeSet.empty());
	}

	public WardrobeState select(int index) {
		if (!validIndex(index)) {
			throw new IllegalArgumentException("wardrobe slot must be 1-18");
		}
		return new WardrobeState(sets, index);
	}

	public WardrobeState turnOff() {
		return new WardrobeState(sets, NO_ACTIVE_SET);
	}

	public static boolean validIndex(int index) {
		return index >= 0 && index < SET_COUNT;
	}

	private static boolean validArmor(ItemStack stack, EquipmentSlot slot) {
		if (stack.isEmpty()) {
			return true;
		}
		if (stack.getCount() != 1 || !slot.isArmor()
			|| !VANILLA_HUMANOID_ARMOR.contains(stack.getItem())
			|| stack.getComponents().size() > MAX_COMPONENTS
			|| stack.getComponents().stream().mapToLong(component -> component.toString().length()).sum() > MAX_COMPONENT_TEXT) {
			return false;
		}
		Equippable equippable = stack.get(DataComponents.EQUIPPABLE);
		return equippable != null && equippable.slot() == slot;
	}

	public record WardrobeSet(ItemStack head, ItemStack chest, ItemStack legs, ItemStack feet, int hiddenMask) {
		public static final Codec<WardrobeSet> CODEC = RecordCodecBuilder.create(instance -> instance.group(
			ItemStack.OPTIONAL_CODEC.fieldOf("head").forGetter(WardrobeSet::head),
			ItemStack.OPTIONAL_CODEC.fieldOf("chest").forGetter(WardrobeSet::chest),
			ItemStack.OPTIONAL_CODEC.fieldOf("legs").forGetter(WardrobeSet::legs),
			ItemStack.OPTIONAL_CODEC.fieldOf("feet").forGetter(WardrobeSet::feet),
			Codec.INT.optionalFieldOf("hidden_mask", 0).forGetter(WardrobeSet::hiddenMask)
		).apply(instance, WardrobeSet::new));

		public WardrobeSet(ItemStack head, ItemStack chest, ItemStack legs, ItemStack feet) {
			this(head, chest, legs, feet, 0);
		}

		public WardrobeSet {
			head = head.copy();
			chest = chest.copy();
			legs = legs.copy();
			feet = feet.copy();
			hiddenMask &= HIDDEN_MASK;
		}

		@Override
		public ItemStack head() {
			return head.copy();
		}

		@Override
		public ItemStack chest() {
			return chest.copy();
		}

		@Override
		public ItemStack legs() {
			return legs.copy();
		}

		@Override
		public ItemStack feet() {
			return feet.copy();
		}

		public static WardrobeSet empty() {
			return new WardrobeSet(ItemStack.EMPTY, ItemStack.EMPTY, ItemStack.EMPTY, ItemStack.EMPTY);
		}

		public WardrobeSet copy() {
			return new WardrobeSet(head, chest, legs, feet, hiddenMask);
		}

		public boolean isHidden(EquipmentSlot slot) {
			int bit = hiddenBit(slot);
			return bit >= 0 && (hiddenMask & bit) != 0;
		}

		public WardrobeSet toggleHidden(EquipmentSlot slot) {
			int bit = hiddenBit(slot);
			return bit < 0 ? this : new WardrobeSet(head, chest, legs, feet, hiddenMask ^ bit);
		}

		public ItemStack get(EquipmentSlot slot) {
			return switch (slot) {
				case HEAD -> head.copy();
				case CHEST -> chest.copy();
				case LEGS -> legs.copy();
				case FEET -> feet.copy();
				default -> null;
			};
		}

		public WardrobeSet sanitized() {
			return new WardrobeSet(
				validArmor(head, EquipmentSlot.HEAD) ? head : ItemStack.EMPTY,
				validArmor(chest, EquipmentSlot.CHEST) ? chest : ItemStack.EMPTY,
				validArmor(legs, EquipmentSlot.LEGS) ? legs : ItemStack.EMPTY,
				validArmor(feet, EquipmentSlot.FEET) ? feet : ItemStack.EMPTY,
				hiddenMask);
		}

		public boolean isValid() {
			return validArmor(head, EquipmentSlot.HEAD)
				&& validArmor(chest, EquipmentSlot.CHEST)
				&& validArmor(legs, EquipmentSlot.LEGS)
				&& validArmor(feet, EquipmentSlot.FEET);
		}
	}

	private static int hiddenBit(EquipmentSlot slot) {
		if (slot == null) {
			return -1;
		}
		return switch (slot) {
			case HEAD -> 1;
			case CHEST -> 2;
			case LEGS -> 4;
			case FEET -> 8;
			default -> -1;
		};
	}
}
