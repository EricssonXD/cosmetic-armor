package com.ericsson.cosmeticarmor;

import com.ericsson.cosmeticarmor.wardrobe.CosmeticEquipmentService;
import com.ericsson.cosmeticarmor.wardrobe.WardrobeState;
import com.mojang.datafixers.util.Pair;
import net.fabricmc.fabric.api.gametest.v1.CustomTestMethodInvoker;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.lang.reflect.Method;
import java.util.List;

public final class CosmeticEquipmentGameTest implements CustomTestMethodInvoker {
	@GameTest
	public void cosmeticArmorReplacesOnlyArmorSlots(GameTestHelper test) {
		WardrobeState.WardrobeSet set = new WardrobeState.WardrobeSet(
			new ItemStack(Items.LEATHER_HELMET),
			new ItemStack(Items.LEATHER_CHESTPLATE),
			new ItemStack(Items.LEATHER_LEGGINGS),
			new ItemStack(Items.LEATHER_BOOTS));
		WardrobeState state = new WardrobeState(List.of(set), 0);
		ItemStack hand = new ItemStack(Items.STICK);
		List<Pair<EquipmentSlot, ItemStack>> original = List.of(
			Pair.of(EquipmentSlot.MAINHAND, hand),
			Pair.of(EquipmentSlot.HEAD, new ItemStack(Items.DIAMOND_HELMET)),
			Pair.of(EquipmentSlot.CHEST, new ItemStack(Items.DIAMOND_CHESTPLATE)));

		List<Pair<EquipmentSlot, ItemStack>> rewritten = CosmeticEquipmentService.rewrite(original, state);
		if (rewritten.get(0).getSecond() != hand
			|| rewritten.get(1).getSecond().getItem() != Items.LEATHER_HELMET
			|| rewritten.get(2).getSecond().getItem() != Items.LEATHER_CHESTPLATE) {
			throw new AssertionError("cosmetic equipment mapping was incorrect");
		}
		test.succeed();
	}

	@GameTest
	public void emptyCosmeticSlotFallsBackToRealArmor(GameTestHelper test) {
		WardrobeState state = new WardrobeState(List.of(new WardrobeState.WardrobeSet(
			ItemStack.EMPTY, ItemStack.EMPTY, ItemStack.EMPTY, ItemStack.EMPTY)), 0);
		ItemStack real = new ItemStack(Items.DIAMOND_HELMET);
		List<Pair<EquipmentSlot, ItemStack>> rewritten = CosmeticEquipmentService.rewrite(
			List.of(Pair.of(EquipmentSlot.HEAD, real)), state);
		if (rewritten.getFirst().getSecond() != real) {
			throw new AssertionError("empty cosmetic slot did not retain real armor");
		}
		test.succeed();
	}

	@GameTest
	public void hiddenCosmeticSlotShowsSkin(GameTestHelper test) {
		WardrobeState state = new WardrobeState(List.of(new WardrobeState.WardrobeSet(
			new ItemStack(Items.LEATHER_HELMET), ItemStack.EMPTY, ItemStack.EMPTY, ItemStack.EMPTY, 1)), 0);
		List<Pair<EquipmentSlot, ItemStack>> rewritten = CosmeticEquipmentService.rewrite(
			List.of(Pair.of(EquipmentSlot.HEAD, new ItemStack(Items.DIAMOND_HELMET))), state);
		if (!rewritten.getFirst().getSecond().isEmpty()) {
			throw new AssertionError("hidden cosmetic slot retained armor");
		}
		test.succeed();
	}

	@Override
	public void invokeTestMethod(GameTestHelper test, Method method) throws ReflectiveOperationException {
		method.invoke(this, test);
	}
}
