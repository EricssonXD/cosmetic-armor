package com.ericsson.cosmeticarmor;

import com.ericsson.cosmeticarmor.wardrobe.WardrobeState;
import net.fabricmc.fabric.api.gametest.v1.CustomTestMethodInvoker;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.lang.reflect.Method;
import java.util.List;

public final class WardrobeStateGameTest implements CustomTestMethodInvoker {
	@GameTest
	public void stateKeepsFixedCapacityAndCopiesStacks(GameTestHelper test) {
		ItemStack stack = new ItemStack(Items.LEATHER_HELMET);
		WardrobeState state = new WardrobeState(List.of(new WardrobeState.WardrobeSet(
			stack, ItemStack.EMPTY, ItemStack.EMPTY, ItemStack.EMPTY)), 0);
		stack.setCount(2);
		if (state.get(0).head().getCount() != 1 || state.sets().size() != WardrobeState.SET_COUNT) {
			throw new AssertionError("wardrobe state did not copy or normalize data");
		}
		test.succeed();
	}

	@GameTest
	public void hiddenPiecesToggleIndependently(GameTestHelper test) {
		WardrobeState.WardrobeSet set = WardrobeState.WardrobeSet.empty();
		EquipmentSlot[] slots = {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};
		for (int i = 0; i < slots.length; i++) {
			WardrobeState.WardrobeSet toggled = set.toggleHidden(slots[i]);
			if (!toggled.isHidden(slots[i]) || toggled.hiddenMask() != (1 << i)) {
				throw new AssertionError("piece visibility toggle changed the wrong mask bit");
			}
		}
		if (new WardrobeState.WardrobeSet(ItemStack.EMPTY, ItemStack.EMPTY, ItemStack.EMPTY, ItemStack.EMPTY, 0x40)
			.hiddenMask() != 0) {
			throw new AssertionError("unknown visibility bits were retained");
		}
		test.succeed();
	}

	@GameTest
	public void invalidArmorSlotIsRejected(GameTestHelper test) {
		WardrobeState.WardrobeSet invalid = new WardrobeState.WardrobeSet(
			new ItemStack(Items.LEATHER_BOOTS), ItemStack.EMPTY, ItemStack.EMPTY, ItemStack.EMPTY);
		if (invalid.isValid()) {
			throw new AssertionError("wrong-slot armor was accepted");
		}
		WardrobeState sanitized = new WardrobeState(List.of(new WardrobeState.WardrobeSet(
			new ItemStack(Items.LEATHER_HELMET), new ItemStack(Items.ELYTRA), ItemStack.EMPTY, ItemStack.EMPTY)), 0);
		if (sanitized.get(0).head().isEmpty() || !sanitized.get(0).chest().isEmpty()) {
			throw new AssertionError("invalid slot was not quarantined independently");
		}
		ItemStack oversized = new ItemStack(Items.LEATHER_HELMET);
		oversized.set(DataComponents.CUSTOM_NAME, Component.literal("x".repeat(9000)));
		if (new WardrobeState.WardrobeSet(oversized, ItemStack.EMPTY, ItemStack.EMPTY, ItemStack.EMPTY)
			.isValid()) {
			throw new AssertionError("oversized component data was accepted");
		}
		test.succeed();
	}

	@Override
	public void invokeTestMethod(GameTestHelper test, Method method) throws ReflectiveOperationException {
		method.invoke(this, test);
	}
}
